package com.library.demo.biblioteca.aplicacao;

/** Recusa controlada de cota ou taxa; não mantém uma fila de espera. */
public final class LimiteSolicitacaoBiblioteca extends RuntimeException {
    private static final long serialVersionUID = 1L;
    public LimiteSolicitacaoBiblioteca(String mensagem) { super(mensagem); }
}
