package com.library.demo.usuario.aplicacao;

import java.util.Objects;

import com.library.demo.biblioteca.dominio.VinculoUsuarioBiblioteca;
import com.library.demo.usuario.aplicacao.dto.UsuarioGestaoResponse;
import com.library.demo.usuario.dominio.PerfilUsuario;
import com.library.demo.usuario.dominio.Usuario;

/** Projeção da conta global com as permissões do vínculo institucional. */
final class UsuarioGestaoMapper {
    private UsuarioGestaoMapper() { }

    static UsuarioGestaoResponse converter(
            VinculoUsuarioBiblioteca vinculo, VinculoUsuarioBiblioteca operador) {
        Usuario usuario = vinculo.getUsuario();
        boolean contaAtiva = Boolean.TRUE.equals(usuario.getAtivo());
        boolean vinculoAtivo = Boolean.TRUE.equals(vinculo.getAtivo());
        boolean proprioUsuario = Objects.equals(usuario.getId(), operador.getUsuario().getId());
        boolean administradorProtegido = vinculo.getPerfil() == PerfilUsuario.ADMINISTRADOR;
        boolean operadorAdministrador = operador.getPerfil() == PerfilUsuario.ADMINISTRADOR;
        return new UsuarioGestaoResponse(
                usuario.getId(), usuario.getNomeUsuario(), usuario.getEmail(), usuario.getTelefone(),
                vinculo.getPerfil().name(), contaAtiva && vinculoAtivo, contaAtiva, vinculoAtivo,
                usuario.getCriadoEm(), vinculo.getAtualizadoEm(), usuario.getFotoPerfilUrlResolvida(),
                usuario.getGoogleSubject() != null && !usuario.getGoogleSubject().isBlank(),
                operadorAdministrador && !proprioUsuario && !administradorProtegido,
                !proprioUsuario && !administradorProtegido,
                operadorAdministrador && !proprioUsuario && !administradorProtegido);
    }
}
