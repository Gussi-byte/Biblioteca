package com.library.demo.usuario.aplicacao.dto;

import com.library.demo.usuario.dominio.PerfilUsuario;

import jakarta.validation.constraints.NotNull;

/** Novo perfil institucional de um usuário na biblioteca atual. */
public class UsuarioPerfilGestaoRequest {

    @NotNull(message = "O perfil é obrigatório.")
    private PerfilUsuario perfil;

    public PerfilUsuario getPerfil() {
        return perfil;
    }

    public void setPerfil(PerfilUsuario perfil) {
        this.perfil = perfil;
    }
}
