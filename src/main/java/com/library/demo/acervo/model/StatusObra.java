package com.library.demo.acervo.model;

public enum StatusObra {

    DISPONIVEL("Disponível", "available"),
    EMPRESTADO("Emprestado", "borrowed"),
    RESERVADO("Reservado", "reserved"),
    REVISAO("Revisão", "maintenance"),
    RASCUNHO("Rascunho", "draft");

    private final String descricao;
    private final String cssClass;

    StatusObra(String descricao, String cssClass) {
        this.descricao = descricao;
        this.cssClass = cssClass;
    }

    public String getDescricao() {
        return descricao;
    }

    public String getCssClass() {
        return cssClass;
    }
}