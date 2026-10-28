package com.library.demo.acervo.aplicacao;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.library.demo.acervo.dominio.Exemplar;
import com.library.demo.acervo.dominio.RegistroAcervo;
import com.library.demo.acervo.persistencia.ExemplarRepository;
import com.library.demo.acervo.persistencia.RegistroAcervoRepository;
import com.library.demo.acervo.aplicacao.dto.exemplar.ExemplarCriacaoResponse;
import com.library.demo.acervo.aplicacao.dto.exemplar.ExemplarCriacaoRequest;
import com.library.demo.biblioteca.dominio.Biblioteca;
import com.library.demo.biblioteca.aplicacao.ServicoBibliotecaAtual;
import com.library.demo.compartilhado.excecao.ExcecaoConflitoNegocio;
import com.library.demo.compartilhado.excecao.ExcecaoRecursoNaoEncontrado;

/** Administra as copias fisicas pertencentes a biblioteca ativa. */
@Service
public class GestaoExemplarService {

    private final RegistroAcervoRepository registros;
    private final ExemplarRepository exemplares;
    private final ServicoBibliotecaAtual bibliotecaAtual;

    public GestaoExemplarService(
            RegistroAcervoRepository registros,
            ExemplarRepository exemplares,
            ServicoBibliotecaAtual bibliotecaAtual) {
        this.registros = registros;
        this.exemplares = exemplares;
        this.bibliotecaAtual = bibliotecaAtual;
    }

    /** Adiciona uma copia fisica somente a um registro da biblioteca ativa. */
    @Transactional
    public ExemplarCriacaoResponse cadastrarExemplar(
            Long registroAcervoId,
            ExemplarCriacaoRequest dados) {
        ValidacaoAcervo.validarId(
                registroAcervoId,
                "O registro de acervo é obrigatório.");
        if (dados == null || dados.codigoTombo() == null
                || dados.codigoTombo().isBlank()) {
            throw new IllegalArgumentException(
                    "O código de tombo é obrigatório.");
        }

        Biblioteca biblioteca = bibliotecaAtual.obter();
        RegistroAcervo registro = registros
                .findByIdAndBibliotecaId(
                        registroAcervoId,
                        biblioteca.getId())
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
        return new ExemplarCriacaoResponse(
                registro.getId(),
                exemplar.getId(),
                exemplar.getCodigoTombo(),
                exemplar.getStatus(),
                exemplar.getCondicao());
    }
}
