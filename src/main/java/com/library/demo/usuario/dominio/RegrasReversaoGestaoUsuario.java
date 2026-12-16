package com.library.demo.usuario.dominio;

import com.library.demo.biblioteca.dominio.VinculoUsuarioBiblioteca;

/** Mesma elegibilidade na leitura do histórico e na execução da reversão. */
public final class RegrasReversaoGestaoUsuario {
    private RegrasReversaoGestaoUsuario() { }

    public static boolean podeReverter(VinculoUsuarioBiblioteca operador, VinculoUsuarioBiblioteca alvo,
            HistoricoGestaoUsuario alteracao, boolean maisRecenteDoTipo) {
        return RegrasGestaoUsuario.podeAlterarPerfil(operador, alvo)
                && maisRecenteDoTipo
                && alteracao.getRevertidoEm() == null
                && (alteracao.getTipo() != TipoAlteracaoGestaoUsuario.PERFIL
                        || !PerfilUsuario.GESTOR.name().equals(alteracao.getValorAnterior()))
                && estadoAtual(alvo, alteracao.getTipo()).equals(alteracao.getValorNovo());
    }

    private static String estadoAtual(VinculoUsuarioBiblioteca alvo, TipoAlteracaoGestaoUsuario tipo) {
        return tipo == TipoAlteracaoGestaoUsuario.PERFIL
                ? alvo.getPerfil().name()
                : Boolean.toString(Boolean.TRUE.equals(alvo.getAtivo()));
    }
}
