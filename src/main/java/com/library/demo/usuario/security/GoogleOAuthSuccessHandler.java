package com.library.demo.usuario.security;

import java.io.IOException;

import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/** Escolhe o destino final após login/cadastro ou vínculo Google bem-sucedido. */
@Component
public class GoogleOAuthSuccessHandler implements AuthenticationSuccessHandler {

    @Override
    public void onAuthenticationSuccess(
            HttpServletRequest request,
            HttpServletResponse response,
            Authentication authentication)
            throws IOException, ServletException {
        GoogleOAuthSession.Contexto contexto = GoogleOAuthSession.consumir();
        String destino = contexto.fluxo() == GoogleOAuthSession.Fluxo.VINCULO
                ? "/perfil?googleVinculado=true#dados-pessoais"
                : "/";

        response.sendRedirect(request.getContextPath() + destino);
    }
}
