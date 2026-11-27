package com.library.demo.usuario.unitario.seguranca;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Clock;
import java.time.Duration;
import java.util.ArrayList;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import com.library.demo.usuario.seguranca.ContextoNavegacao;
import com.library.demo.usuario.seguranca.RepositorioAutorizacaoGoogle;
import com.library.demo.usuario.seguranca.SessaoOAuthGoogle;

/**
 * Confere estados OAuth isolados por aba, expiração e rejeição de callbacks
 * inválidos.
 */
class RepositorioAutorizacaoGoogleTest {
    @AfterEach
    void limpar() {
        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    void duasAbasMantemIntencoesIndependentesMesmoComRetornosInvertidos() {
        var sessao = new MockHttpSession();
        var repo = new RepositorioAutorizacaoGoogle();
        String cadastro = SessaoOAuthGoogle.iniciarCadastro(sessao);
        String vinculo = SessaoOAuthGoogle.iniciarVinculo(sessao, 7L);
        salvar(repo, sessao, vinculo, "state-vinculo");
        salvar(repo, sessao, cadastro, "state-cadastro");
        var voltaCadastro = requisicao(sessao, "state", "state-cadastro");
        assertNotNull(repo.removeAuthorizationRequest(voltaCadastro, new MockHttpServletResponse()));
        usar(voltaCadastro);
        assertEquals(SessaoOAuthGoogle.Fluxo.CADASTRO, SessaoOAuthGoogle.consumir().fluxo());
        var voltaVinculo = requisicao(sessao, "state", "state-vinculo");
        assertNotNull(repo.removeAuthorizationRequest(voltaVinculo, new MockHttpServletResponse()));
        usar(voltaVinculo);
        assertEquals(7L, SessaoOAuthGoogle.consultar().usuarioId());
        assertEquals(SessaoOAuthGoogle.Fluxo.VINCULO, SessaoOAuthGoogle.consumir().fluxo());
        assertNull(repo.removeAuthorizationRequest(voltaVinculo, new MockHttpServletResponse()));
    }

    @Test
    void outroDispositivoStateInventadoEInicioReutilizadoNaoRecuperamVinculo() {
        var sessao = new MockHttpSession();
        var repo = new RepositorioAutorizacaoGoogle();
        String vinculo = SessaoOAuthGoogle.iniciarVinculo(sessao, 7L);
        salvar(repo, sessao, vinculo, "state-a");
        assertThrows(OAuth2AuthenticationException.class, () -> salvar(repo, sessao, vinculo, "state-b"));
        assertNull(repo.loadAuthorizationRequest(requisicao(new MockHttpSession(), "state", "state-a")));
        assertNull(repo.loadAuthorizationRequest(requisicao(sessao, "state", "inventado")));
        assertNotNull(repo.loadAuthorizationRequest(requisicao(sessao, "state", "state-a")));
    }

    @Test
    void trocaDeContaOuBibliotecaInvalidaOCallbackAnterior() {
        var sessao = new MockHttpSession();
        var repo = new RepositorioAutorizacaoGoogle();
        salvar(repo, sessao, SessaoOAuthGoogle.iniciarVinculo(sessao, 7L), "state-a");
        ContextoNavegacao.renovar(sessao);
        assertNull(
                repo.removeAuthorizationRequest(requisicao(sessao, "state", "state-a"), new MockHttpServletResponse()));
        assertEquals(SessaoOAuthGoogle.Fluxo.LOGIN, SessaoOAuthGoogle.consultar().fluxo());
    }

    @Test
    void limiteDeCincoEstadosEExpiracaoDeDezMinutosImpedemAcumulo() {
        var sessao = new MockHttpSession();
        var repo = new RepositorioAutorizacaoGoogle();
        for (int i = 0; i < 6; i++)
            salvar(repo, sessao, SessaoOAuthGoogle.iniciarLogin(sessao), "state-" + i);
        assertNull(repo.loadAuthorizationRequest(requisicao(sessao, "state", "state-0")));
        assertNotNull(repo.loadAuthorizationRequest(requisicao(sessao, "state", "state-5")));
        var futuro = new RepositorioAutorizacaoGoogle(Clock.offset(Clock.systemUTC(), Duration.ofMinutes(11)));
        assertNull(futuro.loadAuthorizationRequest(requisicao(sessao, "state", "state-5")));
        var inicios = new ArrayList<String>();
        for (int i = 0; i < 6; i++)
            inicios.add(SessaoOAuthGoogle.iniciarLogin(sessao));
        assertThrows(OAuth2AuthenticationException.class, () -> salvar(repo, sessao, inicios.getFirst(), "vencido"));
    }

    private void salvar(RepositorioAutorizacaoGoogle repo, MockHttpSession sessao, String inicio, String state) {
        var autorizacao = OAuth2AuthorizationRequest.authorizationCode()
                .authorizationUri("https://accounts.google.com/auth")
                .clientId("teste").redirectUri("http://localhost/login/oauth2/code/google").state(state).build();
        repo.saveAuthorizationRequest(autorizacao, requisicao(sessao, "fluxo", inicio), new MockHttpServletResponse());
    }

    private MockHttpServletRequest requisicao(MockHttpSession sessao, String parametro, String valor) {
        var requisicao = new MockHttpServletRequest();
        requisicao.setSession(sessao);
        requisicao.setParameter(parametro, valor);
        return requisicao;
    }

    private void usar(MockHttpServletRequest requisicao) {
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(requisicao));
    }
}
