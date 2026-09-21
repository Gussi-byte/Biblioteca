package com.library.demo.acervo.model;

public enum TipoObra {

    LIVRO("Livro"),
    JORNAL("Jornal"),
    REVISTA("Revista"),
    ARTIGO("Artigo");

    private final String descricao;

    TipoObra(String descricao) {
        this.descricao = descricao;
    }

    public String getDescricao() {
        return descricao;
    }
}