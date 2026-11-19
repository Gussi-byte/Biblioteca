package com.library.demo.usuario.seguranca;

import java.util.UUID;

import jakarta.servlet.http.HttpSession;
import jakarta.servlet.http.HttpServletRequest;

/** Marcador opaco da conta/biblioteca aberta; não concede autorização nem substitui CSRF. */
public final class ContextoNavegacao {
    private static final String CHAVE = ContextoNavegacao.class.getName();
    private static final String SNAPSHOT = CHAVE + ".snapshot";

    private ContextoNavegacao() { }

    public static String obter(HttpSession sessao) {
        synchronized (sessao) {
            if (sessao.getAttribute(CHAVE) instanceof String valor) return valor;
            return renovar(sessao);
        }
    }

    public static String renovar(HttpSession sessao) {
        synchronized (sessao) {
            String valor = UUID.randomUUID().toString();
            sessao.setAttribute(CHAVE, valor);
            return valor;
        }
    }

    public static void prepararRequisicao(HttpServletRequest requisicao) {
        var sessao = requisicao.getSession(false);
        if (sessao == null) throw new IllegalStateException("A sessão terminou antes da requisição.");
        requisicao.setAttribute(SNAPSHOT, obter(sessao));
    }

    public static String daRequisicao(HttpServletRequest requisicao) {
        if (requisicao.getAttribute(SNAPSHOT) instanceof String valor) return valor;
        return obter(requisicao.getSession());
    }
}
