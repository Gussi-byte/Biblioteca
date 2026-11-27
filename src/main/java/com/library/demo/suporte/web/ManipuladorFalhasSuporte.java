package com.library.demo.suporte.web;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import com.library.demo.compartilhado.web.ManipuladorExcecoesApi;
import com.library.demo.suporte.aplicacao.CanalSuporteIndisponivel;
import com.library.demo.suporte.aplicacao.LimiteEnvioSuporte;

/** Mantém os códigos do canal sem expor respostas ou credenciais do provedor. */
@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice(assignableTypes = SuporteRestController.class)
public class ManipuladorFalhasSuporte {
    private final ManipuladorExcecoesApi erros;
    public ManipuladorFalhasSuporte(ManipuladorExcecoesApi erros) { this.erros = erros; }

    @ExceptionHandler(CanalSuporteIndisponivel.class)
    public ResponseEntity<ProblemDetail> indisponivel(CanalSuporteIndisponivel falha) {
        return erros.responderProblema(HttpStatus.SERVICE_UNAVAILABLE, "SUPORTE_INDISPONIVEL", falha.getMessage());
    }

    @ExceptionHandler(LimiteEnvioSuporte.class)
    public ResponseEntity<ProblemDetail> limite(LimiteEnvioSuporte falha) {
        var resposta = erros.responderProblema(HttpStatus.TOO_MANY_REQUESTS, "LIMITE_SUPORTE", falha.getMessage());
        return ResponseEntity.status(resposta.getStatusCode()).headers(resposta.getHeaders())
                .header("Retry-After", Long.toString(falha.segundos())).body(resposta.getBody());
    }
}
