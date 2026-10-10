package com.library.demo.usuario.seguranca;

import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import jakarta.servlet.http.HttpSession;

/**
 * Guarda temporariamente na sessão qual operação iniciou o OAuth. O contexto é
 * consumido no sucesso ou na falha para evitar seu reaproveitamento acidental.
 */
public final class SessaoOAuthGoogle {

    private static final String FLUXO =
            SessaoOAuthGoogle.class.getName() + ".FLUXO";
    private static final String USUARIO_ID =
            SessaoOAuthGoogle.class.getName() + ".USUARIO_ID";

    private SessaoOAuthGoogle() {
    }

    public static void iniciarLogin(HttpSession sessao) {
        iniciar(sessao, Fluxo.LOGIN, null);
    }

    public static void iniciarCadastro(HttpSession sessao) {
        iniciar(sessao, Fluxo.CADASTRO, null);
    }

    public static void iniciarVinculo(HttpSession sessao, Long usuarioId) {
        iniciar(sessao, Fluxo.VINCULO, usuarioId);
    }

    public static Contexto consultar() {
        HttpSession sessao = sessaoAtual();

        if (sessao == null) {
            return contextoPadrao();
        }

        Object fluxoSalvo = sessao.getAttribute(FLUXO);
        Object usuarioIdSalvo = sessao.getAttribute(USUARIO_ID);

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
        HttpSession sessao = sessaoAtual();

        if (sessao != null) {
            sessao.removeAttribute(FLUXO);
            sessao.removeAttribute(USUARIO_ID);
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
            HttpSession sessao,
            Fluxo fluxo,
            Long usuarioId) {
        sessao.setAttribute(FLUXO, fluxo);

        if (usuarioId == null) {
            sessao.removeAttribute(USUARIO_ID);
        } else {
            sessao.setAttribute(USUARIO_ID, usuarioId);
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
