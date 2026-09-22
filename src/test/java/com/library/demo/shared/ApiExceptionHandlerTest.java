package com.library.demo.shared;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import com.library.demo.shared.exception.ApiExceptionHandler;
import com.library.demo.shared.exception.RecursoNaoEncontradoException;

class ApiExceptionHandlerTest {

    private final ApiExceptionHandler handler = new ApiExceptionHandler();

    @Test
    void recursoAusenteDeveRetornar404() {
        var resposta = handler.tratarNaoEncontrado(
                new RecursoNaoEncontradoException("Obra não encontrada."));

        assertEquals(HttpStatus.NOT_FOUND, resposta.getStatusCode());
        assertEquals("Obra não encontrada.", resposta.getBody().get("mensagem"));
    }

    @Test
    void mensagemNulaDeValidacaoNaoDeveCausarNovoErro() {
        var resposta = handler.tratarErroDeValidacao(new IllegalArgumentException());

        assertEquals(HttpStatus.BAD_REQUEST, resposta.getStatusCode());
        assertEquals("Requisição inválida.", resposta.getBody().get("mensagem"));
    }
}
