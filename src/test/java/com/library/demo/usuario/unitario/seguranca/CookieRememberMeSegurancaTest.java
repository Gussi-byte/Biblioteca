package com.library.demo.usuario.unitario.seguranca;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.time.Duration;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.web.authentication.rememberme.PersistentRememberMeToken;
import org.springframework.security.web.authentication.rememberme.PersistentTokenRepository;

import com.library.demo.configuracao.ConfiguracaoSeguranca;
import com.library.demo.configuracao.PropriedadesRememberMe;
import com.library.demo.usuario.seguranca.ManipuladorFalhaOAuthGoogle;
import com.library.demo.usuario.seguranca.ManipuladorSucessoOAuthGoogle;
import com.library.demo.usuario.seguranca.ServicoDetalhesUsuario;
import com.library.demo.usuario.seguranca.ServicoUsuarioOidcGoogle;

/** Confere a proteção e a revogação do cookie de login persistente. */
class CookieRememberMeSegurancaTest {
        @Test
        void cookiePersistenteDeveSerSeguroEmProducaoERevogadoNoLogout() {
                var tokens = mock(PersistentTokenRepository.class);
                var propriedades = new PropriedadesRememberMe();
                propriedades.setChave("chave-sintetica-apenas-para-teste-de-cookie-2026");
                propriedades.setCookieSeguro(true);
                var configuracao = new ConfiguracaoSeguranca(
                                mock(ServicoUsuarioOidcGoogle.class), mock(ManipuladorFalhaOAuthGoogle.class),
                                mock(ManipuladorSucessoOAuthGoogle.class));
                var servico = configuracao.servicoRememberMe(tokens,
                                mock(ServicoDetalhesUsuario.class), propriedades);
                var requisicao = new MockHttpServletRequest();
                requisicao.setSecure(true);
                requisicao.setParameter("remember-me", "true");
                var resposta = new MockHttpServletResponse();
                var autenticacao = new TestingAuthenticationToken("conta-sintetica", null, "ROLE_PORTAL");

                servico.loginSuccess(requisicao, resposta, autenticacao);

                var cookie = resposta.getCookie("BIBLIOTECA_LEMBRAR");
                assertNotNull(cookie);
                assertTrue(cookie.isHttpOnly());
                assertTrue(cookie.getSecure());
                assertEquals("Lax", cookie.getAttribute("SameSite"));
                assertEquals("/", cookie.getPath());
                assertNull(cookie.getDomain());
                assertEquals(Duration.ofDays(14).toSeconds(), cookie.getMaxAge());
                var token = ArgumentCaptor.forClass(PersistentRememberMeToken.class);
                verify(tokens).createNewToken(token.capture());
                assertEquals("conta-sintetica", token.getValue().getUsername());

                var respostaLogout = new MockHttpServletResponse();
                var logout = assertInstanceOf(
                                org.springframework.security.web.authentication.logout.LogoutHandler.class,
                                servico);
                logout.logout(requisicao, respostaLogout, autenticacao);

                var removido = respostaLogout.getCookie("BIBLIOTECA_LEMBRAR");
                assertNotNull(removido);
                assertEquals(0, removido.getMaxAge());
                verify(tokens).removeUserTokens("conta-sintetica");
        }
}
