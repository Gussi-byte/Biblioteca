package com.library.demo.acervo.aplicacao;

import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.library.demo.acervo.capa.ArmazenamentoCapaService;
import com.library.demo.acervo.aplicacao.dto.item.ItemAcervoCriacaoRequest;
import com.library.demo.acervo.compatibilidade.Obra;
import com.library.demo.acervo.compatibilidade.ObraService;
import com.library.demo.acervo.dominio.RegistroAcervo;
import com.library.demo.acervo.persistencia.RegistroAcervoRepository;
import com.library.demo.catalogo.aplicacao.dto.externo.CapaExternaResponse;
import com.library.demo.catalogo.aplicacao.dto.externo.EdicaoExternaResumoResponse;
import com.library.demo.catalogo.aplicacao.dto.externo.ObraExternaDetalheResponse;
import com.library.demo.catalogo.dominio.Edicao;
import com.library.demo.catalogo.dominio.ObraBibliografica;
import com.library.demo.catalogo.dominio.ReferenciaCatalogoExterno;
import com.library.demo.catalogo.dominio.TipoRecursoCatalogoExterno;
import com.library.demo.catalogo.persistencia.ReferenciaCatalogoExternoRepository;
import com.library.demo.compartilhado.excecao.ExcecaoConflitoNegocio;
import com.library.demo.compartilhado.excecao.ExcecaoRecursoNaoEncontrado;
import com.library.demo.integracao.aplicacao.ConsultaIntegracaoExternaService;
import com.library.demo.integracao.dominio.CodigoIntegracaoExterna;
import com.library.demo.integracao.dominio.IntegracaoExterna;

/** Persiste uma seleção externa e seus vínculos locais em uma única transação. */
@Service
public class PersistenciaImportacaoCatalogoExternoService {

    private final ObraService obras;
    private final RegistroAcervoRepository registros;
    private final ReferenciaCatalogoExternoRepository referencias;
    private final ConsultaIntegracaoExternaService integracoes;
    private final ArmazenamentoCapaService armazenamentoCapas;

    public PersistenciaImportacaoCatalogoExternoService(
            ObraService obras,
            RegistroAcervoRepository registros,
            ReferenciaCatalogoExternoRepository referencias,
            ConsultaIntegracaoExternaService integracoes,
            ArmazenamentoCapaService armazenamentoCapas) {
        this.obras = obras;
        this.registros = registros;
        this.referencias = referencias;
        this.integracoes = integracoes;
        this.armazenamentoCapas = armazenamentoCapas;
    }

    @Transactional
    public Obra importarOpenLibrary(
            ObraExternaDetalheResponse obraExterna,
            EdicaoExternaResumoResponse edicaoExterna,
            CapaExternaResponse capaExterna,
            Obra dadosEditaveis,
            String autoresNomes,
            String categoriasNomes,
            MultipartFile arquivoCapa,
            ItemAcervoCriacaoRequest dadosLocais) {
        validarSelecao(obraExterna, edicaoExterna, dadosEditaveis);
        IntegracaoExterna integracao = integracoes.exigirAtiva(
                CodigoIntegracaoExterna.OPEN_LIBRARY);

        Optional<ReferenciaCatalogoExterno> referenciaObra = buscarReferencia(
                TipoRecursoCatalogoExterno.OBRA,
                obraExterna.idExterno());
        Optional<ReferenciaCatalogoExterno> referenciaEdicao = buscarReferencia(
                TipoRecursoCatalogoExterno.EDICAO,
                edicaoExterna.idExterno());

        ObraBibliografica obraExistente = referenciaObra
                .map(referencia -> referencia.getObraBibliografica())
                .orElseGet(() -> referenciaEdicao
                        .map(referencia -> referencia.getEdicao())
                        .map(edicao -> edicao.getObraBibliografica())
                        .orElse(null));
        Edicao edicaoExistente = referenciaEdicao
                .map(referencia -> referencia.getEdicao())
                .orElse(null);
        validarReferenciasCompativeis(obraExistente, edicaoExistente);

        completarDadosAusentes(dadosEditaveis, obraExterna, edicaoExterna);
        aplicarCapaExterna(
                dadosEditaveis,
                edicaoExistente,
                arquivoCapa,
                capaExterna);
        ItemAcervoCriacaoRequest complemento = prepararComplemento(
                dadosLocais,
                obraExistente,
                edicaoExistente,
                edicaoExterna);
        String categoriasPadrao = obraExterna.categoriasSugeridas() == null
                ? null
                : String.join(",", obraExterna.categoriasSugeridas());
        String categorias = textoOuPadrao(categoriasNomes, categoriasPadrao);

        Obra obraSalva = obras.salvarComRelacionamentos(
                dadosEditaveis,
                autoresNomes,
                categorias,
                arquivoCapa,
                complemento);
        RegistroAcervo registro = registros
                .findByObraLegadaIdAndBibliotecaId(
                        obraSalva.getId(),
                        obraSalva.getBiblioteca().getId())
                .orElseThrow(() -> new ExcecaoRecursoNaoEncontrado(
                        "O registro importado não foi criado no acervo."));
        Edicao edicaoLocal = registro.getEdicao();
        ObraBibliografica obraLocal = edicaoLocal.getObraBibliografica();

        if (referenciaObra.isEmpty()) {
            referencias.save(ReferenciaCatalogoExterno.paraObra(
                    integracao,
                    obraExterna.idExterno(),
                    obraExterna.identificadorCapa(),
                    obraLocal));
        }
        if (referenciaEdicao.isEmpty()) {
            referencias.save(ReferenciaCatalogoExterno.paraEdicao(
                    integracao,
                    edicaoExterna.idExterno(),
                    edicaoExterna.identificadorCapa(),
                    edicaoLocal));
        }
        return obraSalva;
    }

    private void aplicarCapaExterna(
            Obra obra,
            Edicao edicaoExistente,
            MultipartFile arquivoEnviado,
            CapaExternaResponse capaExterna) {
        if (arquivoEnviado != null && !arquivoEnviado.isEmpty()) {
            return;
        }
        if (edicaoExistente != null
                && edicaoExistente.getNomeArquivoCapa() != null) {
            return;
        }
        if (capaExterna == null || capaExterna.conteudo().length == 0) {
            return;
        }
        String nomeArquivo = armazenamentoCapas.salvarCapaExterna(
                capaExterna.conteudo(),
                capaExterna.nomeArquivo(),
                capaExterna.tipoConteudo());
        obra.setNomeArquivoCapa(nomeArquivo);
        if (edicaoExistente != null) {
            edicaoExistente.definirCapa(nomeArquivo);
        }
    }

    private Optional<ReferenciaCatalogoExterno> buscarReferencia(
            TipoRecursoCatalogoExterno tipo,
            String identificador) {
        return referencias
                .findByIntegracaoExternaCodigoAndTipoRecursoAndIdentificadorExterno(
                        CodigoIntegracaoExterna.OPEN_LIBRARY,
                        tipo,
                        identificador);
    }

    private void validarSelecao(
            ObraExternaDetalheResponse obraExterna,
            EdicaoExternaResumoResponse edicaoExterna,
            Obra dadosEditaveis) {
        if (obraExterna == null || edicaoExterna == null || dadosEditaveis == null) {
            throw new IllegalArgumentException(
                    "Selecione uma obra e uma edição para importar.");
        }
        if (!obraExterna.idExterno().equals(edicaoExterna.obraExternaId())) {
            throw new IllegalArgumentException(
                    "A edição externa não pertence à obra selecionada.");
        }
    }

    private void validarReferenciasCompativeis(
            ObraBibliografica obra,
            Edicao edicao) {
        if (obra != null && edicao != null
                && !obra.getId().equals(edicao.getObraBibliografica().getId())) {
            throw new ExcecaoConflitoNegocio(
                    "As referências externas da obra e da edição são incompatíveis.");
        }
    }

    private ItemAcervoCriacaoRequest prepararComplemento(
            ItemAcervoCriacaoRequest dados,
            ObraBibliografica obra,
            Edicao edicao,
            EdicaoExternaResumoResponse externa) {
        ItemAcervoCriacaoRequest locais = dados == null
                ? ItemAcervoCriacaoRequest.compatibilidadeLegada()
                : dados;
        return new ItemAcervoCriacaoRequest(
                obra == null ? null : obra.getId(),
                edicao == null ? null : edicao.getId(),
                textoOuPadrao(locais.editora(), externa.editora()),
                locais.codigoTombo(),
                locais.condicao(),
                locais.localizacao(),
                locais.observacoes());
    }

    private void completarDadosAusentes(
            Obra destino,
            ObraExternaDetalheResponse obra,
            EdicaoExternaResumoResponse edicao) {
        destino.setTitulo(textoOuPadrao(destino.getTitulo(), obra.titulo()));
        destino.setSubtitulo(textoOuPadrao(
                destino.getSubtitulo(),
                textoOuPadrao(obra.subtitulo(), edicao.subtitulo())));
        destino.setDescricao(textoOuPadrao(destino.getDescricao(), obra.descricao()));
        if (destino.getTipo() == null) {
            destino.setTipo(obra.tipo());
        }
        if (destino.getAnoPublicacao() == null) {
            destino.setAnoPublicacao(edicao.anoPublicacao());
        }
        destino.setIsbn(textoOuPadrao(destino.getIsbn(), edicao.isbn()));
        destino.setEdicao(textoOuPadrao(destino.getEdicao(), edicao.numeroEdicao()));
        destino.setVolume(textoOuPadrao(destino.getVolume(), edicao.volume()));
        destino.setIdioma(textoOuPadrao(destino.getIdioma(), edicao.idioma()));
        if (destino.getQuantidadePaginas() == null) {
            destino.setQuantidadePaginas(edicao.quantidadePaginas());
        }
    }

    private String textoOuPadrao(String valor, String padrao) {
        return valor == null || valor.isBlank() ? padrao : valor.trim();
    }
}
