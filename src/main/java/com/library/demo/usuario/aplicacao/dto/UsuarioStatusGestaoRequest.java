package com.library.demo.usuario.aplicacao.dto;

import jakarta.validation.constraints.NotNull;

/** Ativação ou suspensão do acesso à biblioteca atual. */
public class UsuarioStatusGestaoRequest {

    @NotNull(message = "O estado do acesso é obrigatório.")
    private Boolean ativo;

    public Boolean getAtivo() {
        return ativo;
    }

    public void setAtivo(Boolean ativo) {
        this.ativo = ativo;
    }
}
