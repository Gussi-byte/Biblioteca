package com.library.demo.usuario;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import com.library.demo.usuario.security.GoogleOAuthFailureHandler;
import com.library.demo.usuario.security.GoogleOAuthSession;
import com.library.demo.usuario.security.GoogleOAuthSuccessHandler;

class GoogleOAuthHandlersTest {

    @Test
    void contextoDevePermanecerAteConclusaoDoVinculo() throws Exception {
        MockHttpServletRequest request = prepararRequisicao();
        MockHttpServletResponse response = new MockHttpServletResponse();

        try {
            GoogleOAuthSession.iniciarVinculo(request.getSession(), 15L);

            assertEquals(GoogleOAuthSession.Fluxo.VINCULO,
                    GoogleOAuthSession.consultar().fluxo());
            assertEquals(15L, GoogleOAuthSession.consultar().usuarioId());

            new GoogleOAuthSuccessHandler().onAuthenticationSuccess(
                    request, response, null);

            assertEquals(
                    "/perfil?googleVinculado=true#dados-pessoais",
                    response.getRedirectedUrl());
            assertEquals(GoogleOAuthSession.Fluxo.LOGIN,
                    GoogleOAuthSession.consultar().fluxo());
        } finally {
            RequestContextHolder.resetRequestAttributes();
        }
    }

    @Test
    void falhaDeVinculoDeveRetornarAoPerfil() throws Exception {
        MockHttpServletRequest request = prepararRequisicao();
        MockHttpServletResponse response = new MockHttpServletResponse();

        try {
            GoogleOAuthSession.iniciarVinculo(request.getSession(), 15L);

            new GoogleOAuthFailureHandler().onAuthenticationFailure(
                    request,
                    response,
                    falha("google_email_diferente"));

            assertEquals(
                    "/perfil?oauth2Erro=vinculo#dados-pessoais",
                    response.getRedirectedUrl());
        } finally {
            RequestContextHolder.resetRequestAttributes();
        }
    }

    @Test
    void emailExistenteNoCadastroDeveRetornarAoCadastro() throws Exception {
        MockHttpServletRequest request = prepararRequisicao();
        MockHttpServletResponse response = new MockHttpServletResponse();

        try {
            GoogleOAuthSession.iniciarCadastro(request.getSession());

            new GoogleOAuthFailureHandler().onAuthenticationFailure(
                    request,
                    response,
                    falha("google_email_ja_cadastrado"));

            assertEquals(
                    "/cadastro?oauth2Erro=emailExistente",
                    response.getRedirectedUrl());
        } finally {
            RequestContextHolder.resetRequestAttributes();
        }
    }

    private MockHttpServletRequest prepararRequisicao() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        RequestContextHolder.setRequestAttributes(
                new ServletRequestAttributes(request));
        return request;
    }

    private OAuth2AuthenticationException falha(String codigo) {
        return new OAuth2AuthenticationException(new OAuth2Error(codigo));
    }
}
