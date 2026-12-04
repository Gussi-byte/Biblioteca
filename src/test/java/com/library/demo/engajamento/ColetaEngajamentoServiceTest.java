package com.library.demo.engajamento;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import java.time.Clock;
import java.time.Instant;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessResourceFailureException;
import com.library.demo.engajamento.aplicacao.ColetaEngajamentoService;
import com.library.demo.engajamento.aplicacao.EstadoColetaEngajamento;
import com.library.demo.engajamento.configuracao.PropriedadesEngajamento;
import com.library.demo.engajamento.dominio.PaginaEngajamento;
import com.library.demo.engajamento.persistencia.ColetaEngajamentoRepository;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;

/** Exercita a pausa de coleta sem dormir, sem rede e sem abrir o banco. */
class ColetaEngajamentoServiceTest {
    private final Instant agora = Instant.parse("2026-12-03T15:00:00Z");
    private final Clock relogio = mock(Clock.class);
    private final ColetaEngajamentoRepository repositorio = mock(ColetaEngajamentoRepository.class);
    private final PropriedadesEngajamento propriedades = new PropriedadesEngajamento();
    private final SimpleMeterRegistry metricas = new SimpleMeterRegistry();
    private final EstadoColetaEngajamento estado = new EstadoColetaEngajamento(metricas);
    private final ColetaEngajamentoService servico = new ColetaEngajamentoService(repositorio, propriedades, estado, relogio);
    ColetaEngajamentoServiceTest() { when(relogio.instant()).thenReturn(agora); }
    @AfterEach void fecharMetricas() { metricas.close(); }

    @Test void indisponibilidadePausaNovasGravacoesERetomaAposTrintaSegundos() {
        doThrow(new DataAccessResourceFailureException("falha sintética")).when(repositorio).paginaPublica(any(), any());
        assertDoesNotThrow(() -> servico.paginaPublica(PaginaEngajamento.PORTAL_INICIO));
        for (int i = 0; i < 5; i++) servico.paginaPublica(PaginaEngajamento.PORTAL_INICIO);
        assertTrue(servico.paginaAutenticada(PaginaEngajamento.PORTAL_INICIO, 11, "").isEmpty());
        servico.reserva(11, "visita");
        verify(repositorio, times(1)).paginaPublica(any(), any());
        verify(repositorio, never()).paginaAutenticada(any(), anyLong(), anyString(), any());
        verify(repositorio, never()).reserva(anyLong(), anyString(), any());
        assertEquals(1, estado.falhas());
        assertEquals(1, metricas.get("biblioteca.engajamento.falhas").counter().count());
        when(relogio.instant()).thenReturn(agora.plusSeconds(29)); assertFalse(servico.disponivel());
        when(relogio.instant()).thenReturn(agora.plusSeconds(30)); assertTrue(servico.disponivel());
        doNothing().when(repositorio).paginaPublica(any(), any());
        servico.paginaPublica(PaginaEngajamento.PORTAL_INICIO);
        verify(repositorio, times(2)).paginaPublica(any(), any());
    }
    @Test void erroAoAbrirTransacaoTambemPausaSemInterromperPagina() {
        doThrow(new org.springframework.transaction.CannotCreateTransactionException("conexão sintética"))
                .when(repositorio).paginaPublica(any(), any());
        assertDoesNotThrow(() -> servico.paginaPublica(PaginaEngajamento.PORTAL_INICIO));
        assertEquals(1, estado.falhas()); assertFalse(servico.disponivel());
    }
    @Test void sinalDurantePausaContinuaRecuperavelENaoAbreNovaTransacao() {
        estado.falha(agora);
        assertThrows(DataAccessResourceFailureException.class, () -> servico.atividade(11, "visita"));
        verifyNoInteractions(repositorio);
        assertEquals(1, estado.falhas(), "Tentativa evitada não vira uma nova falha de gravação");
        when(relogio.instant()).thenReturn(agora.plusSeconds(30));
        when(repositorio.atividade(11, "visita", agora.plusSeconds(30))).thenReturn("visita");
        assertEquals("visita", servico.atividade(11, "visita").orElseThrow());
    }
    @Test void falhaDoSinalEContadaUmaVezESegueParaTratamentoHttpPadronizado() {
        when(repositorio.atividade(anyLong(), anyString(), any())).thenThrow(new DataAccessResourceFailureException("falha sintética"));
        assertThrows(DataAccessResourceFailureException.class, () -> servico.atividade(11, "visita"));
        assertEquals(1, estado.falhas()); assertFalse(servico.disponivel());
    }
    @Test void interruptorImpedeTodasAsGravacoesSemBloquearAsRotinasIndependentes() {
        propriedades.setHabilitado(false);
        servico.paginaPublica(PaginaEngajamento.PORTAL_INICIO);
        assertTrue(servico.paginaAutenticada(PaginaEngajamento.PORTAL_INICIO, 11, "").isEmpty());
        servico.reserva(11, "visita"); assertTrue(servico.atividade(11, "visita").isEmpty());
        assertFalse(servico.disponivel()); verifyNoInteractions(repositorio); assertEquals(0, estado.falhas());
    }
    @Test void reservaNaoEDesfeitaPorFalhaNaTelemetriaEIdentificadorSempreVemDaPersistencia() {
        when(repositorio.paginaAutenticada(PaginaEngajamento.PORTAL_INICIO, 11, "", agora)).thenReturn("id-servidor");
        assertEquals("id-servidor", servico.paginaAutenticada(PaginaEngajamento.PORTAL_INICIO, 11, "").orElseThrow());
        doThrow(new DataAccessResourceFailureException("falha sintética")).when(repositorio).reserva(11, "id-servidor", agora);
        assertDoesNotThrow(() -> servico.reserva(11, "id-servidor")); assertEquals(1, estado.falhas());
    }
}
