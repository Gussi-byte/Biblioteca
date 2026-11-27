package com.library.demo.usuario.unitario.seguranca;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import com.library.demo.usuario.dominio.Usuario;
import com.library.demo.usuario.persistencia.UsuarioRepository;
import com.library.demo.usuario.seguranca.AcessoAdministrativoPortal;
import com.library.demo.usuario.seguranca.FachadaUsuarioAutenticado;

import jakarta.servlet.DispatcherType;
import jakarta.servlet.http.HttpServletRequestWrapper;

/**
 * Confere o reaproveitamento da identidade apenas na mesma requisição, sem
 * ocultar revogações.
 */
class IdentidadePorRequisicaoTest {
    private final UsuarioRepository usuarios = mock(UsuarioRepository.class);
    private final FachadaUsuarioAutenticado fachada = new FachadaUsuarioAutenticado(usuarios);
    private final UsernamePasswordAuthenticationToken autenticacao = UsernamePasswordAuthenticationToken
            .authenticated("conta@teste.local", null, List.of());

    @AfterEach
    void limparContexto() {
        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    void filtroEMvcReutilizamIdentidadeMesmoComWrapperSemCriarSessao() {
        var requisicao = leitura("GET", "/portal/administracao/logs/dados");
        var conta = conta(true);
        when(usuarios.findByIdentidade(autenticacao.getName())).thenReturn(Optional.of(conta));
        assertSame(conta, fachada.localizar(autenticacao, requisicao).orElseThrow());
        RequestContextHolder
                .setRequestAttributes(new ServletRequestAttributes(new HttpServletRequestWrapper(requisicao)));
        assertSame(conta, fachada.localizar(autenticacao).orElseThrow());
        assertNull(requisicao.getSession(false));
        verify(usuarios, times(1)).findByIdentidade(autenticacao.getName());
    }

    @Test
    void headAdministrativoTambemReutilizaSomenteDentroDaRequisicao() {
        var requisicao = leitura("HEAD", "/portal/administracao");
        when(usuarios.findByIdentidade(autenticacao.getName())).thenReturn(Optional.of(conta(true)));
        fachada.localizar(autenticacao, requisicao);
        fachada.localizar(autenticacao, requisicao);
        verify(usuarios, times(1)).findByIdentidade(autenticacao.getName());
    }

    @Test
    void proximaRequisicaoReconsultaBancoERevogaContaDesativada() {
        var acesso = new AcessoAdministrativoPortal(fachada, "1");
        when(usuarios.findByIdentidade(autenticacao.getName()))
                .thenReturn(Optional.of(conta(true)))
                .thenReturn(Optional.of(conta(false)));
        var primeira = leitura("GET", "/portal/administracao/logs");
        assertTrue(acesso.permitido(autenticacao, primeira));
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(primeira));
        assertDoesNotThrow(() -> acesso.exigir(autenticacao));
        var segunda = leitura("GET", "/portal/administracao/logs");
        assertFalse(acesso.permitido(autenticacao, segunda));
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(segunda));
        assertThrows(org.springframework.security.access.AccessDeniedException.class,
                () -> acesso.exigir(autenticacao));
        verify(usuarios, times(2)).findByIdentidade(autenticacao.getName());
    }

    @Test
    void trocaDeAutenticacaoMesmoComMesmoNomeReconsultaIdentidade() {
        var requisicao = leitura("GET", "/portal/administracao");
        when(usuarios.findByIdentidade(autenticacao.getName())).thenReturn(Optional.of(conta(true)));
        fachada.localizar(autenticacao, requisicao);
        var outra = UsernamePasswordAuthenticationToken.authenticated(autenticacao.getName(), null, List.of());
        fachada.localizar(outra, requisicao);
        verify(usuarios, times(2)).findByIdentidade(autenticacao.getName());
    }

    @Test
    void naoMemorizaDecisaoDePermissaoMesmoReutilizandoAEntidade() {
        var requisicao = leitura("GET", "/portal/administracao/logs");
        var conta = conta(true);
        when(usuarios.findByIdentidade(autenticacao.getName())).thenReturn(Optional.of(conta));
        var acesso = new AcessoAdministrativoPortal(fachada, "1");
        assertTrue(acesso.permitido(autenticacao, requisicao));
        conta.setAtivo(false);
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(requisicao));
        assertThrows(org.springframework.security.access.AccessDeniedException.class,
                () -> acesso.exigir(autenticacao));
        verify(usuarios, times(1)).findByIdentidade(autenticacao.getName());
    }

    @Test
    void resultadoAusenteNaoSobreviveAOutraRequisicaoNemOcultaContaCriadaDepois() {
        when(usuarios.findByIdentidade(autenticacao.getName()))
                .thenReturn(Optional.empty())
                .thenReturn(Optional.of(conta(true)));
        var primeira = leitura("GET", "/portal/administracao");
        assertTrue(fachada.localizar(autenticacao, primeira).isEmpty());
        assertTrue(fachada.localizar(autenticacao, primeira).isEmpty());
        assertTrue(fachada.localizar(autenticacao, leitura("GET", "/portal/administracao")).isPresent());
        verify(usuarios, times(2)).findByIdentidade(autenticacao.getName());
    }

    @Test
    void escritaOutrasRotasESemRequestMantemConsultaNormal() {
        when(usuarios.findByIdentidade(autenticacao.getName())).thenReturn(Optional.of(conta(true)));
        for (String metodo : List.of("POST", "PUT", "PATCH", "DELETE")) {
            var requisicao = leitura(metodo, "/portal/administracao");
            fachada.localizar(autenticacao, requisicao);
            fachada.localizar(autenticacao, requisicao);
        }
        for (String rota : List.of("/portal", "/portal/administracao-falsa")) {
            var requisicao = leitura("GET", rota);
            fachada.localizar(autenticacao, requisicao);
            fachada.localizar(autenticacao, requisicao);
        }
        fachada.localizar(autenticacao);
        fachada.localizar(autenticacao);
        verify(usuarios, times(14)).findByIdentidade(autenticacao.getName());
    }

    @Test
    void autenticacaoAusenteAnonimaOuNaoValidadaNaoReutilizaOutraConta() {
        var requisicao = leitura("GET", "/portal/administracao");
        when(usuarios.findByIdentidade(autenticacao.getName())).thenReturn(Optional.of(conta(true)));
        fachada.localizar(autenticacao, requisicao);
        assertTrue(fachada.localizar(null, requisicao).isEmpty());
        assertTrue(fachada.localizar(new AnonymousAuthenticationToken("teste", "anonimo",
                List.of(() -> "ROLE_ANONYMOUS")), requisicao).isEmpty());
        assertTrue(fachada.localizar(new UsernamePasswordAuthenticationToken("outra", null), requisicao).isEmpty());
        verify(usuarios, times(1)).findByIdentidade(autenticacao.getName());
        verifyNoMoreInteractions(usuarios);
    }

    @Test
    void redispatchEProcessamentoAssincronoNaoReutilizamResultadoAnterior() {
        when(usuarios.findByIdentidade(autenticacao.getName())).thenReturn(Optional.of(conta(true)));
        var requisicao = leitura("GET", "/portal/administracao/logs");
        fachada.localizar(autenticacao, requisicao);
        requisicao.setDispatcherType(DispatcherType.ERROR);
        fachada.localizar(autenticacao, requisicao);
        requisicao.setDispatcherType(DispatcherType.ASYNC);
        fachada.localizar(autenticacao, requisicao);
        requisicao.setDispatcherType(DispatcherType.REQUEST);
        requisicao.setAsyncStarted(true);
        fachada.localizar(autenticacao, requisicao);
        verify(usuarios, times(4)).findByIdentidade(autenticacao.getName());
    }

    private MockHttpServletRequest leitura(String metodo, String rota) {
        return new MockHttpServletRequest(metodo, rota);
    }

    private Usuario conta(boolean ativo) {
        var conta = new Usuario();
        conta.setId(1L);
        conta.setAtivo(ativo);
        return conta;
    }
}
