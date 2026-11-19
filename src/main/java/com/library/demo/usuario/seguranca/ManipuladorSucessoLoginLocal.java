package com.library.demo.usuario.seguranca;

import java.io.IOException;

import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/** Limpa falhas da conta/origem e registra o login local bem-sucedido. */
@Component
public class ManipuladorSucessoLoginLocal implements AuthenticationSuccessHandler {

    private final ProtecaoTentativasLogin protecao;
    private final RegistroEventosSeguranca auditoria;

    public ManipuladorSucessoLoginLocal(
            ProtecaoTentativasLogin protecao,
            RegistroEventosSeguranca auditoria) {
        this.protecao = protecao;
        this.auditoria = auditoria;
    }

    @Override
    public void onAuthenticationSuccess(
            HttpServletRequest requisicao,
            HttpServletResponse resposta,
            Authentication autenticacao)
            throws IOException, ServletException {
        String conta = autenticacao.getName();
        protecao.registrarSucesso(
                conta,
                IdentificadorSeguranca.origem(requisicao));
        auditoria.loginConcluido(requisicao, conta);
        ContextoNavegacao.renovar(requisicao.getSession());
        resposta.sendRedirect(requisicao.getContextPath() + "/portal");
    }
}
