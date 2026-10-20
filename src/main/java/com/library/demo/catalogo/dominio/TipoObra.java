package com.library.demo.catalogo.dominio;

/** Tipos de material aceitos no catálogo da biblioteca. */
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
