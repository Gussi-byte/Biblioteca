package com.library.demo.acervo.compatibilidade;

/** Estados de disponibilidade usados pelas regras de reserva e empréstimo. */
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
