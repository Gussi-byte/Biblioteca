package com.library.demo.biblioteca.aplicacao;

public final class CanalCriacaoBibliotecaIndisponivel extends RuntimeException {
    private static final long serialVersionUID = 1L;
    public CanalCriacaoBibliotecaIndisponivel() {
        super("Os pedidos de criação estão temporariamente indisponíveis.");
    }
}
