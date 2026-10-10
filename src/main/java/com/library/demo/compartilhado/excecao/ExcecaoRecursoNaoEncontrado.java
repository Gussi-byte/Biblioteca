package com.library.demo.compartilhado.excecao;

/** Recurso solicitado não existe; traduzido para HTTP 404. */
public class ExcecaoRecursoNaoEncontrado extends RuntimeException {
    public ExcecaoRecursoNaoEncontrado(String mensagem) {
        super(mensagem);
    }
}
