package com.library.demo.acervo.aplicacao;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.library.demo.acervo.dominio.RegistroAcervo;
import com.library.demo.acervo.dominio.SituacaoRegistroAcervo;
import com.library.demo.acervo.persistencia.ExemplarRepository;
import com.library.demo.acervo.persistencia.RegistroAcervoRepository;
import com.library.demo.acervo.aplicacao.dto.exemplar.ExemplarResumoResponse;
import com.library.demo.acervo.aplicacao.dto.registro.RegistroSituacaoAtualizacaoRequest;
import com.library.demo.acervo.aplicacao.dto.registro.RegistroDetalheResponse;
import com.library.demo.acervo.aplicacao.dto.registro.RegistroSituacaoResponse;
import com.library.demo.biblioteca.dominio.Biblioteca;
import com.library.demo.biblioteca.aplicacao.ServicoBibliotecaAtual;
import com.library.demo.catalogo.dominio.Edicao;
import com.library.demo.catalogo.dominio.ObraBibliografica;
import com.library.demo.compartilhado.excecao.ExcecaoConflitoNegocio;
import com.library.demo.compartilhado.excecao.ExcecaoRecursoNaoEncontrado;

/** Consulta e altera os registros institucionais da biblioteca ativa. */
@Service
public class GestaoRegistroService {

    private final RegistroAcervoRepository registros;
    private final ExemplarRepository exemplares;
    private final ServicoBibliotecaAtual bibliotecaAtual;

    public GestaoRegistroService(
            RegistroAcervoRepository registros,
            ExemplarRepository exemplares,
            ServicoBibliotecaAtual bibliotecaAtual) {
        this.registros = registros;
        this.exemplares = exemplares;
        this.bibliotecaAtual = bibliotecaAtual;
    }

    /** Consulta o registro somente dentro da biblioteca ativa. */
    @Transactional(readOnly = true)
    public RegistroDetalheResponse detalharRegistro(Long registroAcervoId) {
        ValidacaoAcervo.validarId(
                registroAcervoId,
                "O registro de acervo é obrigatório.");
        Biblioteca biblioteca = bibliotecaAtual.obter();
        RegistroAcervo registro = obterRegistro(registroAcervoId, biblioteca);
        Edicao edicao = registro.getEdicao();
        ObraBibliografica obra = edicao.getObraBibliografica();
        List<ExemplarResumoResponse> copias = exemplares
                .findAllByRegistroAcervoIdAndBibliotecaIdOrderByIdAsc(
                        registroAcervoId,
                        biblioteca.getId())
                .stream()
                .map(exemplar -> new ExemplarResumoResponse(
                        exemplar.getId(),
                        exemplar.getCodigoTombo(),
                        exemplar.getStatus(),
                        exemplar.getCondicao(),
                        exemplar.getLocalizacao(),
                        exemplar.getObservacoes()))
                .toList();

        return new RegistroDetalheResponse(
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

    /** Publica ou retira um registro sem apagar sua identidade e exemplares. */
    @Transactional
    public RegistroSituacaoResponse alterarSituacao(
            Long registroAcervoId,
            RegistroSituacaoAtualizacaoRequest dados) {
        ValidacaoAcervo.validarId(
                registroAcervoId,
                "O registro de acervo é obrigatório.");
        if (dados == null || dados.situacao() == null) {
            throw new IllegalArgumentException(
                    "A situação do registro é obrigatória.");
        }

        Biblioteca biblioteca = bibliotecaAtual.obter();
        RegistroAcervo registro = obterRegistro(registroAcervoId, biblioteca);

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
        return new RegistroSituacaoResponse(salvo.getId(), salvo.getSituacao());
    }

    private RegistroAcervo obterRegistro(
            Long registroAcervoId,
            Biblioteca biblioteca) {
        return registros.findByIdAndBibliotecaId(
                registroAcervoId,
                biblioteca.getId())
                .orElseThrow(() -> new ExcecaoRecursoNaoEncontrado(
                        "Registro de acervo não encontrado na biblioteca ativa."));
    }
}
