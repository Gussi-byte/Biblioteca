package com.library.demo.acervo.compatibilidade;

import java.util.ArrayList;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.library.demo.acervo.dominio.CondicaoExemplar;
import com.library.demo.acervo.dominio.Exemplar;
import com.library.demo.acervo.dominio.RegistroAcervo;
import com.library.demo.acervo.persistencia.ExemplarRepository;
import com.library.demo.acervo.persistencia.RegistroAcervoRepository;
import com.library.demo.acervo.aplicacao.dto.item.ComplementoItemAcervoResponse;
import com.library.demo.acervo.aplicacao.dto.item.ItemAcervoCriacaoRequest;
import com.library.demo.catalogo.dominio.Edicao;
import com.library.demo.catalogo.dominio.ObraBibliografica;
import com.library.demo.catalogo.persistencia.EdicaoRepository;
import com.library.demo.catalogo.persistencia.ObraBibliograficaRepository;
import com.library.demo.compartilhado.excecao.ExcecaoConflitoNegocio;
import com.library.demo.compartilhado.excecao.ExcecaoRecursoNaoEncontrado;

/**
 * Mantém o formulário legado sincronizado com o catálogo compartilhado e com
 * o registro institucional enquanto os fluxos próprios ainda são introduzidos.
 */
@Service
public class SincronizadorAcervoLegado {

    private final ObraBibliograficaRepository obrasBibliograficas;
    private final EdicaoRepository edicoes;
    private final RegistroAcervoRepository registros;
    private final ExemplarRepository exemplares;

    public SincronizadorAcervoLegado(
            ObraBibliograficaRepository obrasBibliograficas,
            EdicaoRepository edicoes,
            RegistroAcervoRepository registros,
            ExemplarRepository exemplares) {
        this.obrasBibliograficas = obrasBibliograficas;
        this.edicoes = edicoes;
        this.registros = registros;
        this.exemplares = exemplares;
    }

    public void criarPara(Obra obra) {
        criarPara(obra, ItemAcervoCriacaoRequest.compatibilidadeLegada());
    }

    public void prepararObraLegada(
            Obra obra,
            ItemAcervoCriacaoRequest complemento) {
        if (complemento == null || complemento.obraBibliograficaId() == null) {
            return;
        }

        ObraBibliografica bibliografica = obterObraBibliografica(
                complemento.obraBibliograficaId());
        obra.setTitulo(bibliografica.getTitulo());
        obra.setSubtitulo(bibliografica.getSubtitulo());
        obra.setDescricao(bibliografica.getDescricao());
        obra.setTipo(bibliografica.getTipo());
        obra.setAutores(new ArrayList<>(bibliografica.getAutores()));
        obra.setCategorias(new ArrayList<>(bibliografica.getCategorias()));

        if (complemento.edicaoCatalogoId() != null) {
            Edicao edicao = obterEdicaoDaObra(
                    complemento.edicaoCatalogoId(),
                    bibliografica);
            obra.setAnoPublicacao(edicao.getAnoPublicacao());
            obra.setIsbn(edicao.getIsbn());
            obra.setEdicao(edicao.getEdicao());
            obra.setVolume(edicao.getVolumeLegado());
            obra.setIdioma(edicao.getIdioma());
            obra.setQuantidadePaginas(edicao.getQuantidadePaginas());
            obra.setNomeArquivoCapa(edicao.getNomeArquivoCapa());
        }
    }

    public void criarPara(Obra obra, ItemAcervoCriacaoRequest complemento) {
        ItemAcervoCriacaoRequest dados = complemento == null
                ? ItemAcervoCriacaoRequest.compatibilidadeLegada()
                : complemento;
        ObraBibliografica obraBibliografica = dados.obraBibliograficaId() == null
                ? obrasBibliograficas.save(criarObraBibliografica(obra))
                : obterObraBibliografica(dados.obraBibliograficaId());
        Edicao edicao = dados.edicaoCatalogoId() == null
                ? edicoes.save(criarEdicao(
                        obraBibliografica, obra, dados.editora()))
                : obterEdicaoDaObra(dados.edicaoCatalogoId(), obraBibliografica);
        if (registros.existsByEdicaoIdAndBibliotecaId(
                edicao.getId(),
                obra.getBiblioteca().getId())) {
            throw new ExcecaoConflitoNegocio(
                    "Esta edição já pertence ao acervo da biblioteca ativa.");
        }
        RegistroAcervo registro = registros.save(RegistroAcervo.vincular(obra, edicao));
        String codigoTombo = definirCodigoTombo(obra, dados.codigoTombo());
        if (exemplares.existsByBibliotecaIdAndCodigoTomboIgnoreCase(
                obra.getBiblioteca().getId(),
                codigoTombo)) {
            throw new ExcecaoConflitoNegocio(
                    "Já existe um exemplar com este código de tombo na biblioteca ativa.");
        }
        Exemplar exemplar = Exemplar.novo(
                registro,
                codigoTombo,
                dados.condicao() == null ? CondicaoExemplar.BOM : dados.condicao(),
                dados.localizacao(),
                dados.observacoes());
        exemplar.sincronizarStatusLegado(obra.getStatus());
        exemplares.save(exemplar);
    }

    public void sincronizarCom(Obra obra) {
        Optional<RegistroAcervo> registroExistente = obterRegistro(obra);
        if (registroExistente.isEmpty()) {
            criarPara(obra);
            return;
        }

        RegistroAcervo registro = registroExistente.get();
        ObraBibliografica obraBibliografica = registro
                .getEdicao()
                .getObraBibliografica();
        obraBibliografica.atualizar(
                obra.getTitulo(),
                obra.getSubtitulo(),
                obra.getDescricao(),
                obra.getTipo(),
                obra.getAutores(),
                obra.getCategorias());
        obrasBibliograficas.save(obraBibliografica);

        Edicao edicao = registro.getEdicao();
        edicao.atualizarMetadados(
                obra.getAnoPublicacao(),
                obra.getIsbn(),
                obra.getEdicao(),
                obra.getVolume(),
                obra.getIdioma(),
                obra.getQuantidadePaginas(),
                obra.getNomeArquivoCapa());
        edicoes.save(edicao);

        registro.sincronizarDadosLocais(obra);
        registros.save(registro);
        sincronizarExemplarInicial(obra, registro);
    }

    public void atualizarExemplarInicial(
            Obra obra,
            ItemAcervoCriacaoRequest dados) {
        if (dados == null || (dados.codigoTombo() == null && dados.condicao() == null
                && dados.localizacao() == null && dados.observacoes() == null)) {
            return;
        }
        RegistroAcervo registro = obterRegistro(obra)
                .orElseThrow(() -> new ExcecaoRecursoNaoEncontrado(
                        "Registro de acervo não encontrado para a obra."));
        Exemplar exemplar = exemplares
                .findFirstByRegistroAcervoIdAndBibliotecaIdOrderByIdAsc(
                        registro.getId(),
                        obra.getBiblioteca().getId())
                .orElseThrow(() -> new ExcecaoRecursoNaoEncontrado(
                        "Exemplar não encontrado para a obra."));
        String codigoTombo = dados.codigoTombo() == null
                ? exemplar.getCodigoTombo() : dados.codigoTombo().trim();
        if (exemplares.existsByBibliotecaIdAndCodigoTomboIgnoreCaseAndIdNot(
                obra.getBiblioteca().getId(),
                codigoTombo,
                exemplar.getId())) {
            throw new ExcecaoConflitoNegocio(
                    "Já existe um exemplar com este código de tombo na biblioteca ativa.");
        }
        // Omissão preserva o dado atual; vazio explícito limpa somente textos opcionais.
        exemplar.atualizarDadosFisicos(
                codigoTombo,
                dados.condicao() == null ? exemplar.getCondicao() : dados.condicao(),
                dados.localizacao() == null ? exemplar.getLocalizacao() : dados.localizacao(),
                dados.observacoes() == null ? exemplar.getObservacoes() : dados.observacoes());
        exemplares.save(exemplar);
    }

    public ComplementoItemAcervoResponse detalharComplemento(Obra obra) {
        Optional<RegistroAcervo> registro = obterRegistro(obra);
        if (registro.isEmpty()) {
            return ComplementoItemAcervoResponse.vazio();
        }
        Optional<Exemplar> exemplar = exemplares
                .findFirstByRegistroAcervoIdAndBibliotecaIdOrderByIdAsc(
                        registro.get().getId(),
                        obra.getBiblioteca().getId());
        if (exemplar.isEmpty()) {
            return new ComplementoItemAcervoResponse(
                    registro.get().getId(), null, null, null, null, null);
        }
        Exemplar item = exemplar.get();
        return new ComplementoItemAcervoResponse(
                registro.get().getId(),
                item.getId(),
                item.getCodigoTombo(),
                item.getCondicao(),
                item.getLocalizacao(),
                item.getObservacoes());
    }

    /** Atualiza somente a disponibilidade mantida durante a transição. */
    public void sincronizarStatusCom(Obra obra) {
        Optional<RegistroAcervo> registro = obterRegistro(obra);
        if (registro.isEmpty()) {
            criarPara(obra);
            return;
        }
        sincronizarExemplarInicial(obra, registro.get());
    }

    private Optional<RegistroAcervo> obterRegistro(Obra obra) {
        return registros.findByObraLegadaIdAndBibliotecaId(
                obra.getId(),
                obra.getBiblioteca().getId());
    }

    private ObraBibliografica criarObraBibliografica(Obra obra) {
        return ObraBibliografica.nova(
                obra.getTitulo(),
                obra.getSubtitulo(),
                obra.getDescricao(),
                obra.getTipo(),
                obra.getAutores(),
                obra.getCategorias());
    }

    private Edicao criarEdicao(
            ObraBibliografica obraBibliografica,
            Obra obra,
            String editora) {
        Edicao edicao = Edicao.nova(
                obraBibliografica,
                obra.getAnoPublicacao(),
                editora,
                obra.getIsbn(),
                obra.getEdicao(),
                obra.getVolume(),
                obra.getIdioma(),
                obra.getQuantidadePaginas());
        edicao.atualizarMetadados(
                obra.getAnoPublicacao(),
                obra.getIsbn(),
                obra.getEdicao(),
                obra.getVolume(),
                obra.getIdioma(),
                obra.getQuantidadePaginas(),
                obra.getNomeArquivoCapa());
        return edicao;
    }

    private void sincronizarExemplarInicial(Obra obra, RegistroAcervo registro) {
        Long bibliotecaId = obra.getBiblioteca().getId();
        Exemplar exemplar = registro.getId() == null
                ? null
                : exemplares
                        .findFirstByRegistroAcervoIdAndBibliotecaIdOrderByIdAsc(
                                registro.getId(),
                                bibliotecaId)
                        .orElse(null);

        if (exemplar == null) {
            exemplares.save(Exemplar.inicialDe(
                    registro,
                    gerarCodigoTombo(obra),
                    obra.getStatus()));
            return;
        }

        exemplar.sincronizarStatusLegado(obra.getStatus());
        exemplares.save(exemplar);
    }

    private String gerarCodigoTombo(Obra obra) {
        return obra.getId() == null
                ? "AUTO-" + UUID.randomUUID()
                : "LEGADO-" + obra.getId();
    }

    private String definirCodigoTombo(Obra obra, String codigoInformado) {
        return codigoInformado == null || codigoInformado.isBlank()
                ? gerarCodigoTombo(obra)
                : codigoInformado.trim();
    }

    private ObraBibliografica obterObraBibliografica(Long obraBibliograficaId) {
        if (obraBibliograficaId <= 0) {
            throw new IllegalArgumentException("A obra bibliográfica selecionada é inválida.");
        }
        return obrasBibliograficas.findById(obraBibliograficaId)
                .orElseThrow(() -> new ExcecaoRecursoNaoEncontrado(
                        "Obra bibliográfica não encontrada."));
    }

    private Edicao obterEdicaoDaObra(
            Long edicaoId,
            ObraBibliografica obraBibliografica) {
        if (edicaoId <= 0) {
            throw new IllegalArgumentException("A edição selecionada é inválida.");
        }
        Edicao edicao = edicoes.findById(edicaoId)
                .orElseThrow(() -> new ExcecaoRecursoNaoEncontrado(
                        "Edição não encontrada."));
        if (obraBibliografica.getId() == null
                || !obraBibliografica.getId().equals(
                edicao.getObraBibliografica().getId())) {
            throw new IllegalArgumentException(
                    "A edição selecionada não pertence à obra bibliográfica.");
        }
        return edicao;
    }
}
