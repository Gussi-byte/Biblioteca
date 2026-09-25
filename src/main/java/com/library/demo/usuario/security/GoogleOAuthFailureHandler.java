package com.library.demo.usuario.security;

import java.io.IOException;

import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.stereotype.Component;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Traduz falhas internas do OAuth em parâmetros de tela adequados ao contexto
 * que iniciou a autenticação.
 */
@Component
public class GoogleOAuthFailureHandler implements AuthenticationFailureHandler {

    @Override
    public void onAuthenticationFailure(
            HttpServletRequest request,
            HttpServletResponse response,
            AuthenticationException exception)
            throws IOException, ServletException {

        String codigo = exception instanceof OAuth2AuthenticationException erro
                ? erro.getError().getErrorCode()
                : "oauth2_desconhecido";
        GoogleOAuthSession.Contexto contexto = GoogleOAuthSession.consumir();

        String destino;
        if (contexto.fluxo() == GoogleOAuthSession.Fluxo.CADASTRO
                && codigo.equals("google_email_ja_cadastrado")) {
            destino = "/cadastro?oauth2Erro=emailExistente";
        } else if (contexto.fluxo() == GoogleOAuthSession.Fluxo.CADASTRO
                && codigo.equals("google_email_nao_verificado")) {
            destino = "/cadastro?oauth2Erro=emailNaoVerificado";
        } else if (codigo.equals("google_cadastro_necessario")) {
            destino = "/login?oauth2Erro=cadastroNecessario";
        } else {
            destino = switch (contexto.fluxo()) {
                case CADASTRO -> "/cadastro?oauth2Erro=true";
                case VINCULO ->
                        "/perfil?oauth2Erro=vinculo#dados-pessoais";
                case LOGIN -> "/login?oauth2Erro=true";
            };
        }

        response.sendRedirect(request.getContextPath() + destino);
    }
}
