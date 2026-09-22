package com.library.demo.shared.exception;

/** Recurso solicitado não existe; traduzido para HTTP 404. */
public class RecursoNaoEncontradoException extends RuntimeException {
    public RecursoNaoEncontradoException(String mensagem) {
        super(mensagem);
    }
}
