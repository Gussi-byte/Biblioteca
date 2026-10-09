package com.library.demo.compartilhado.excecao;

/** Conflito com o estado atual do recurso; traduzido para HTTP 409. */
public class ExcecaoConflitoNegocio extends RuntimeException {
    public ExcecaoConflitoNegocio(String mensagem) {
        super(mensagem);
    }
}
