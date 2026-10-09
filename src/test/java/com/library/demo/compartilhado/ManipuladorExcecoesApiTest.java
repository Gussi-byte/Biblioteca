package com.library.demo.compartilhado;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import com.library.demo.compartilhado.excecao.ExcecaoRecursoNaoEncontrado;
import com.library.demo.compartilhado.excecao.ManipuladorExcecoesApi;

class ManipuladorExcecoesApiTest {

    private final ManipuladorExcecoesApi manipulador = new ManipuladorExcecoesApi();

    @Test
    void recursoAusenteDeveRetornar404() {
        var resposta = manipulador.tratarNaoEncontrado(
                new ExcecaoRecursoNaoEncontrado("Obra não encontrada."));

        assertEquals(HttpStatus.NOT_FOUND, resposta.getStatusCode());
        assertEquals("Obra não encontrada.", resposta.getBody().get("mensagem"));
    }

    @Test
    void mensagemNulaDeValidacaoNaoDeveCausarNovoErro() {
        var resposta = manipulador.tratarErroDeValidacao(new IllegalArgumentException());

        assertEquals(HttpStatus.BAD_REQUEST, resposta.getStatusCode());
        assertEquals("Requisição inválida.", resposta.getBody().get("mensagem"));
    }
}
