package com.library.demo.usuario.aplicacao;

import com.library.demo.biblioteca.dominio.VinculoUsuarioBiblioteca;
import com.library.demo.usuario.aplicacao.dto.UsuarioGestaoResponse;
import com.library.demo.usuario.dominio.RegrasGestaoUsuario;
import com.library.demo.usuario.dominio.Usuario;

/** Projeção da conta global com as permissões do vínculo institucional. */
final class UsuarioGestaoMapper {
    private UsuarioGestaoMapper() { }

    static UsuarioGestaoResponse converter(
            VinculoUsuarioBiblioteca vinculo, VinculoUsuarioBiblioteca operador) {
        Usuario usuario = vinculo.getUsuario();
        boolean contaAtiva = Boolean.TRUE.equals(usuario.getAtivo());
        boolean vinculoAtivo = Boolean.TRUE.equals(vinculo.getAtivo());
        boolean podeAlterarPerfil = RegrasGestaoUsuario.podeAlterarPerfil(operador, vinculo);
        return new UsuarioGestaoResponse(
                usuario.getId(), usuario.getNomeUsuario(), usuario.getEmail(), usuario.getTelefone(),
                vinculo.getPerfil().name(), contaAtiva && vinculoAtivo, contaAtiva, vinculoAtivo,
                usuario.getCriadoEm(), vinculo.getAtualizadoEm(), usuario.getFotoPerfilUrlResolvida(),
                usuario.getGoogleSubject() != null && !usuario.getGoogleSubject().isBlank(),
                podeAlterarPerfil,
                RegrasGestaoUsuario.podeAlterarAcesso(operador, vinculo),
                podeAlterarPerfil);
    }
}
