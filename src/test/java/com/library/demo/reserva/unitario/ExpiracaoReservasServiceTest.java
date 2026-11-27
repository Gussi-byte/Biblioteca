package com.library.demo.reserva.unitario;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.library.demo.reserva.aplicacao.ExpiracaoReservasService;
import com.library.demo.reserva.aplicacao.ReservaService;
import com.library.demo.reserva.dominio.StatusReserva;
import com.library.demo.reserva.persistencia.ReservaRepository;

/** Confere a expiração por biblioteca e a continuidade após falha em uma instituição. */
@ExtendWith(MockitoExtension.class)
class ExpiracaoReservasServiceTest {

    private static final Clock RELOGIO = Clock.fixed(
            Instant.parse("2026-11-23T15:00:00Z"), ZoneOffset.UTC);
    private static final LocalDateTime AGORA = LocalDateTime.now(RELOGIO);

    @Mock
    private ReservaRepository reservas;
    @Mock
    private ReservaService servicoReserva;

    private ExpiracaoReservasService expiracao;

    @BeforeEach
    void configurar() {
        expiracao = new ExpiracaoReservasService(reservas, servicoReserva, RELOGIO);
    }

    @Test
    void deveExpirarCadaBibliotecaEncontrada() {
        when(reservas.buscarBibliotecasComReservasVencidas(StatusReserva.APROVADA, AGORA))
                .thenReturn(List.of(2L, 9L));
        when(servicoReserva.expirarVencidasNaBiblioteca(2L)).thenReturn(3);
        when(servicoReserva.expirarVencidasNaBiblioteca(9L)).thenReturn(1);

        assertEquals(4, expiracao.expirarVencidas());

        var ordem = inOrder(servicoReserva);
        ordem.verify(servicoReserva).expirarVencidasNaBiblioteca(2L);
        ordem.verify(servicoReserva).expirarVencidasNaBiblioteca(9L);
    }

    @Test
    void falhaEmUmaBibliotecaNaoDeveImpedirAsSeguintes() {
        when(reservas.buscarBibliotecasComReservasVencidas(StatusReserva.APROVADA, AGORA))
                .thenReturn(List.of(2L, 9L));
        when(servicoReserva.expirarVencidasNaBiblioteca(2L))
                .thenThrow(new IllegalStateException("Falha simulada"));
        when(servicoReserva.expirarVencidasNaBiblioteca(9L)).thenReturn(1);

        assertEquals(1, expiracao.expirarVencidas());

        var ordem = inOrder(servicoReserva);
        ordem.verify(servicoReserva).expirarVencidasNaBiblioteca(2L);
        ordem.verify(servicoReserva).expirarVencidasNaBiblioteca(9L);
    }

    @Test
    void semReservasVencidasNaoDeveAbrirProcessamentosPorBiblioteca() {
        when(reservas.buscarBibliotecasComReservasVencidas(StatusReserva.APROVADA, AGORA))
                .thenReturn(List.of());

        assertEquals(0, expiracao.expirarVencidas());
        verifyNoInteractions(servicoReserva);
    }
}
