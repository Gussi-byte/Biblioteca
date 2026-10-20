package com.library.demo.acervo.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.library.demo.acervo.dto.EdicaoAcervoCriadaDTO;
import com.library.demo.acervo.dto.AlterarSituacaoRegistroDTO;
import com.library.demo.acervo.dto.ExemplarCriadoDTO;
import com.library.demo.acervo.dto.ExemplarResumoDTO;
import com.library.demo.acervo.dto.NovaEdicaoAcervoDTO;
import com.library.demo.acervo.dto.NovoExemplarDTO;
import com.library.demo.acervo.dto.NovoRegistroAcervoDTO;
import com.library.demo.acervo.dto.RegistroAcervoCriadoDTO;
import com.library.demo.acervo.dto.RegistroAcervoDetalheDTO;
import com.library.demo.acervo.dto.SituacaoRegistroAcervoDTO;
import com.library.demo.acervo.model.Edicao;
import com.library.demo.acervo.model.Exemplar;
import com.library.demo.acervo.model.ObraBibliografica;
import com.library.demo.acervo.model.RegistroAcervo;
import com.library.demo.acervo.model.SituacaoRegistroAcervo;
import com.library.demo.acervo.repository.EdicaoRepository;
import com.library.demo.acervo.repository.ExemplarRepository;
import com.library.demo.acervo.repository.ObraBibliograficaRepository;
import com.library.demo.acervo.repository.RegistroAcervoRepository;
import com.library.demo.biblioteca.model.Biblioteca;
import com.library.demo.biblioteca.servico.ServicoBibliotecaAtual;
import com.library.demo.compartilhado.excecao.ExcecaoConflitoNegocio;
import com.library.demo.compartilhado.excecao.ExcecaoRecursoNaoEncontrado;

/** Casos de uso administrativos do novo modelo de acervo. */
@Service
public class AcervoAdministrativoService {

    private final ObraBibliograficaRepository obrasBibliograficas;
    private final EdicaoRepository edicoes;
    private final RegistroAcervoRepository registros;
    private final ExemplarRepository exemplares;
    private final ServicoBibliotecaAtual bibliotecaAtual;

    public AcervoAdministrativoService(
            ObraBibliograficaRepository obrasBibliograficas,
            EdicaoRepository edicoes,
            RegistroAcervoRepository registros,
            ExemplarRepository exemplares,
            ServicoBibliotecaAtual bibliotecaAtual) {
        this.obrasBibliograficas = obrasBibliograficas;
        this.edicoes = edicoes;
        this.registros = registros;
        this.exemplares = exemplares;
        this.bibliotecaAtual = bibliotecaAtual;
    }

    /** Cria uma edição compartilhada e a registra na biblioteca ativa. */
    @Transactional
    public EdicaoAcervoCriadaDTO cadastrarEdicao(
            Long obraBibliograficaId,
            NovaEdicaoAcervoDTO dados) {
        validarId(obraBibliograficaId, "A obra bibliográfica é obrigatória.");
        validarEdicao(dados);

        ObraBibliografica obra = obrasBibliograficas.findById(obraBibliograficaId)
                .orElseThrow(() -> new ExcecaoRecursoNaoEncontrado(
                        "Obra bibliográfica não encontrada."));
        Biblioteca biblioteca = bibliotecaAtual.obter();

        Edicao edicao = edicoes.save(Edicao.nova(
                obra,
                dados.anoPublicacao(),
                dados.editora(),
                dados.isbn(),
                dados.numeroEdicao(),
                dados.volume(),
                dados.idioma(),
                dados.quantidadePaginas()));
        RegistroAcervo registro = registros.save(RegistroAcervo.registrar(
                biblioteca,
                edicao,
                dados.codigoCdu()));

        return new EdicaoAcervoCriadaDTO(
                obra.getId(),
                edicao.getId(),
                registro.getId());
    }

    /** Vincula uma edição já existente ao acervo da biblioteca ativa. */
    @Transactional
    public RegistroAcervoCriadoDTO registrarEdicaoExistente(
            Long edicaoId,
            NovoRegistroAcervoDTO dados) {
        validarId(edicaoId, "A edição é obrigatória.");
        if (dados == null) {
            throw new IllegalArgumentException("Os dados do registro são obrigatórios.");
        }

        Biblioteca biblioteca = bibliotecaAtual.obter();
        Edicao edicao = edicoes.findById(edicaoId)
                .orElseThrow(() -> new ExcecaoRecursoNaoEncontrado(
                        "Edição não encontrada."));
        if (registros.existsByEdicaoIdAndBibliotecaId(edicaoId, biblioteca.getId())) {
            throw new ExcecaoConflitoNegocio(
                    "Esta edição já pertence ao acervo da biblioteca ativa.");
        }

        RegistroAcervo registro = registros.save(RegistroAcervo.registrar(
                biblioteca,
                edicao,
                dados.codigoCdu()));
        return new RegistroAcervoCriadoDTO(edicaoId, registro.getId());
    }

    /** Adiciona uma cópia física somente a um registro da biblioteca ativa. */
    @Transactional
    public ExemplarCriadoDTO cadastrarExemplar(
            Long registroAcervoId,
            NovoExemplarDTO dados) {
        validarId(registroAcervoId, "O registro de acervo é obrigatório.");
        if (dados == null || dados.codigoTombo() == null
                || dados.codigoTombo().isBlank()) {
            throw new IllegalArgumentException("O código de tombo é obrigatório.");
        }

        Biblioteca biblioteca = bibliotecaAtual.obter();
        RegistroAcervo registro = registros
                .findByIdAndBibliotecaId(registroAcervoId, biblioteca.getId())
                .orElseThrow(() -> new ExcecaoRecursoNaoEncontrado(
                        "Registro de acervo não encontrado na biblioteca ativa."));
        if (exemplares.countByRegistroAcervoIdAndBibliotecaId(
                registroAcervoId,
                biblioteca.getId()) > 0) {
            throw new ExcecaoConflitoNegocio(
                    "Múltiplos exemplares serão liberados após a migração dos empréstimos.");
        }
        String codigoTombo = dados.codigoTombo().trim();
        if (exemplares.existsByBibliotecaIdAndCodigoTomboIgnoreCase(
                biblioteca.getId(),
                codigoTombo)) {
            throw new ExcecaoConflitoNegocio(
                    "Já existe um exemplar com este código de tombo na biblioteca ativa.");
        }

        Exemplar exemplar = exemplares.save(Exemplar.novo(
                registro,
                codigoTombo,
                dados.condicao(),
                dados.localizacao(),
                dados.observacoes()));
        return new ExemplarCriadoDTO(
                registro.getId(),
                exemplar.getId(),
                exemplar.getCodigoTombo(),
                exemplar.getStatus(),
                exemplar.getCondicao());
    }

    /** Consulta o registro somente dentro da biblioteca ativa. */
    @Transactional(readOnly = true)
    public RegistroAcervoDetalheDTO detalharRegistro(Long registroAcervoId) {
        validarId(registroAcervoId, "O registro de acervo é obrigatório.");
        Biblioteca biblioteca = bibliotecaAtual.obter();
        RegistroAcervo registro = registros
                .findByIdAndBibliotecaId(registroAcervoId, biblioteca.getId())
                .orElseThrow(() -> new ExcecaoRecursoNaoEncontrado(
                        "Registro de acervo não encontrado na biblioteca ativa."));
        Edicao edicao = registro.getEdicao();
        ObraBibliografica obra = edicao.getObraBibliografica();
        List<ExemplarResumoDTO> copias = exemplares
                .findAllByRegistroAcervoIdAndBibliotecaIdOrderByIdAsc(
                        registroAcervoId,
                        biblioteca.getId())
                .stream()
                .map(exemplar -> new ExemplarResumoDTO(
                        exemplar.getId(),
                        exemplar.getCodigoTombo(),
                        exemplar.getStatus(),
                        exemplar.getCondicao(),
                        exemplar.getLocalizacao(),
                        exemplar.getObservacoes()))
                .toList();

        return new RegistroAcervoDetalheDTO(
                registro.getId(),
                obra.getId(),
                obra.getTitulo(),
                edicao.getId(),
                edicao.getAnoPublicacao(),
                edicao.getEditora(),
                edicao.getIsbn(),
                edicao.getEdicao(),
                edicao.getIdioma(),
                edicao.getQuantidadePaginas(),
                registro.getCodigoCdu(),
                registro.getSituacao(),
                copias);
    }

    /** Publica ou retira um registro sem apagar sua identidade e seus exemplares. */
    @Transactional
    public SituacaoRegistroAcervoDTO alterarSituacao(
            Long registroAcervoId,
            AlterarSituacaoRegistroDTO dados) {
        validarId(registroAcervoId, "O registro de acervo é obrigatório.");
        if (dados == null || dados.situacao() == null) {
            throw new IllegalArgumentException("A situação do registro é obrigatória.");
        }

        Biblioteca biblioteca = bibliotecaAtual.obter();
        RegistroAcervo registro = registros
                .findByIdAndBibliotecaId(registroAcervoId, biblioteca.getId())
                .orElseThrow(() -> new ExcecaoRecursoNaoEncontrado(
                        "Registro de acervo não encontrado na biblioteca ativa."));

        if (dados.situacao() == SituacaoRegistroAcervo.ATIVO
                && exemplares.countByRegistroAcervoIdAndBibliotecaId(
                        registroAcervoId,
                        biblioteca.getId()) == 0) {
            throw new ExcecaoConflitoNegocio(
                    "O registro precisa de um exemplar antes da publicação.");
        }
        if (dados.situacao() == SituacaoRegistroAcervo.RASCUNHO
                && registro.getSituacao() != SituacaoRegistroAcervo.RASCUNHO) {
            throw new ExcecaoConflitoNegocio(
                    "Um registro publicado deve ser inativado, não devolvido a rascunho.");
        }

        registro.alterarSituacao(dados.situacao());
        RegistroAcervo salvo = registros.save(registro);
        return new SituacaoRegistroAcervoDTO(salvo.getId(), salvo.getSituacao());
    }

    private void validarEdicao(NovaEdicaoAcervoDTO dados) {
        if (dados == null) {
            throw new IllegalArgumentException("Os dados da edição são obrigatórios.");
        }
        if (dados.anoPublicacao() != null
                && (dados.anoPublicacao() < 0 || dados.anoPublicacao() > 9999)) {
            throw new IllegalArgumentException("O ano de publicação é inválido.");
        }
        if (dados.quantidadePaginas() != null && dados.quantidadePaginas() <= 0) {
            throw new IllegalArgumentException("A quantidade de páginas deve ser positiva.");
        }
    }

    private void validarId(Long id, String mensagem) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException(mensagem);
        }
    }
}
