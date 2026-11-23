package com.library.demo.usuario.aplicacao;

import com.library.demo.biblioteca.dominio.VinculoUsuarioBiblioteca;
import com.library.demo.biblioteca.persistencia.VinculoUsuarioBibliotecaRepository;
import com.library.demo.compartilhado.excecao.ExcecaoConflitoNegocio;
import com.library.demo.usuario.dominio.PerfilUsuario;

/** Mesma autorização institucional para consultas e alterações de gestão. */
final class AcessoGestaoUsuario {
    private AcessoGestaoUsuario() { }

    static VinculoUsuarioBiblioteca exigirOperador(
            VinculoUsuarioBibliotecaRepository vinculos, Long operadorId, Long bibliotecaId) {
        if (operadorId == null || operadorId <= 0) {
            throw new IllegalArgumentException("O identificador do operador é inválido.");
        }
        var operador = vinculos.findByUsuarioIdAndBibliotecaIdAndAtivoTrue(operadorId, bibliotecaId)
                .orElseThrow(() -> new ExcecaoConflitoNegocio(
                        "O operador não possui acesso ativo à unidade atual."));
        if (operador.getPerfil() != PerfilUsuario.BIBLIOTECARIO
                && operador.getPerfil() != PerfilUsuario.ADMINISTRADOR) {
            throw new ExcecaoConflitoNegocio("O perfil atual não pode gerenciar usuários.");
        }
        return operador;
    }
}
