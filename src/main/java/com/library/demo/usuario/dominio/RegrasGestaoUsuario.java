package com.library.demo.usuario.dominio;

import java.util.Objects;

import com.library.demo.biblioteca.dominio.VinculoUsuarioBiblioteca;

/** Permissões compartilhadas pelos comandos e pela apresentação da gestão. */
public final class RegrasGestaoUsuario {
    private RegrasGestaoUsuario() { }

    public static boolean podeAlterarAcesso(VinculoUsuarioBiblioteca operador, VinculoUsuarioBiblioteca alvo) {
        return (operador.getPerfil().podeAdministrar() || operador.getPerfil() == PerfilUsuario.BIBLIOTECARIO)
                && !Objects.equals(operador.getUsuario().getId(), alvo.getUsuario().getId())
                && alvo.getPerfil() != PerfilUsuario.GESTOR
                && (alvo.getPerfil() != PerfilUsuario.ADMINISTRADOR || operador.getPerfil() == PerfilUsuario.GESTOR);
    }

    public static boolean podeAlterarPerfil(VinculoUsuarioBiblioteca operador, VinculoUsuarioBiblioteca alvo) {
        return operador.getPerfil().podeAdministrar() && podeAlterarAcesso(operador, alvo);
    }
}
