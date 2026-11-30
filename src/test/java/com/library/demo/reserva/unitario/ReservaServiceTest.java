package com.library.demo.reserva.unitario;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import com.library.demo.acervo.compatibilidade.Obra;
import com.library.demo.acervo.dominio.Exemplar;
import com.library.demo.acervo.dominio.RegistroAcervo;
import com.library.demo.acervo.compatibilidade.StatusObra;
import com.library.demo.acervo.aplicacao.CirculacaoAcervoService;
import com.library.demo.acervo.aplicacao.CirculacaoAcervoService.ContextoCirculacao;
import com.library.demo.acervo.compatibilidade.SincronizadorAcervoLegado;
import com.library.demo.biblioteca.dominio.Biblioteca;
import com.library.demo.biblioteca.aplicacao.ServicoBibliotecaAtual;
import com.library.demo.biblioteca.aplicacao.ServicoVinculoBiblioteca;
import com.library.demo.notificacao.aplicacao.ServicoNotificacao;
import com.library.demo.reserva.configuracao.PropriedadesReserva;
import com.library.demo.reserva.aplicacao.ReservaMapper;
import com.library.demo.reserva.dominio.Reserva;
import com.library.demo.reserva.dominio.StatusReserva;
import com.library.demo.reserva.persistencia.ReservaObraRepository;
import com.library.demo.reserva.persistencia.ReservaRepository;
import com.library.demo.reserva.aplicacao.ReservaService;
import com.library.demo.usuario.dominio.Usuario;
import com.library.demo.usuario.persistencia.UsuarioRepository;

/** Confere solicitações e decisões de reservas respeitando titularidade e biblioteca. */
@ExtendWith(MockitoExtension.class)
class ReservaServiceTest {

        private static final Instant INSTANTE_ATUAL = Instant.parse("2026-10-08T15:00:00Z");
        private static final LocalDateTime AGORA = LocalDateTime.ofInstant(INSTANTE_ATUAL, ZoneOffset.UTC);

        @Mock
        private ReservaRepository reservas;
        @Mock
        private ReservaObraRepository obras;
        @Mock
        private UsuarioRepository usuarios;
        @Mock
        private ReservaMapper mapper;
        @Mock
        private ServicoNotificacao notificacoes;
        @Mock
        private ServicoBibliotecaAtual bibliotecaAtual;
        @Mock
        private Biblioteca biblioteca;
        @Mock
        private SincronizadorAcervoLegado estruturaAcervo;
        @Mock
        private CirculacaoAcervoService circulacaoAcervo;
        @Mock
        private ServicoVinculoBiblioteca vinculos;
        @Mock
        private RegistroAcervo registro;
        @Mock
        private Exemplar exemplar;

        private ReservaService service;

        @BeforeEach
        void configurar() {
                PropriedadesReserva propriedades = new PropriedadesReserva();
                propriedades.setPrazoDias(3);
                Clock relogio = Clock.fixed(INSTANTE_ATUAL, ZoneOffset.UTC);
                lenient().when(bibliotecaAtual.obter()).thenReturn(biblioteca);
                lenient().when(biblioteca.getId()).thenReturn(1L);
                lenient().when(registro.getId()).thenReturn(31L);
                lenient().when(registro.getBiblioteca()).thenReturn(biblioteca);
                Obra obraLegada = obra(1L, StatusObra.DISPONIVEL);
                lenient().when(registro.getObraLegada()).thenReturn(obraLegada);
                lenient().when(exemplar.getId()).thenReturn(41L);
                lenient().when(exemplar.getBiblioteca()).thenReturn(biblioteca);
                lenient().when(circulacaoAcervo.bloquearPorObra(any()))
                                .thenReturn(new ContextoCirculacao(registro, exemplar));

                service = new ReservaService(
                                reservas,
                                obras,
                                usuarios,
                                mapper,
                                propriedades,
                                notificacoes,
                                relogio,
                                bibliotecaAtual,
                                estruturaAcervo,
                                circulacaoAcervo,
                                vinculos);
        }

        @Test
        void deveCriarReservaEBloquearObraDisponivel() {
                Usuario usuario = usuario(2L, true);
                Obra obra = obra(1L, StatusObra.DISPONIVEL);
                prepararCriacao(usuario, obra);

                service.criarParaUsuario(usuario.getId(), obra.getId());

                var ordem = inOrder(vinculos, obras, circulacaoAcervo);
                ordem.verify(vinculos).bloquearVinculoAtivo(usuario);
                ordem.verify(obras).findByIdAndBibliotecaIdForUpdate(obra.getId(), 1L);
                ordem.verify(circulacaoAcervo).bloquearPorObra(obra);

                ArgumentCaptor<Reserva> captor = ArgumentCaptor.forClass(Reserva.class);
                verify(reservas).save(captor.capture());
                Reserva criada = captor.getValue();

                assertEquals(StatusReserva.PENDENTE, criada.getStatus());
                assertEquals(AGORA, criada.getCriadoEm());
                assertEquals(StatusObra.RESERVADO, obra.getStatus());
                verify(exemplar).reservar();
                verify(circulacaoAcervo).salvar(exemplar);
                verify(vinculos).bloquearVinculoAtivo(usuario);
                verify(obras).findByIdAndBibliotecaIdForUpdate(obra.getId(), 1L);
                verify(obras).save(obra);
                verify(estruturaAcervo).sincronizarStatusCom(obra);
        }

        @Test
        void deveRecusarUsuarioInativoAntesDeBloquearObra() {
                Usuario usuario = usuario(2L, false);
                when(usuarios.findById(usuario.getId())).thenReturn(Optional.of(usuario));

                IllegalArgumentException erro = assertThrows(
                                IllegalArgumentException.class,
                                () -> service.criarParaUsuario(usuario.getId(), 1L));

                assertEquals("O usuário está inativo.", erro.getMessage());
                verify(obras, never()).findByIdAndBibliotecaIdForUpdate(anyLong(), anyLong());
                verify(reservas, never()).save(any());
        }

        @Test
        void deveRecusarReservaDuplicadaDoMesmoUsuario() {
                Usuario usuario = usuario(2L, true);
                Obra obra = obra(1L, StatusObra.DISPONIVEL);
                when(usuarios.findById(usuario.getId())).thenReturn(Optional.of(usuario));
                when(obras.findByIdAndBibliotecaIdForUpdate(obra.getId(), 1L))
                                .thenReturn(Optional.of(obra));
                when(reservas.findFirstByRegistroAcervoIdAndStatusIn(any(), any()))
                                .thenReturn(Optional.empty());
                when(reservas.existsByUsuarioIdAndRegistroAcervoIdAndStatusIn(
                                any(), any(), any())).thenReturn(true);

                IllegalArgumentException erro = assertThrows(
                                IllegalArgumentException.class,
                                () -> service.criarParaUsuario(usuario.getId(), obra.getId()));

                assertEquals(
                                "Você já possui uma reserva pendente ou aprovada para esta obra.",
                                erro.getMessage());
                verify(reservas, never()).save(any());
                verify(obras, never()).save(any());
        }

        @Test
        void deveExpirarBloqueioVencidoAntesDeCriarNovaReserva() {
                Usuario usuarioAnterior = usuario(2L, true);
                Usuario novoUsuario = usuario(3L, true);
                Obra obra = obra(1L, StatusObra.RESERVADO);
                Reserva vencida = reservaPendente(10L, obra, usuarioAnterior);
                vencida.aprovar(AGORA.minusDays(4), AGORA.minusMinutes(1));

                when(usuarios.findById(novoUsuario.getId()))
                                .thenReturn(Optional.of(novoUsuario));
                when(obras.findByIdAndBibliotecaIdForUpdate(obra.getId(), 1L))
                                .thenReturn(Optional.of(obra));
                when(reservas.findFirstByRegistroAcervoIdAndStatusIn(any(), any()))
                                .thenReturn(Optional.of(vencida));
                when(reservas.save(any(Reserva.class)))
                                .thenAnswer(chamada -> chamada.getArgument(0));

                service.criarParaUsuario(novoUsuario.getId(), obra.getId());

                assertEquals(StatusReserva.EXPIRADA, vencida.getStatus());
                assertEquals(StatusObra.RESERVADO, obra.getStatus());
                verify(reservas, times(2)).save(any(Reserva.class));
                verify(obras, times(2)).save(obra);
        }

        @Test
        void deveAprovarComPrazoConfiguradoENotificar() {
                Obra obra = obra(1L, StatusObra.RESERVADO);
                Reserva reserva = reservaPendente(10L, obra, usuario(2L, true));
                when(reservas.findByIdAndBibliotecaId(10L, 1L)).thenReturn(Optional.of(reserva));
                when(reservas.save(reserva)).thenReturn(reserva);

                service.aprovarAdministrativa(10L);

                assertEquals(StatusReserva.APROVADA, reserva.getStatus());
                assertEquals(AGORA, reserva.getAprovadoEm());
                assertEquals(AGORA.plusDays(3), reserva.getExpiraEm());
                verify(notificacoes).notificarReservaAprovada(reserva);
        }

        @Test
        void deveRejeitarLiberarObraENotificar() {
                Obra obra = obra(1L, StatusObra.RESERVADO);
                Reserva reserva = reservaPendente(10L, obra, usuario(2L, true));
                when(reservas.findByIdAndBibliotecaId(10L, 1L)).thenReturn(Optional.of(reserva));
                when(obras.findByIdAndBibliotecaIdForUpdate(obra.getId(), 1L))
                                .thenReturn(Optional.of(obra));
                when(reservas.save(reserva)).thenReturn(reserva);

                service.rejeitarAdministrativa(10L);

                assertEquals(StatusReserva.REJEITADA, reserva.getStatus());
                assertEquals(AGORA, reserva.getRejeitadoEm());
                assertEquals(StatusObra.DISPONIVEL, obra.getStatus());
                verify(estruturaAcervo).sincronizarStatusCom(obra);
                verify(notificacoes).notificarReservaRejeitada(reserva);
        }

        @Test
        void deveExpirarReservasVencidasELiberarObras() {
                Obra primeiraObra = obra(1L, StatusObra.RESERVADO);
                Obra segundaObra = obra(2L, StatusObra.RESERVADO);
                Reserva primeira = reservaPendente(10L, primeiraObra, usuario(3L, true));
                Reserva segunda = reservaPendente(11L, segundaObra, usuario(4L, true));
                primeira.aprovar(AGORA.minusDays(4), AGORA.minusHours(2));
                segunda.aprovar(AGORA.minusDays(4), AGORA);

                when(reservas.findByStatusAndBibliotecaIdAndExpiraEmLessThanEqual(
                                StatusReserva.APROVADA, 1L, AGORA))
                                .thenReturn(List.of(primeira, segunda));
                when(obras.findByIdAndBibliotecaIdForUpdate(primeiraObra.getId(), 1L))
                                .thenReturn(Optional.of(primeiraObra));
                when(obras.findByIdAndBibliotecaIdForUpdate(segundaObra.getId(), 1L))
                                .thenReturn(Optional.of(segundaObra));

                int quantidade = service.expirarVencidas();

                assertEquals(2, quantidade);
                assertEquals(StatusReserva.EXPIRADA, primeira.getStatus());
                assertEquals(StatusReserva.EXPIRADA, segunda.getStatus());
                assertEquals(StatusObra.DISPONIVEL, primeiraObra.getStatus());
                assertEquals(StatusObra.DISPONIVEL, segundaObra.getStatus());
                verify(reservas, times(2)).save(any(Reserva.class));
        }

        @Test
        void expiracaoAgendadaDeveConsultarBibliotecaExplicitaSemContextoWeb() {
                when(reservas.findTop100ByStatusAndBibliotecaIdAndExpiraEmLessThanEqualOrderByExpiraEmAscIdAsc(
                                StatusReserva.APROVADA, 9L, AGORA)).thenReturn(List.of());

                assertEquals(0, service.expirarVencidasNaBiblioteca(9L));

                verify(reservas).findTop100ByStatusAndBibliotecaIdAndExpiraEmLessThanEqualOrderByExpiraEmAscIdAsc(
                                StatusReserva.APROVADA, 9L, AGORA);
                verifyNoInteractions(bibliotecaAtual);
        }

        @Test
        void expiracaoAgendadaDeveRejeitarBibliotecaInvalidaAntesDeConsultarReservas() {
                assertThrows(IllegalArgumentException.class,
                                () -> service.expirarVencidasNaBiblioteca(null));
                assertThrows(IllegalArgumentException.class,
                                () -> service.expirarVencidasNaBiblioteca(0L));

                verifyNoInteractions(reservas, bibliotecaAtual);
        }

        @Test
        void deveImpedirCancelamentoDeReservaDeOutroUsuario() {
                when(reservas.bloquearPorIdUsuarioEBiblioteca(10L, 2L, 1L))
                                .thenReturn(Optional.empty());

                IllegalArgumentException erro = assertThrows(
                                IllegalArgumentException.class,
                                () -> service.cancelarDoUsuario(10L, 2L));

                assertEquals(
                                "Reserva não encontrada para o usuário autenticado.",
                                erro.getMessage());
                verify(obras, never()).findByIdAndBibliotecaIdForUpdate(anyLong(), anyLong());
        }

        @Test
        void deveCancelarReservaPropriaELiberarExemplar() {
                Usuario usuario = usuario(2L, true);
                Obra obra = obra(1L, StatusObra.RESERVADO);
                Reserva reserva = reservaPendente(10L, obra, usuario);
                when(reservas.bloquearPorIdUsuarioEBiblioteca(10L, 2L, 1L))
                                .thenReturn(Optional.of(reserva));
                when(obras.findByIdAndBibliotecaIdForUpdate(1L, 1L))
                                .thenReturn(Optional.of(obra));
                when(reservas.save(reserva)).thenReturn(reserva);

                service.cancelarDoUsuario(10L, 2L);

                assertEquals(StatusReserva.CANCELADA, reserva.getStatus());
                assertEquals(StatusObra.DISPONIVEL, obra.getStatus());
                verify(exemplar).liberarReserva();
                verify(circulacaoAcervo).salvar(exemplar);
                verify(obras).save(obra);
        }

        @Test
        void deveOcultarReservaDeOutraBibliotecaNaAprovacao() {
                when(reservas.findByIdAndBibliotecaId(10L, 1L))
                                .thenReturn(Optional.empty());

                IllegalArgumentException erro = assertThrows(
                                IllegalArgumentException.class,
                                () -> service.aprovarAdministrativa(10L));

                assertEquals("Reserva não encontrada.", erro.getMessage());
                verify(notificacoes, never()).notificarReservaAprovada(any());
        }

        private void prepararCriacao(Usuario usuario, Obra obra) {
                when(usuarios.findById(usuario.getId())).thenReturn(Optional.of(usuario));
                when(obras.findByIdAndBibliotecaIdForUpdate(obra.getId(), 1L))
                                .thenReturn(Optional.of(obra));
                when(reservas.findFirstByRegistroAcervoIdAndStatusIn(any(), any()))
                                .thenReturn(Optional.empty());
                when(reservas.save(any(Reserva.class)))
                                .thenAnswer(chamada -> chamada.getArgument(0));
        }

        private Reserva reservaPendente(Long id, Obra obra, Usuario usuario) {
                RegistroAcervo registroDaObra = org.mockito.Mockito.mock(RegistroAcervo.class);
                lenient().when(registroDaObra.getBiblioteca()).thenReturn(biblioteca);
                lenient().when(registroDaObra.getObraLegada()).thenReturn(obra);
                Reserva reserva = Reserva.builder()
                                .obra(obra)
                                .registroAcervo(registroDaObra)
                                .usuario(usuario)
                                .criadoEm(AGORA.minusDays(5))
                                .build();
                ReflectionTestUtils.setField(reserva, "id", id);
                return reserva;
        }

        private Obra obra(Long id, StatusObra status) {
                Obra obra = new Obra();
                obra.setId(id);
                obra.setTitulo("Dom Casmurro");
                obra.setStatus(status);
                obra.associarBiblioteca(biblioteca);
                return obra;
        }

        private Usuario usuario(Long id, boolean ativo) {
                Usuario usuario = new Usuario();
                usuario.setId(id);
                usuario.setNomeUsuario("Leitor " + id);
                usuario.setEmail("leitor" + id + "@example.com");
                usuario.setAtivo(ativo);
                return usuario;
        }
}
