package com.library.demo.biblioteca.web.controller;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.library.demo.biblioteca.dominio.ExcecaoAcessoBiblioteca;
import com.library.demo.compartilhado.web.ManipuladorExcecoesApi;

/** Traduz a recusa institucional antes do fallback de falhas inesperadas. */
@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
public class ManipuladorAcessoBiblioteca {
    private final ManipuladorExcecoesApi respostas;

    public ManipuladorAcessoBiblioteca(ManipuladorExcecoesApi respostas) {
        this.respostas = respostas;
    }

    @ExceptionHandler(ExcecaoAcessoBiblioteca.class)
    public ResponseEntity<ProblemDetail> acessoInstitucionalNegado(ExcecaoAcessoBiblioteca erro) {
        return respostas.responderAcessoNegado("ACESSO_BIBLIOTECA_NEGADO",
                "A conta não possui acesso ativo à biblioteca selecionada.");
    }
}
