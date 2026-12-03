package com.library.demo.engajamento;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import java.time.*;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import com.library.demo.engajamento.aplicacao.ColetaEngajamentoService;
import com.library.demo.engajamento.aplicacao.EstadoColetaEngajamento;
import com.library.demo.engajamento.dominio.PaginaEngajamento;
import com.library.demo.engajamento.web.RegistroNavegacaoEngajamento;
import com.library.demo.usuario.dominio.Usuario;
import com.library.demo.usuario.seguranca.FachadaUsuarioAutenticado;
import jakarta.servlet.http.HttpServletRequest;

/** Confere isolamento da conta, sinais entre abas e logout durante uma requisição. */
class RegistroNavegacaoEngajamentoTest {
    private final ColetaEngajamentoService coleta = mock(ColetaEngajamentoService.class);
    private final FachadaUsuarioAutenticado identidade = mock(FachadaUsuarioAutenticado.class);
    private final Instant agora = Instant.parse("2026-12-03T15:00:00Z");
    private final Clock relogio = mock(Clock.class);
    private final RegistroNavegacaoEngajamento registro = new RegistroNavegacaoEngajamento(coleta,
            identidade, mock(EstadoColetaEngajamento.class), relogio);

    @BeforeEach void preparar() {
        when(relogio.instant()).thenReturn(agora);
        when(coleta.disponivel()).thenReturn(true);
        when(coleta.habilitada()).thenReturn(true);
    }
    @AfterEach void limparContexto() { SecurityContextHolder.clearContext(); }

    private MockHttpServletRequest pagina(String contaDaRequisicao, String contaAtual) {
        var contexto = SecurityContextHolder.createEmptyContext();
        contexto.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(contaDaRequisicao, null, List.of()));
        SecurityContextHolder.setContext(contexto);
        var contextoSessao = SecurityContextHolder.createEmptyContext();
        contextoSessao.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(contaAtual, null, List.of()));
        var sessao = new MockHttpSession();
        sessao.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, contextoSessao);
        var pedido = new MockHttpServletRequest(); pedido.setSession(sessao); return pedido;
    }
    private void contaValida(HttpServletRequest pedido) {
        var usuario = new Usuario(); usuario.setId(11L); usuario.setAtivo(true);
        when(identidade.localizar(any(), same(pedido))).thenReturn(Optional.of(usuario));
    }
    private void prepararVisita(HttpServletRequest pedido) {
        when(coleta.paginaAutenticada(any(), eq(11L), anyString())).thenReturn(Optional.of("visita-servidor"));
        registro.pagina(pedido, PaginaEngajamento.PORTAL_INICIO, 11L);
        contaValida(pedido);
        when(coleta.atividade(11L, "visita-servidor")).thenReturn(Optional.of("visita-servidor"));
    }

    @Test void trocaDeContaDuranteGetSoPreservaContagemAnonimaDaPagina() {
        var pedido = pagina("conta-anterior", "conta-atual");
        registro.pagina(pedido, PaginaEngajamento.PORTAL_INICIO, 11L);
        verify(coleta).paginaPublica(PaginaEngajamento.PORTAL_INICIO);
        verify(coleta, never()).paginaAutenticada(any(), anyLong(), anyString());
    }
    @Test void abasDaMesmaContaReutilizamIdentificadorServidor() {
        var pedido = pagina("conta-atual", "conta-atual");
        prepararVisita(pedido);
        registro.pagina(pedido, PaginaEngajamento.PORTAL_GALERIA, 11L);
        verify(coleta).paginaAutenticada(PaginaEngajamento.PORTAL_INICIO, 11L, "");
        verify(coleta).paginaAutenticada(PaginaEngajamento.PORTAL_GALERIA, 11L, "visita-servidor");
    }
    @Test void sinaisDuplicadosNaoConsultamPersistenciaECarregarPaginaConservaEsseLimite() {
        var pedido = pagina("conta-atual", "conta-atual");
        prepararVisita(pedido);
        when(relogio.instant()).thenReturn(agora.plusSeconds(30));
        assertTrue(registro.atividade(pedido, 11));
        assertTrue(registro.atividade(pedido, 11));
        registro.pagina(pedido, PaginaEngajamento.PORTAL_GALERIA, 11L);
        assertTrue(registro.atividade(pedido, 11));
        verify(coleta, times(1)).atividade(11L, "visita-servidor");
        when(relogio.instant()).thenReturn(agora.plusSeconds(55));
        assertTrue(registro.atividade(pedido, 11));
        verify(coleta, times(2)).atividade(11L, "visita-servidor");
    }
    @Test void logoutEnquantoAbaEstaAbertaNaoViraErroDeServidor() {
        var aberto = pagina("conta-atual", "conta-atual");
        var sessao = (MockHttpSession) aberto.getSession(false);
        var pedido = mock(HttpServletRequest.class);
        when(pedido.getSession(false)).thenReturn(sessao);
        prepararVisita(pedido);
        sessao.invalidate(); // Simula invalidar depois de obter a referência usada pela requisição.
        assertFalse(registro.atividade(pedido, 11));
        assertDoesNotThrow(() -> registro.reserva(pedido));
        assertDoesNotThrow(() -> registro.pagina(pedido, PaginaEngajamento.PORTAL_INICIO, 11L));
        verify(coleta, never()).atividade(anyLong(), anyString());
        verify(coleta, never()).reserva(anyLong(), anyString());
    }
    @Test void contaEsperadaEInterruptorContinuamValendoMesmoParaUmSinalDuplicado() {
        var pedido = pagina("conta-atual", "conta-atual"); prepararVisita(pedido);
        assertFalse(registro.atividade(pedido, 12));
        when(coleta.habilitada()).thenReturn(false);
        assertFalse(registro.atividade(pedido, 11));
        verify(coleta, never()).atividade(anyLong(), anyString());
    }
}
