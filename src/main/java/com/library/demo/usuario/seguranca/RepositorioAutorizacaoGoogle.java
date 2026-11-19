package com.library.demo.usuario.seguranca;

import java.time.Clock;
import java.time.Instant;
import java.util.LinkedHashMap;

import org.springframework.security.oauth2.client.web.AuthorizationRequestRepository;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationRequest;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

/** Estados OAuth independentes, de uso único e com volume/validade limitados por sessão. */
public class RepositorioAutorizacaoGoogle implements AuthorizationRequestRepository<OAuth2AuthorizationRequest> {
    private static final String ESTADOS = RepositorioAutorizacaoGoogle.class.getName();
    private final Clock relogio;

    public RepositorioAutorizacaoGoogle() { this(Clock.systemUTC()); }
    public RepositorioAutorizacaoGoogle(Clock relogio) { this.relogio = relogio; }

    @Override
    public OAuth2AuthorizationRequest loadAuthorizationRequest(HttpServletRequest requisicao) {
        return localizar(requisicao, false);
    }

    @Override
    public OAuth2AuthorizationRequest removeAuthorizationRequest(HttpServletRequest requisicao,
            HttpServletResponse resposta) {
        return localizar(requisicao, true);
    }

    @Override
    public void saveAuthorizationRequest(OAuth2AuthorizationRequest autorizacao,
            HttpServletRequest requisicao, HttpServletResponse resposta) {
        if (autorizacao == null) {
            removeAuthorizationRequest(requisicao, resposta);
            return;
        }
        if (autorizacao.getState() == null || autorizacao.getState().isBlank()) {
            throw new IllegalArgumentException("A autorização OAuth exige state.");
        }
        HttpSession sessao = requisicao.getSession();
        synchronized (sessao) {
            var estados = estados(sessao);
            limpar(estados);
            var inicio = SessaoOAuthGoogle.retirarInicio(requisicao);
            while (estados.size() >= SessaoOAuthGoogle.LIMITE) estados.remove(estados.keySet().iterator().next());
            estados.put(autorizacao.getState(), new Registro(autorizacao, inicio.contexto(),
                    inicio.navegacao(), relogio.instant()));
        }
    }

    private OAuth2AuthorizationRequest localizar(HttpServletRequest requisicao, boolean remover) {
        HttpSession sessao = requisicao.getSession(false);
        String state = requisicao.getParameter("state");
        if (sessao == null || state == null) return null;
        synchronized (sessao) {
            var estados = estados(sessao);
            limpar(estados);
            Registro registro = remover ? estados.remove(state) : estados.get(state);
            if (registro == null || !registro.navegacao().equals(ContextoNavegacao.obter(sessao))) return null;
            if (remover) SessaoOAuthGoogle.prepararCallback(requisicao, registro.contexto());
            return registro.autorizacao();
        }
    }

    private void limpar(LinkedHashMap<String, Registro> estados) {
        Instant agora = relogio.instant();
        estados.values().removeIf(registro -> registro.instante()
                .plusSeconds(SessaoOAuthGoogle.VALIDADE_SEGUNDOS).isBefore(agora));
    }

    private LinkedHashMap<String, Registro> estados(HttpSession sessao) {
        if (sessao.getAttribute(ESTADOS) instanceof Estados estados) return estados.valores();
        var estados = new Estados(new LinkedHashMap<>());
        sessao.setAttribute(ESTADOS, estados);
        return estados.valores();
    }

    private record Registro(OAuth2AuthorizationRequest autorizacao, SessaoOAuthGoogle.Contexto contexto,
                            String navegacao, Instant instante) { }
    private record Estados(LinkedHashMap<String, Registro> valores) { }
}
