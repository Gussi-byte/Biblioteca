package com.library.demo.usuario.security;

import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import jakarta.servlet.http.HttpSession;

/**
 * Guarda temporariamente na sessão qual operação iniciou o OAuth. O contexto é
 * consumido no sucesso ou na falha para evitar seu reaproveitamento acidental.
 */
public final class GoogleOAuthSession {

    private static final String FLUXO =
            GoogleOAuthSession.class.getName() + ".FLUXO";
    private static final String USUARIO_ID =
            GoogleOAuthSession.class.getName() + ".USUARIO_ID";

    private GoogleOAuthSession() {
    }

    public static void iniciarLogin(HttpSession session) {
        iniciar(session, Fluxo.LOGIN, null);
    }

    public static void iniciarCadastro(HttpSession session) {
        iniciar(session, Fluxo.CADASTRO, null);
    }

    public static void iniciarVinculo(HttpSession session, Long usuarioId) {
        iniciar(session, Fluxo.VINCULO, usuarioId);
    }

    public static Contexto consultar() {
        HttpSession session = sessaoAtual();

        if (session == null) {
            return contextoPadrao();
        }

        Object fluxoSalvo = session.getAttribute(FLUXO);
        Object usuarioIdSalvo = session.getAttribute(USUARIO_ID);

        Fluxo fluxo = fluxoSalvo instanceof Fluxo valor
                ? valor
                : Fluxo.LOGIN;
        Long usuarioId = usuarioIdSalvo instanceof Long valor
                ? valor
                : null;

        return new Contexto(fluxo, usuarioId);
    }

    public static Contexto consumir() {
        // Ler e remover no mesmo ponto torna o contexto de uso único.
        Contexto contexto = consultar();
        HttpSession session = sessaoAtual();

        if (session != null) {
            session.removeAttribute(FLUXO);
            session.removeAttribute(USUARIO_ID);
        }

        return contexto;
    }

    private static HttpSession sessaoAtual() {
        if (!(RequestContextHolder.getRequestAttributes()
                instanceof ServletRequestAttributes atributos)) {
            return null;
        }

        return atributos.getRequest().getSession(false);
    }

    private static Contexto contextoPadrao() {
        return new Contexto(Fluxo.LOGIN, null);
    }

    private static void iniciar(
            HttpSession session,
            Fluxo fluxo,
            Long usuarioId) {
        session.setAttribute(FLUXO, fluxo);

        if (usuarioId == null) {
            session.removeAttribute(USUARIO_ID);
        } else {
            session.setAttribute(USUARIO_ID, usuarioId);
        }
    }

    public enum Fluxo {
        LOGIN,
        CADASTRO,
        VINCULO
    }

    public record Contexto(Fluxo fluxo, Long usuarioId) {
    }
}
