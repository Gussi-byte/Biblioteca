package com.library.demo.notificacao.unitario;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.library.demo.acervo.compatibilidade.Obra;
import com.library.demo.acervo.dominio.RegistroAcervo;
import com.library.demo.biblioteca.dominio.Biblioteca;
import com.library.demo.emprestimo.dominio.Emprestimo;
import com.library.demo.emprestimo.dominio.StatusEmprestimo;
import com.library.demo.emprestimo.persistencia.EmprestimoRepository;
import com.library.demo.notificacao.configuracao.PropriedadesNotificacao;
import com.library.demo.notificacao.aplicacao.ServicoLembreteNotificacao;
import com.library.demo.notificacao.aplicacao.ServicoNotificacao;
import com.library.demo.reserva.dominio.Reserva;
import com.library.demo.reserva.dominio.StatusReserva;
import com.library.demo.reserva.persistencia.ReservaRepository;
import com.library.demo.usuario.dominio.Usuario;

/** Confere prazos e destinatários dos lembretes de circulação com relógio controlado. */
@ExtendWith(MockitoExtension.class)
class ServicoLembreteNotificacaoTest {

        private static final Instant INSTANTE_ATUAL = Instant.parse("2026-10-08T15:00:00Z");
        private static final LocalDateTime AGORA = LocalDateTime.ofInstant(INSTANTE_ATUAL, ZoneOffset.UTC);
        private static final LocalDate HOJE = LocalDate.of(2026, 10, 8);

        @Mock
        private ReservaRepository reservas;
        @Mock
        private EmprestimoRepository emprestimos;
        @Mock
        private ServicoNotificacao notificacoes;

        private ServicoLembreteNotificacao servico;

        @BeforeEach
        void configurar() {
                PropriedadesNotificacao propriedades = new PropriedadesNotificacao();
                propriedades.setReservaAvisoHoras(24);
                propriedades.setEmprestimoAvisoDias(2);

                servico = new ServicoLembreteNotificacao(
                                reservas,
                                emprestimos,
                                notificacoes,
                                propriedades,
                                Clock.fixed(INSTANTE_ATUAL, ZoneOffset.UTC));
        }

        @Test
        void deveNotificarEMarcarItensDentroDasJanelas() {
                Reserva reserva = reservaAprovada(AGORA.plusHours(12));
                Emprestimo emprestimo = emprestimoAtivo(HOJE.plusDays(2));
                when(reservas
                                .findTop100ByStatusAndExpiraEmAfterAndExpiraEmLessThanEqualAndAvisoExpiracaoEnviadoEmIsNullOrderByExpiraEmAscIdAsc(
                                                StatusReserva.APROVADA, AGORA, AGORA.plusHours(24)))
                                .thenReturn(List.of(reserva));
                when(emprestimos
                                .findTop100ByStatusAndDataDevolucaoPrevistaBetweenAndAvisoDevolucaoEnviadoEmIsNullOrderByDataDevolucaoPrevistaAscIdAsc(
                                                StatusEmprestimo.ATIVO, HOJE, HOJE.plusDays(2)))
                                .thenReturn(List.of(emprestimo));

                var resultado = servico.processarLembretes();

                assertEquals(1, resultado.reservasAvisadas());
                assertEquals(1, resultado.emprestimosAvisados());
                assertEquals(AGORA, reserva.getAvisoExpiracaoEnviadoEm());
                assertEquals(AGORA, emprestimo.getAvisoDevolucaoEnviadoEm());
                verify(notificacoes).notificarReservaProximaDeExpirar(reserva);
                verify(notificacoes).notificarEmprestimoProximoDoPrazo(emprestimo);
                verify(reservas).save(reserva);
                verify(emprestimos).save(emprestimo);
        }

        @Test
        void deveRetornarZeroQuandoNaoHaLembretes() {
                when(reservas
                                .findTop100ByStatusAndExpiraEmAfterAndExpiraEmLessThanEqualAndAvisoExpiracaoEnviadoEmIsNullOrderByExpiraEmAscIdAsc(
                                                any(), any(), any()))
                                .thenReturn(List.of());
                when(emprestimos
                                .findTop100ByStatusAndDataDevolucaoPrevistaBetweenAndAvisoDevolucaoEnviadoEmIsNullOrderByDataDevolucaoPrevistaAscIdAsc(
                                                any(), any(), any()))
                                .thenReturn(List.of());

                var resultado = servico.processarLembretes();

                assertEquals(0, resultado.reservasAvisadas());
                assertEquals(0, resultado.emprestimosAvisados());
                verify(reservas, never()).save(any());
                verify(emprestimos, never()).save(any());
        }

        @Test
        void naoDeveMarcarReservaQuandoNotificacaoFalhar() {
                Reserva reserva = reservaAprovada(AGORA.plusHours(12));
                when(reservas
                                .findTop100ByStatusAndExpiraEmAfterAndExpiraEmLessThanEqualAndAvisoExpiracaoEnviadoEmIsNullOrderByExpiraEmAscIdAsc(
                                                any(), any(), any()))
                                .thenReturn(List.of(reserva));
                when(notificacoes.notificarReservaProximaDeExpirar(reserva))
                                .thenThrow(new IllegalStateException("Falha ao persistir notificação"));

                IllegalStateException erro = assertThrows(
                                IllegalStateException.class,
                                () -> servico.processarLembretes());

                assertEquals("Falha ao persistir notificação", erro.getMessage());
                assertNull(reserva.getAvisoExpiracaoEnviadoEm());
                verify(reservas, never()).save(any());
                verify(emprestimos, never()).save(any());
        }

        private Reserva reservaAprovada(LocalDateTime expiraEm) {
                Biblioteca biblioteca = mock(Biblioteca.class);
                Obra obra = obra();
                obra.associarBiblioteca(biblioteca);
                RegistroAcervo registro = mock(RegistroAcervo.class);
                when(registro.getBiblioteca()).thenReturn(biblioteca);
                when(registro.getObraLegada()).thenReturn(obra);
                Reserva reserva = Reserva.builder()
                                .obra(obra)
                                .registroAcervo(registro)
                                .usuario(usuario())
                                .criadoEm(AGORA.minusDays(1))
                                .build();
                reserva.aprovar(AGORA.minusHours(1), expiraEm);
                return reserva;
        }

        private Emprestimo emprestimoAtivo(LocalDate devolucao) {
                Emprestimo emprestimo = new Emprestimo();
                emprestimo.setObra(obra());
                emprestimo.setUsuario(usuario());
                emprestimo.setDataEmprestimo(HOJE.minusDays(7));
                emprestimo.setDataDevolucaoPrevista(devolucao);
                return emprestimo;
        }

        private Obra obra() {
                Obra obra = new Obra();
                obra.setId(1L);
                obra.setTitulo("Dom Casmurro");
                return obra;
        }

        private Usuario usuario() {
                Usuario usuario = new Usuario();
                usuario.setId(2L);
                usuario.setNomeUsuario("Leitor");
                return usuario;
        }
}
