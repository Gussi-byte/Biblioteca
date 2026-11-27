package com.library.demo.biblioteca.unitario;

import static org.junit.jupiter.api.Assertions.*;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import com.library.demo.biblioteca.web.sessao.ContextoBibliotecaSessao;
import com.library.demo.usuario.seguranca.SessaoOAuthGoogle;
import com.library.demo.usuario.seguranca.ContextoNavegacao;

/** Snapshot por requisição; dispositivos mantêm seleções independentes. */
class ContextosNavegacaoSessaoTest {
    @AfterEach
    void limpar() {
        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    void dispositivosComSessoesDiferentesMantemBibliotecasIndependentes() {
        var contexto = new ContextoBibliotecaSessao();
        var computador = new MockHttpSession();
        var celular = new MockHttpSession();
        contexto.selecionar(computador, "biblioteca-a");
        contexto.selecionar(celular, "biblioteca-b");
        usar(computador);
        assertEquals(Optional.of("biblioteca-a"), contexto.slugSelecionado());
        usar(celular);
        assertEquals(Optional.of("biblioteca-b"), contexto.slugSelecionado());
    }

    @Test
    void requisicaoEmAndamentoNaoTrocaDeBibliotecaNoMeioDaOperacao() {
        var contexto = new ContextoBibliotecaSessao();
        var sessao = new MockHttpSession();
        usar(sessao);
        contexto.selecionar(sessao, "biblioteca-a");
        assertEquals(Optional.of("biblioteca-a"), contexto.slugSelecionado());
        var primeiraAba = RequestContextHolder.getRequestAttributes();
        usar(sessao);
        contexto.selecionar(sessao, "biblioteca-b");
        RequestContextHolder.setRequestAttributes(primeiraAba);
        assertEquals(Optional.of("biblioteca-a"), contexto.slugSelecionado());
    }

    @Test
    void iniciarOutroOAuthNaoAlteraUmContextoDeCallbackSemStateCorrespondente() {
        var sessao = new MockHttpSession();
        SessaoOAuthGoogle.iniciarCadastro(sessao);
        SessaoOAuthGoogle.iniciarVinculo(sessao, 1L);
        usar(sessao);
        assertEquals(SessaoOAuthGoogle.Fluxo.LOGIN, SessaoOAuthGoogle.consultar().fluxo());
    }

    @Test
    void marcadorDoHtmlNaoMudaSeOutraAbaTrocarBibliotecaDuranteARenderizacao() {
        var contexto = new ContextoBibliotecaSessao();
        var sessao = new MockHttpSession();
        usar(sessao);
        contexto.selecionar(sessao, "biblioteca-a");
        var primeira = ((ServletRequestAttributes) RequestContextHolder.currentRequestAttributes()).getRequest();
        ContextoNavegacao.prepararRequisicao(primeira);
        String marcador = ContextoNavegacao.daRequisicao(primeira);
        usar(sessao);
        contexto.selecionar(sessao, "biblioteca-b");
        assertNotEquals(marcador, ContextoNavegacao.obter(sessao));
        assertEquals(marcador, ContextoNavegacao.daRequisicao(primeira));
    }

    private void usar(MockHttpSession sessao) {
        var requisicao = new MockHttpServletRequest();
        requisicao.setSession(sessao);
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(requisicao));
    }
}
