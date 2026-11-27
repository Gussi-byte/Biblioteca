package com.library.demo.compartilhado.unitario;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import com.library.demo.compartilhado.excecao.ExcecaoRecursoNaoEncontrado;
import com.library.demo.compartilhado.web.ManipuladorExcecoesApi;

/** Confere códigos HTTP e mensagens seguras para falhas esperadas da API. */
class ManipuladorExcecoesApiTest {

    private final ManipuladorExcecoesApi manipulador = new ManipuladorExcecoesApi();

    @Test
    void recursoAusenteDeveRetornar404() {
        var resposta = manipulador.tratarNaoEncontrado(
                new ExcecaoRecursoNaoEncontrado("Obra não encontrada."));

        assertEquals(HttpStatus.NOT_FOUND, resposta.getStatusCode());
        assertEquals("Obra não encontrada.", resposta.getBody().getDetail());
    }

    @Test
    void mensagemNulaDeValidacaoNaoDeveCausarNovoErro() {
        var resposta = manipulador.tratarErroDeValidacao(new IllegalArgumentException());

        assertEquals(HttpStatus.BAD_REQUEST, resposta.getStatusCode());
        assertEquals("Requisição inválida.", resposta.getBody().getDetail());
    }
}
