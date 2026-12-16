package com.library.demo.usuario.dominio;

/** Perfis usados pela autorização de rotas e ações administrativas. */
public enum PerfilUsuario {

    LEITOR,
    BIBLIOTECARIO,
    ADMINISTRADOR,
    GESTOR;

    public boolean podeAdministrar() {
        return this == ADMINISTRADOR || this == GESTOR;
    }
}
