package com.library.demo.usuario.seguranca;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.UUID;

import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

/** Intenção por início OAuth; o callback recebe apenas o contexto ligado ao seu state. */
public final class SessaoOAuthGoogle {
    private static final String INICIOS = SessaoOAuthGoogle.class.getName() + ".inicios";
    private static final String CONTEXTO = SessaoOAuthGoogle.class.getName() + ".contexto";
    static final int LIMITE = 5;
    static final long VALIDADE_SEGUNDOS = 600;

    private SessaoOAuthGoogle() { }

    public static String iniciarLogin(HttpSession sessao) { return iniciar(sessao, Fluxo.LOGIN, null); }
    public static String iniciarCadastro(HttpSession sessao) { return iniciar(sessao, Fluxo.CADASTRO, null); }
    public static String iniciarVinculo(HttpSession sessao, Long usuarioId) {
        if (usuarioId == null) throw new IllegalArgumentException("A conta é obrigatória para vincular o Google.");
        return iniciar(sessao, Fluxo.VINCULO, usuarioId);
    }

    public static Contexto consultar() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes atributos
                && atributos.getRequest().getAttribute(CONTEXTO) instanceof Contexto contexto) return contexto;
        return new Contexto(Fluxo.LOGIN, null);
    }

    public static Contexto consumir() {
        Contexto contexto = consultar();
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes atributos) {
            atributos.getRequest().removeAttribute(CONTEXTO);
        }
        return contexto;
    }

    static void prepararCallback(HttpServletRequest requisicao, Contexto contexto) {
        requisicao.setAttribute(CONTEXTO, contexto);
    }

    static Inicio retirarInicio(HttpServletRequest requisicao) {
        var sessao = requisicao.getSession();
        String identificador = requisicao.getParameter("fluxo");
        if (identificador == null) {
            return new Inicio(new Contexto(Fluxo.LOGIN, null), ContextoNavegacao.obter(sessao), Instant.now());
        }
        synchronized (sessao) {
            var inicios = inicios(sessao);
            Inicio inicio = inicios.remove(identificador);
            if (inicio == null || inicio.instante().plusSeconds(VALIDADE_SEGUNDOS).isBefore(Instant.now())
                    || !inicio.navegacao().equals(ContextoNavegacao.obter(sessao))) {
                throw new OAuth2AuthenticationException("oauth2_inicio_invalido");
            }
            return inicio;
        }
    }

    private static String iniciar(HttpSession sessao, Fluxo fluxo, Long usuarioId) {
        synchronized (sessao) {
            var inicios = inicios(sessao);
            Instant agora = Instant.now();
            inicios.values().removeIf(inicio -> inicio.instante().plusSeconds(VALIDADE_SEGUNDOS).isBefore(agora));
            while (inicios.size() >= LIMITE) inicios.remove(inicios.keySet().iterator().next());
            String identificador = UUID.randomUUID().toString();
            inicios.put(identificador, new Inicio(new Contexto(fluxo, usuarioId), ContextoNavegacao.obter(sessao), agora));
            return identificador;
        }
    }

    private static LinkedHashMap<String, Inicio> inicios(HttpSession sessao) {
        if (sessao.getAttribute(INICIOS) instanceof Inicios inicios) return inicios.valores();
        var inicios = new Inicios(new LinkedHashMap<>());
        sessao.setAttribute(INICIOS, inicios);
        return inicios.valores();
    }

    public enum Fluxo { LOGIN, CADASTRO, VINCULO }
    public record Contexto(Fluxo fluxo, Long usuarioId) { }
    record Inicio(Contexto contexto, String navegacao, Instant instante) { }
    private record Inicios(LinkedHashMap<String, Inicio> valores) { }
}
