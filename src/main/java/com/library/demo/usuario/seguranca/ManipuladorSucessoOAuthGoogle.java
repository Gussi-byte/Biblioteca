package com.library.demo.usuario.seguranca;

import java.io.IOException;

import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/** Escolhe o destino final após login/cadastro ou vínculo Google bem-sucedido. */
@Component
public class ManipuladorSucessoOAuthGoogle implements AuthenticationSuccessHandler {

    @Override
    public void onAuthenticationSuccess(
            HttpServletRequest requisicao,
            HttpServletResponse resposta,
            Authentication autenticacao)
            throws IOException, ServletException {
        SessaoOAuthGoogle.Contexto contexto = SessaoOAuthGoogle.consumir();
        ContextoNavegacao.renovar(requisicao.getSession());
        String destino = contexto.fluxo() == SessaoOAuthGoogle.Fluxo.VINCULO
                ? "/perfil?googleVinculado=true#dados-pessoais"
                : "/portal";

        resposta.sendRedirect(requisicao.getContextPath() + destino);
    }
}
