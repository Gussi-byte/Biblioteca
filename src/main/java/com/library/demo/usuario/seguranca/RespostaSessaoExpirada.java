package com.library.demo.usuario.seguranca;

import java.io.IOException;

import org.springframework.security.web.authentication.logout.CookieClearingLogoutHandler;
import org.springframework.security.web.session.SessionInformationExpiredEvent;
import org.springframework.security.web.session.SessionInformationExpiredStrategy;
import org.springframework.stereotype.Component;

import com.library.demo.compartilhado.web.ContextoErroHttp;

/** Evita que fetch receba HTML de login e impede reentrada automática no navegador. */
@Component
public class RespostaSessaoExpirada implements SessionInformationExpiredStrategy {
    @Override
    public void onExpiredSessionDetected(SessionInformationExpiredEvent evento) throws IOException {
        var requisicao = evento.getRequest();
        var resposta = evento.getResponse();
        new CookieClearingLogoutHandler("JSESSIONID", "BIBLIOTECA_LEMBRAR")
                .logout(requisicao, resposta, null);
        resposta.setHeader("Cache-Control", "no-store");
        ContextoErroHttp.classificar(requisicao, "AUTH_SESSION_LIMIT", null);
        String rota = requisicao.getRequestURI().substring(requisicao.getContextPath().length());
        if (rota.startsWith("/api/") || requisicao.getHeader("Accept") != null
                && requisicao.getHeader("Accept").contains("application/json")) {
            resposta.setStatus(401);
            resposta.setContentType("application/json;charset=UTF-8");
            resposta.getWriter().write("{\"codigo\":\"AUTH_SESSION_LIMIT\",\"mensagem\":"
                    + "\"Esta sessão foi encerrada após outro acesso à conta. Entre novamente.\"}");
        } else {
            resposta.sendRedirect(requisicao.getContextPath() + "/login?sessao=limite");
        }
    }
}
