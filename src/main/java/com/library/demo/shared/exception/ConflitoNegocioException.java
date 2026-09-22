package com.library.demo.shared.exception;

/** Conflito com o estado atual do recurso; traduzido para HTTP 409. */
public class ConflitoNegocioException extends RuntimeException {
    public ConflitoNegocioException(String mensagem) {
        super(mensagem);
    }
}
