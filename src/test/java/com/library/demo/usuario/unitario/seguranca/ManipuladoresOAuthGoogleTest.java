package com.library.demo.usuario.unitario.seguranca;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import com.library.demo.usuario.seguranca.ManipuladorFalhaOAuthGoogle;
import com.library.demo.usuario.seguranca.ManipuladorSucessoOAuthGoogle;
import com.library.demo.usuario.seguranca.SessaoOAuthGoogle;
import com.library.demo.usuario.seguranca.RepositorioAutorizacaoGoogle;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationRequest;

/** Confere redirecionamentos e contexto de login, cadastro e vínculo Google. */
class ManipuladoresOAuthGoogleTest {

    @Test
    void loginECadastroGoogleDevemRetornarAoPortal() throws Exception {
        MockHttpServletRequest requisicao = prepararRequisicao();
        try {
            var login = new MockHttpServletResponse();
            new ManipuladorSucessoOAuthGoogle().onAuthenticationSuccess(requisicao, login, null);
            assertEquals("/portal", login.getRedirectedUrl());
            prepararContexto(requisicao, SessaoOAuthGoogle.iniciarCadastro(requisicao.getSession()));
            var cadastro = new MockHttpServletResponse();
            new ManipuladorSucessoOAuthGoogle().onAuthenticationSuccess(requisicao, cadastro, null);
            assertEquals("/portal", cadastro.getRedirectedUrl());
        } finally {
            RequestContextHolder.resetRequestAttributes();
        }
    }

    @Test
    void contextoDevePermanecerAteConclusaoDoVinculo() throws Exception {
        MockHttpServletRequest requisicao = prepararRequisicao();
        MockHttpServletResponse resposta = new MockHttpServletResponse();

        try {
            prepararContexto(requisicao, SessaoOAuthGoogle.iniciarVinculo(requisicao.getSession(), 15L));

            assertEquals(SessaoOAuthGoogle.Fluxo.VINCULO,
                    SessaoOAuthGoogle.consultar().fluxo());
            assertEquals(15L, SessaoOAuthGoogle.consultar().usuarioId());

            new ManipuladorSucessoOAuthGoogle().onAuthenticationSuccess(
                    requisicao, resposta, null);

            assertEquals(
                    "/perfil?googleVinculado=true#dados-pessoais",
                    resposta.getRedirectedUrl());
            assertEquals(SessaoOAuthGoogle.Fluxo.LOGIN,
                    SessaoOAuthGoogle.consultar().fluxo());
        } finally {
            RequestContextHolder.resetRequestAttributes();
        }
    }

    @Test
    void falhaDeVinculoDeveRetornarAoPerfil() throws Exception {
        MockHttpServletRequest requisicao = prepararRequisicao();
        MockHttpServletResponse resposta = new MockHttpServletResponse();

        try {
            prepararContexto(requisicao, SessaoOAuthGoogle.iniciarVinculo(requisicao.getSession(), 15L));

            new ManipuladorFalhaOAuthGoogle().onAuthenticationFailure(
                    requisicao,
                    resposta,
                    falha("google_email_diferente"));

            assertEquals(
                    "/perfil?oauth2Erro=vinculo#dados-pessoais",
                    resposta.getRedirectedUrl());
        } finally {
            RequestContextHolder.resetRequestAttributes();
        }
    }

    @Test
    void emailExistenteNoCadastroDeveRetornarAoCadastro() throws Exception {
        MockHttpServletRequest requisicao = prepararRequisicao();
        MockHttpServletResponse resposta = new MockHttpServletResponse();

        try {
            prepararContexto(requisicao, SessaoOAuthGoogle.iniciarCadastro(requisicao.getSession()));

            new ManipuladorFalhaOAuthGoogle().onAuthenticationFailure(
                    requisicao,
                    resposta,
                    falha("google_email_ja_cadastrado"));

            assertEquals(
                    "/cadastro?oauth2Erro=emailExistente",
                    resposta.getRedirectedUrl());
        } finally {
            RequestContextHolder.resetRequestAttributes();
        }
    }

    private void prepararContexto(MockHttpServletRequest requisicao, String inicio) {
        var repositorio = new RepositorioAutorizacaoGoogle();
        requisicao.setParameter("fluxo", inicio);
        var autorizacao = OAuth2AuthorizationRequest.authorizationCode()
                .authorizationUri("https://accounts.google.com/auth")
                .clientId("teste").redirectUri("http://localhost/login/oauth2/code/google").state("state-teste")
                .build();
        repositorio.saveAuthorizationRequest(autorizacao, requisicao, new MockHttpServletResponse());
        requisicao.setParameter("state", "state-teste");
        repositorio.removeAuthorizationRequest(requisicao, new MockHttpServletResponse());
    }

    private MockHttpServletRequest prepararRequisicao() {
        MockHttpServletRequest requisicao = new MockHttpServletRequest();
        RequestContextHolder.setRequestAttributes(
                new ServletRequestAttributes(requisicao));
        return requisicao;
    }

    private OAuth2AuthenticationException falha(String codigo) {
        return new OAuth2AuthenticationException(new OAuth2Error(codigo));
    }
}
