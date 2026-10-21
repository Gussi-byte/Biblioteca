package com.library.demo.reserva.dominio;

/** Estados da reserva e regras de transição consultadas pelo domínio. */
public enum StatusReserva {

    PENDENTE("Pendente", "pending"),
    APROVADA("Aprovada", "approved"),
    CANCELADA("Cancelada", "cancelled"),
    REJEITADA("Rejeitada", "rejected"),
    EXPIRADA("Expirada", "expired"),
    ATENDIDA("Atendida", "fulfilled");

    private final String descricao;
    private final String cssClass;

    StatusReserva(String descricao, String cssClass) {
        this.descricao = descricao;
        this.cssClass = cssClass;
    }

    public String getDescricao() {
        return descricao;
    }

    public String getCssClass() {
        return cssClass;
    }

    public boolean bloqueiaObra() {
        return this == PENDENTE || this == APROVADA;
    }

    public boolean permiteCancelamento() {
        return this == PENDENTE || this == APROVADA;
    }

    public boolean permiteAprovacao() {
        return this == PENDENTE;
    }

    public boolean permiteRejeicao() {
        return this == PENDENTE;
    }

    public boolean sujeitaExpiracao() {
        return this == APROVADA;
    }

    public boolean permiteAtendimento() {
        return this == APROVADA;
    }

    public boolean encerraReserva() {
        return this == CANCELADA
                || this == REJEITADA
                || this == EXPIRADA
                || this == ATENDIDA;
    }
}
