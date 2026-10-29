package com.library.demo.usuario.seguranca;

import java.io.IOException;

import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.stereotype.Component;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/** Registra falhas locais e preserva uma resposta que não enumera contas. */
@Component
public class ManipuladorFalhaLoginLocal implements AuthenticationFailureHandler {

    private final ProtecaoTentativasLogin protecao;
    private final RegistroEventosSeguranca auditoria;

    public ManipuladorFalhaLoginLocal(
            ProtecaoTentativasLogin protecao,
            RegistroEventosSeguranca auditoria) {
        this.protecao = protecao;
        this.auditoria = auditoria;
    }

    @Override
    public void onAuthenticationFailure(
            HttpServletRequest requisicao,
            HttpServletResponse resposta,
            AuthenticationException excecao)
            throws IOException, ServletException {
        String conta = requisicao.getParameter("username");
        String origem = IdentificadorSeguranca.origem(requisicao);
        ProtecaoTentativasLogin.RegistroFalha registro =
                protecao.registrarFalha(conta, origem);

        auditoria.loginFalhou(requisicao, conta);
        if (registro.bloqueioIniciado()) {
            auditoria.loginBloqueado(
                    requisicao,
                    conta,
                    registro.segundosRestantes());
        }
        resposta.sendRedirect(
                requisicao.getContextPath() + "/login?erro=true");
    }
}
