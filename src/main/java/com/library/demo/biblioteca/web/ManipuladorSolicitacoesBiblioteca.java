package com.library.demo.biblioteca.web;

import com.library.demo.biblioteca.aplicacao.*;
import com.library.demo.compartilhado.web.ManipuladorExcecoesApi;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
public class ManipuladorSolicitacoesBiblioteca {
    private final ManipuladorExcecoesApi respostas;
    public ManipuladorSolicitacoesBiblioteca(ManipuladorExcecoesApi respostas) { this.respostas = respostas; }
    @ExceptionHandler(LimiteSolicitacaoBiblioteca.class)
    public ResponseEntity<ProblemDetail> limite(LimiteSolicitacaoBiblioteca erro) {
        var resposta = respostas.responderProblema(HttpStatus.TOO_MANY_REQUESTS, "LIMITE_CRIACAO_BIBLIOTECA", erro.getMessage());
        return ResponseEntity.status(resposta.getStatusCode()).headers(resposta.getHeaders())
                .header("Retry-After", "60").body(resposta.getBody());
    }
    @ExceptionHandler(CanalCriacaoBibliotecaIndisponivel.class)
    public ResponseEntity<ProblemDetail> indisponivel(CanalCriacaoBibliotecaIndisponivel erro) {
        return respostas.responderProblema(HttpStatus.SERVICE_UNAVAILABLE, "CRIACAO_BIBLIOTECA_INDISPONIVEL", erro.getMessage());
    }
}
