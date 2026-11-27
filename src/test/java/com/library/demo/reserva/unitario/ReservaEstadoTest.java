package com.library.demo.reserva.unitario;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import com.library.demo.acervo.compatibilidade.Obra;
import com.library.demo.acervo.dominio.RegistroAcervo;
import com.library.demo.biblioteca.dominio.Biblioteca;
import com.library.demo.reserva.dominio.Reserva;
import com.library.demo.reserva.dominio.StatusReserva;
import com.library.demo.usuario.dominio.Usuario;

/** Transições reais do domínio: cada recusa deve preservar estado e datas. */
class ReservaEstadoTest {
    private static final LocalDateTime AGORA = LocalDateTime.of(2026, 11, 24, 12, 0);

    @ParameterizedTest(name = "aprovação recusada em {0}")
    @EnumSource(value = StatusReserva.class, names = "PENDENTE", mode = EnumSource.Mode.EXCLUDE)
    void naoDeveAprovarNovamenteReservaJaDecidida(StatusReserva estado) {
        // Cada execução começa em um estado diferente de PENDENTE, com suas datas
        // salvas.
        var reserva = noEstado(estado);
        var aprovadoEm = reserva.getAprovadoEm();
        var expiraEm = reserva.getExpiraEm();

        // Uma nova aprovação deve ser recusada, mesmo com um prazo válido.
        assertThrows(IllegalStateException.class,
                () -> reserva.aprovar(AGORA.plusDays(1), AGORA.plusDays(2)));

        // A recusa não pode sobrescrever o estado nem as datas da decisão anterior.
        assertEquals(estado, reserva.getStatus());
        assertEquals(aprovadoEm, reserva.getAprovadoEm());
        assertEquals(expiraEm, reserva.getExpiraEm());
    }

    @ParameterizedTest(name = "rejeição recusada em {0}")
    @EnumSource(value = StatusReserva.class, names = "PENDENTE", mode = EnumSource.Mode.EXCLUDE)
    void naoDeveRejeitarReservaForaDoEstadoPendente(StatusReserva estado) {
        // Prepara uma reserva já decidida e guarda a data original de rejeição.
        var reserva = noEstado(estado);
        var rejeitadoEm = reserva.getRejeitadoEm();

        // Tenta rejeitar novamente e confere que nenhum dado foi alterado.
        assertThrows(IllegalStateException.class, () -> reserva.rejeitar(AGORA.plusDays(1)));

        assertEquals(estado, reserva.getStatus());
        assertEquals(rejeitadoEm, reserva.getRejeitadoEm());
    }

    @ParameterizedTest(name = "cancelamento recusado em {0}")
    @EnumSource(value = StatusReserva.class, names = { "CANCELADA", "REJEITADA", "EXPIRADA", "ATENDIDA" })
    void naoDeveCancelarReservaEncerrada(StatusReserva estado) {
        // Os estados parametrizados representam reservas que já foram encerradas.
        var reserva = noEstado(estado);
        var canceladoEm = reserva.getCanceladoEm();

        // Cancelar uma reserva encerrada não pode mudar seu histórico.
        assertThrows(IllegalStateException.class, () -> reserva.cancelar(AGORA.plusDays(1)));

        assertEquals(estado, reserva.getStatus());
        assertEquals(canceladoEm, reserva.getCanceladoEm());
    }

    @ParameterizedTest(name = "retirada recusada em {0}")
    @EnumSource(value = StatusReserva.class, names = "APROVADA", mode = EnumSource.Mode.EXCLUDE)
    void naoDeveAtenderReservaSemAprovacaoVigente(StatusReserva estado) {
        // Apenas APROVADA permite retirada; os demais estados entram neste teste.
        var reserva = noEstado(estado);
        var atendidoEm = reserva.getAtendidoEm();

        // A tentativa recusada não deve registrar uma retirada nem trocar o estado.
        assertThrows(IllegalStateException.class, () -> reserva.marcarComoAtendida(AGORA));

        assertEquals(estado, reserva.getStatus());
        assertEquals(atendidoEm, reserva.getAtendidoEm());
    }

    @Test
    void prazoDeveExpirarNoLimiteSemAnteciparOLimiteDeRetirada() {
        // Usa o prazo gravado pela própria aprovação, com um relógio conhecido.
        var reserva = noEstado(StatusReserva.APROVADA);
        var limite = reserva.getExpiraEm();

        // Um instante antes do limite, a reserva ainda deve permanecer aprovada.
        assertFalse(reserva.estaExpiradaEm(limite.minusNanos(1)));
        assertThrows(IllegalStateException.class, () -> reserva.expirar(limite.minusNanos(1)));
        assertEquals(StatusReserva.APROVADA, reserva.getStatus());
        assertTrue(reserva.estaExpiradaEm(limite));

        // No limite exato, a expiração é permitida e não representa uma retirada.
        reserva.expirar(limite);

        assertEquals(StatusReserva.EXPIRADA, reserva.getStatus());
        assertNull(reserva.getAtendidoEm());
    }

    @Test
    void aprovacaoComPrazoInvalidoNaoDeveConsumirUmaDecisaoValida() {
        // Começa sem decisão para testar um erro de prazo, não de estado.
        var reserva = noEstado(StatusReserva.PENDENTE);

        // Um prazo sem duração deve ser recusado sem marcar a reserva como aprovada.
        assertThrows(IllegalArgumentException.class, () -> reserva.aprovar(AGORA, AGORA));
        assertEquals(StatusReserva.PENDENTE, reserva.getStatus());
        assertNull(reserva.getAprovadoEm());

        // Depois da recusa, uma aprovação correta ainda precisa funcionar.
        reserva.aprovar(AGORA, AGORA.plusHours(1));

        assertEquals(StatusReserva.APROVADA, reserva.getStatus());
        assertEquals(AGORA, reserva.getAprovadoEm());
    }

    private Reserva noEstado(StatusReserva estado) {
        // Monta o domínio sem banco; o registro simulado fornece somente suas relações.
        var biblioteca = new Biblioteca("Biblioteca de teste", "teste-estados");
        var obra = new Obra();
        obra.associarBiblioteca(biblioteca);
        var registro = mock(RegistroAcervo.class);
        when(registro.getBiblioteca()).thenReturn(biblioteca);
        when(registro.getObraLegada()).thenReturn(obra);
        var reserva = Reserva.builder().obra(obra).registroAcervo(registro)
                .usuario(new Usuario()).criadoEm(AGORA.minusDays(1)).build();
        // Alcança cada estado pelas operações reais, sem alterar campos por reflexão.
        switch (estado) {
            case PENDENTE -> {
            }
            case CANCELADA -> reserva.cancelar(AGORA);
            case REJEITADA -> reserva.rejeitar(AGORA);
            case APROVADA -> reserva.aprovar(AGORA, AGORA.plusHours(1));
            case EXPIRADA -> {
                reserva.aprovar(AGORA.minusHours(2), AGORA.minusHours(1));
                reserva.expirar(AGORA);
            }
            case ATENDIDA -> {
                reserva.aprovar(AGORA, AGORA.plusHours(1));
                reserva.marcarComoAtendida(AGORA);
            }
        }
        return reserva;
    }
}
