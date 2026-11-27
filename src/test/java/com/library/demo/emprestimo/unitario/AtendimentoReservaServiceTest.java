package com.library.demo.emprestimo.unitario;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import com.library.demo.acervo.aplicacao.CirculacaoAcervoService;
import com.library.demo.acervo.aplicacao.CirculacaoAcervoService.ContextoCirculacao;
import com.library.demo.acervo.compatibilidade.Obra;
import com.library.demo.acervo.compatibilidade.SincronizadorAcervoLegado;
import com.library.demo.acervo.compatibilidade.StatusObra;
import com.library.demo.acervo.dominio.Exemplar;
import com.library.demo.acervo.dominio.RegistroAcervo;
import com.library.demo.acervo.persistencia.ObraRepository;
import com.library.demo.biblioteca.aplicacao.ServicoBibliotecaAtual;
import com.library.demo.biblioteca.aplicacao.ServicoVinculoBiblioteca;
import com.library.demo.biblioteca.dominio.Biblioteca;
import com.library.demo.compartilhado.excecao.ExcecaoConflitoNegocio;
import com.library.demo.emprestimo.aplicacao.AtendimentoReservaService;
import com.library.demo.emprestimo.aplicacao.dto.AtendimentoReservaRequest;
import com.library.demo.emprestimo.dominio.Emprestimo;
import com.library.demo.emprestimo.persistencia.EmprestimoRepository;
import com.library.demo.notificacao.aplicacao.ServicoNotificacao;
import com.library.demo.reserva.aplicacao.ReservaMapper;
import com.library.demo.reserva.aplicacao.ReservaService;
import com.library.demo.reserva.dominio.Reserva;
import com.library.demo.reserva.dominio.StatusReserva;
import com.library.demo.reserva.persistencia.ReservaRepository;
import com.library.demo.usuario.dominio.Usuario;

/** Confere a criação de empréstimo a partir de reserva aprovada e dentro do prazo. */
@ExtendWith(MockitoExtension.class)
class AtendimentoReservaServiceTest {

        private static final LocalDateTime AGORA = LocalDateTime.of(
                        2026, 10, 25, 12, 0);

        @Mock
        ReservaRepository reservas;
        @Mock
        ReservaService reservaService;
        @Mock
        ReservaMapper reservaMapper;
        @Mock
        ObraRepository obras;
        @Mock
        EmprestimoRepository emprestimos;
        @Mock
        CirculacaoAcervoService circulacaoAcervo;
        @Mock
        SincronizadorAcervoLegado estruturaAcervo;
        @Mock
        ServicoBibliotecaAtual bibliotecaAtual;
        @Mock
        ServicoVinculoBiblioteca vinculos;
        @Mock
        ServicoNotificacao notificacoes;
        @Mock
        Biblioteca biblioteca;
        @Mock
        RegistroAcervo registro;
        @Mock
        Exemplar exemplar;

        @Spy
        Clock clock = Clock.fixed(
                        Instant.parse("2026-10-25T12:00:00Z"), ZoneOffset.UTC);

        @InjectMocks
        AtendimentoReservaService service;

        @BeforeEach
        void configurarAcervo() {
                lenient().when(bibliotecaAtual.obter()).thenReturn(biblioteca);
                lenient().when(biblioteca.getId()).thenReturn(1L);
                lenient().when(registro.getId()).thenReturn(12L);
                lenient().when(registro.getBiblioteca()).thenReturn(biblioteca);
                lenient().when(exemplar.getId()).thenReturn(13L);
                lenient().when(exemplar.getBiblioteca()).thenReturn(biblioteca);
                lenient().when(exemplar.getRegistroAcervo()).thenReturn(registro);
        }

        @Test
        void deveCriarEmprestimoComDataEVinculoDaReserva() {
                Obra obra = obraReservada();
                Usuario usuario = usuarioAtivo();
                Reserva reserva = reservaAprovada(obra, usuario, AGORA.plusDays(2));
                AtendimentoReservaRequest dados = new AtendimentoReservaRequest(
                                LocalDate.of(2026, 10, 25),
                                LocalDate.of(2026, 11, 8),
                                " Retirada no balcão ");

                when(reservas.bloquearPorIdEBiblioteca(21L, 1L))
                                .thenReturn(Optional.of(reserva));
                when(obras.findByIdAndBibliotecaIdForUpdate(10L, 1L))
                                .thenReturn(Optional.of(obra));
                when(circulacaoAcervo.bloquearPorObra(obra))
                                .thenReturn(new ContextoCirculacao(registro, exemplar));
                when(emprestimos.save(any(Emprestimo.class))).thenAnswer(chamada -> {
                        Emprestimo emprestimo = chamada.getArgument(0);
                        ReflectionTestUtils.setField(emprestimo, "id", 31L);
                        return emprestimo;
                });

                var resposta = service.atender(21L, dados);

                ArgumentCaptor<Emprestimo> captor = ArgumentCaptor.forClass(Emprestimo.class);
                verify(emprestimos).save(captor.capture());
                Emprestimo salvo = captor.getValue();
                assertEquals(LocalDate.of(2026, 10, 25), salvo.getDataEmprestimo());
                assertEquals(LocalDate.of(2026, 11, 8), salvo.getDataDevolucaoPrevista());
                assertEquals("Retirada no balcão", salvo.getObservacoes());
                assertSame(reserva, salvo.getReservaOrigem());
                assertEquals(StatusReserva.ATENDIDA, reserva.getStatus());
                assertEquals(StatusObra.EMPRESTADO, obra.getStatus());
                assertEquals(31L, resposta.emprestimoId());
                verify(exemplar).emprestarReserva();
                verify(circulacaoAcervo).salvar(exemplar);
                verify(estruturaAcervo).sincronizarStatusCom(obra);
                verify(notificacoes).notificarEmprestimoRealizado(salvo);
        }

        @Test
        void deveRecusarReservaQueNaoFoiAprovada() {
                Obra obra = obraReservada();
                Reserva reserva = reservaPendente(obra, usuarioAtivo());
                when(reservas.bloquearPorIdEBiblioteca(21L, 1L))
                                .thenReturn(Optional.of(reserva));

                assertThrows(ExcecaoConflitoNegocio.class, () -> service.atender(
                                21L,
                                new AtendimentoReservaRequest(
                                                LocalDate.of(2026, 10, 25),
                                                LocalDate.of(2026, 11, 8),
                                                null)));

                verify(emprestimos, never()).save(any());
        }

        @Test
        void deveRecusarReservaAprovadaForaDoPrazo() {
                Obra obra = obraReservada();
                Reserva reserva = reservaAprovada(
                                obra, usuarioAtivo(), AGORA.minusMinutes(1));
                when(reservas.bloquearPorIdEBiblioteca(21L, 1L))
                                .thenReturn(Optional.of(reserva));

                assertThrows(ExcecaoConflitoNegocio.class, () -> service.atender(
                                21L,
                                new AtendimentoReservaRequest(
                                                LocalDate.of(2026, 10, 25),
                                                LocalDate.of(2026, 11, 8),
                                                null)));

                verify(emprestimos, never()).save(any());
        }

        private Reserva reservaAprovada(
                        Obra obra,
                        Usuario usuario,
                        LocalDateTime expiraEm) {
                Reserva reserva = reservaPendente(obra, usuario);
                reserva.aprovar(AGORA.minusDays(1), expiraEm);
                return reserva;
        }

        private Reserva reservaPendente(Obra obra, Usuario usuario) {
                lenient().when(registro.getObraLegada()).thenReturn(obra);
                Reserva reserva = Reserva.builder()
                                .obra(obra)
                                .registroAcervo(registro)
                                .usuario(usuario)
                                .criadoEm(AGORA.minusDays(2))
                                .build();
                ReflectionTestUtils.setField(reserva, "id", 21L);
                return reserva;
        }

        private Obra obraReservada() {
                Obra obra = new Obra();
                obra.setId(10L);
                obra.setTitulo("Dom Casmurro");
                obra.setStatus(StatusObra.RESERVADO);
                obra.associarBiblioteca(biblioteca);
                lenient().when(registro.getObraLegada()).thenReturn(obra);
                return obra;
        }

        private Usuario usuarioAtivo() {
                Usuario usuario = new Usuario();
                usuario.setId(20L);
                usuario.setNomeUsuario("Leitor");
                usuario.setEmail("leitor@example.com");
                usuario.setAtivo(true);
                return usuario;
        }
}
