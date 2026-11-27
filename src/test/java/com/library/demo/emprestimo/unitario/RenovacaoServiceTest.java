package com.library.demo.emprestimo.unitario;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.lenient;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import com.library.demo.acervo.compatibilidade.Obra;
import com.library.demo.acervo.dominio.Exemplar;
import com.library.demo.acervo.dominio.RegistroAcervo;
import com.library.demo.biblioteca.dominio.Biblioteca;
import com.library.demo.biblioteca.aplicacao.ServicoBibliotecaAtual;
import com.library.demo.biblioteca.aplicacao.ServicoVinculoBiblioteca;
import com.library.demo.biblioteca.dominio.ExcecaoAcessoBiblioteca;
import com.library.demo.emprestimo.configuracao.PropriedadesRenovacao;
import com.library.demo.emprestimo.aplicacao.dto.RenovacaoDecisaoRequest;
import com.library.demo.emprestimo.dominio.Emprestimo;
import com.library.demo.emprestimo.dominio.SolicitacaoRenovacao;
import com.library.demo.emprestimo.dominio.StatusEmprestimo;
import com.library.demo.emprestimo.dominio.StatusSolicitacaoRenovacao;
import com.library.demo.emprestimo.persistencia.EmprestimoRepository;
import com.library.demo.emprestimo.persistencia.SolicitacaoRenovacaoRepository;
import com.library.demo.emprestimo.aplicacao.RenovacaoService;
import com.library.demo.notificacao.aplicacao.ServicoNotificacao;
import com.library.demo.reserva.dominio.StatusReserva;
import com.library.demo.reserva.persistencia.ReservaRepository;
import com.library.demo.compartilhado.excecao.ExcecaoConflitoNegocio;
import com.library.demo.usuario.dominio.Usuario;

/** Confere pedidos e decisões de renovação, incluindo limites e recusas. */
@ExtendWith(MockitoExtension.class)
class RenovacaoServiceTest {

        @Mock
        EmprestimoRepository emprestimos;
        @Mock
        SolicitacaoRenovacaoRepository pedidos;
        @Mock
        ReservaRepository reservas;
        @Mock
        ServicoNotificacao notificacoes;
        @Mock
        ServicoBibliotecaAtual bibliotecaAtual;
        @Mock
        ServicoVinculoBiblioteca vinculos;
        @Mock
        Biblioteca biblioteca;
        @Mock
        Exemplar exemplar;
        @Mock
        RegistroAcervo registro;

        private final Clock clock = Clock.fixed(
                        Instant.parse("2026-09-22T15:00:00Z"), ZoneOffset.UTC);

        @BeforeEach
        void configurarBiblioteca() {
                lenient().when(bibliotecaAtual.obter()).thenReturn(biblioteca);
                lenient().when(biblioteca.getId()).thenReturn(1L);
                lenient().when(exemplar.getBiblioteca()).thenReturn(biblioteca);
                lenient().when(exemplar.getRegistroAcervo()).thenReturn(registro);
                lenient().when(registro.getId()).thenReturn(31L);
                lenient().when(registro.getBiblioteca()).thenReturn(biblioteca);
                Obra obraLegada = new Obra();
                obraLegada.setId(1L);
                lenient().when(registro.getObraLegada()).thenReturn(obraLegada);
        }

        @Test
        void devePersistirObservacaoEInformarLimitesConfigurados() {
                RenovacaoService service = service(10);
                Emprestimo emprestimo = emprestimo();
                SolicitacaoRenovacao pedido = new SolicitacaoRenovacao(
                                emprestimo, LocalDateTime.of(2026, 9, 22, 10, 0));
                ReflectionTestUtils.setField(pedido, "id", 20L);

                emprestimo.registrarAvisoDevolucao(LocalDateTime.of(2026, 9, 22, 11, 0));
                when(pedidos.findByIdAndEmprestimoBibliotecaId(20L, 1L))
                                .thenReturn(Optional.of(pedido));
                when(emprestimos.bloquearPorIdEBiblioteca(10L, 1L)).thenReturn(Optional.of(emprestimo));
                when(pedidos.bloquearPorIdEBiblioteca(20L, 1L))
                                .thenReturn(Optional.of(pedido));

                var resposta = service.aprovar(
                                20L,
                                new RenovacaoDecisaoRequest(LocalDate.of(2026, 10, 10), "  Aprovada pela equipe  "));

                assertEquals(StatusSolicitacaoRenovacao.APROVADA, pedido.getStatus());
                assertEquals("Aprovada pela equipe", pedido.getObservacao());
                assertEquals(LocalDate.of(2026, 10, 1), resposta.dataMinimaPermitida());
                assertEquals(LocalDate.of(2026, 10, 10), resposta.dataMaximaPermitida());
                assertNull(emprestimo.getAvisoDevolucaoEnviadoEm());
                verify(notificacoes).notificarRenovacaoAprovada(emprestimo, LocalDate.of(2026, 10, 10));
        }

        @Test
        void deveRecusarConfiguracaoDePrazoInvalida() {
                assertThrows(IllegalArgumentException.class, () -> service(0));
        }

        @Test
        void deveCriarSolicitacaoPendenteParaODonoDoEmprestimo() {
                RenovacaoService service = service(7);
                Emprestimo emprestimo = emprestimo();
                when(emprestimos.bloquearPorIdEBiblioteca(10L, 1L)).thenReturn(Optional.of(emprestimo));
                when(pedidos.save(any(SolicitacaoRenovacao.class)))
                                .thenAnswer(chamada -> chamada.getArgument(0));

                var resposta = service.solicitar(10L, 2L);

                assertEquals("PENDENTE", resposta.status());
                assertEquals(LocalDate.of(2026, 10, 1), resposta.dataMinimaPermitida());
                assertEquals(LocalDate.of(2026, 10, 7), resposta.dataMaximaPermitida());
                assertEquals(LocalDateTime.of(2026, 9, 22, 15, 0), resposta.solicitadoEm());
                verify(pedidos).save(any(SolicitacaoRenovacao.class));
        }

        @Test
        void deveOcultarEmprestimoDeOutroUsuario() {
                RenovacaoService service = service(7);
                Emprestimo emprestimo = emprestimo();
                when(emprestimos.bloquearPorIdEBiblioteca(10L, 1L))
                                .thenReturn(Optional.of(emprestimo));

                IllegalArgumentException erro = assertThrows(
                                IllegalArgumentException.class, () -> service.solicitar(10L, 99L));

                assertEquals("Empréstimo não encontrado.", erro.getMessage());
                verifyNoInteractions(pedidos, reservas);
        }

        @Test
        void deveImpedirSolicitacaoDuplicada() {
                RenovacaoService service = service(7);
                Emprestimo emprestimo = emprestimo();
                when(emprestimos.bloquearPorIdEBiblioteca(10L, 1L))
                                .thenReturn(Optional.of(emprestimo));
                when(pedidos.existsByEmprestimoIdAndStatus(10L, StatusSolicitacaoRenovacao.PENDENTE))
                                .thenReturn(true);

                assertThrows(ExcecaoConflitoNegocio.class, () -> service.solicitar(10L, 2L));

                verify(pedidos, never()).save(any());
        }

        @Test
        void deveImpedirRenovacaoQuandoAcessoInstitucionalEstaSuspenso() {
                RenovacaoService service = service(7);
                Emprestimo emprestimo = emprestimo();
                when(emprestimos.bloquearPorIdEBiblioteca(10L, 1L))
                                .thenReturn(Optional.of(emprestimo));
                when(vinculos.bloquearVinculoAtivo(emprestimo.getUsuario()))
                                .thenThrow(new ExcecaoAcessoBiblioteca(
                                                "A conta não possui vínculo ativo com esta biblioteca."));

                ExcecaoAcessoBiblioteca erro = assertThrows(
                                ExcecaoAcessoBiblioteca.class,
                                () -> service.solicitar(10L, 2L));

                assertEquals(
                                "A conta não possui vínculo ativo com esta biblioteca.",
                                erro.getMessage());
                verify(pedidos, never()).save(any());
        }

        @Test
        void deveImpedirRenovacaoDeEmprestimoDevolvido() {
                RenovacaoService service = service(7);
                Emprestimo emprestimo = emprestimo();
                emprestimo.setStatus(StatusEmprestimo.DEVOLVIDO);
                when(emprestimos.bloquearPorIdEBiblioteca(10L, 1L)).thenReturn(Optional.of(emprestimo));

                ExcecaoConflitoNegocio erro = assertThrows(
                                ExcecaoConflitoNegocio.class, () -> service.solicitar(10L, 2L));

                assertTrue(erro.getMessage().contains("ativos"));
                verifyNoInteractions(pedidos, reservas);
        }

        @Test
        void deveImpedirRenovacaoEmAtraso() {
                RenovacaoService service = service(7);
                Emprestimo emprestimo = emprestimo();
                emprestimo.setDataDevolucaoPrevista(LocalDate.of(2026, 9, 21));
                when(emprestimos.bloquearPorIdEBiblioteca(10L, 1L)).thenReturn(Optional.of(emprestimo));

                ExcecaoConflitoNegocio erro = assertThrows(
                                ExcecaoConflitoNegocio.class, () -> service.solicitar(10L, 2L));

                assertTrue(erro.getMessage().contains("atraso"));
                verifyNoInteractions(pedidos, reservas);
        }

        @Test
        void deveImpedirRenovacaoQuandoObraTemReservaAtiva() {
                RenovacaoService service = service(7);
                Emprestimo emprestimo = emprestimo();
                when(emprestimos.bloquearPorIdEBiblioteca(10L, 1L))
                                .thenReturn(Optional.of(emprestimo));
                when(reservas.existsByRegistroAcervoIdAndStatusIn(31L,
                                List.of(StatusReserva.PENDENTE, StatusReserva.APROVADA))).thenReturn(true);

                ExcecaoConflitoNegocio erro = assertThrows(
                                ExcecaoConflitoNegocio.class, () -> service.solicitar(10L, 2L));

                assertTrue(erro.getMessage().contains("reserva"));
                verify(pedidos, never()).save(any());
        }

        @Test
        void deveListarPedidosDoUsuarioEAFilaPendente() {
                RenovacaoService service = service(7);
                SolicitacaoRenovacao pedido = pedidoPendente();
                when(pedidos
                                .findByEmprestimoUsuarioIdAndEmprestimoBibliotecaIdOrderBySolicitadoEmDesc(2L, 1L))
                                .thenReturn(List.of(pedido));
                when(pedidos.findByStatusAndEmprestimoBibliotecaIdOrderBySolicitadoEmAsc(
                                StatusSolicitacaoRenovacao.PENDENTE, 1L))
                                .thenReturn(List.of(pedido));

                var meusPedidos = service.meusPedidos(2L);
                var pendentes = service.pendentes();

                assertEquals(10L, meusPedidos.get(0).emprestimoId());
                assertEquals("Dom Casmurro", pendentes.get(0).obra());
        }

        @Test
        void deveUsarPrazoMaximoQuandoAprovacaoNaoInformaData() {
                RenovacaoService service = service(7);
                Emprestimo emprestimo = emprestimo();
                SolicitacaoRenovacao pedido = pedidoPendente(emprestimo);
                prepararAnalise(pedido, emprestimo);

                var resposta = service.aprovar(20L, null);

                assertEquals(LocalDate.of(2026, 10, 7), resposta.novaDataDevolucao());
                assertEquals(LocalDate.of(2026, 10, 7), emprestimo.getDataDevolucaoPrevista());
        }

        @Test
        void deveRecusarDataForaDoIntervaloPermitido() {
                RenovacaoService service = service(7);
                Emprestimo emprestimo = emprestimo();
                SolicitacaoRenovacao pedido = pedidoPendente(emprestimo);
                prepararAnalise(pedido, emprestimo);

                IllegalArgumentException erro = assertThrows(IllegalArgumentException.class,
                                () -> service.aprovar(20L,
                                                new RenovacaoDecisaoRequest(LocalDate.of(2026, 10, 8), null)));

                assertTrue(erro.getMessage().contains("2026-10-01"));
                assertEquals(StatusSolicitacaoRenovacao.PENDENTE, pedido.getStatus());
                verifyNoInteractions(notificacoes);
        }

        @Test
        void deveRejeitarPedidoEComunicarLeitor() {
                RenovacaoService service = service(7);
                Emprestimo emprestimo = emprestimo();
                SolicitacaoRenovacao pedido = pedidoPendente(emprestimo);
                prepararAnalise(pedido, emprestimo);

                var resposta = service.rejeitar(20L, "  Existe uma reserva  ");

                assertEquals("REJEITADA", resposta.status());
                assertEquals("Existe uma reserva", resposta.observacao());
                verify(notificacoes).notificarRenovacaoRejeitada(emprestimo);
        }

        @Test
        void deveOcultarSolicitacaoDeOutraBibliotecaNaAnalise() {
                RenovacaoService service = service(7);
                when(pedidos.findByIdAndEmprestimoBibliotecaId(20L, 1L))
                                .thenReturn(Optional.empty());

                IllegalArgumentException erro = assertThrows(
                                IllegalArgumentException.class,
                                () -> service.aprovar(20L, null));

                assertEquals("Solicitação não encontrada.", erro.getMessage());
                verify(notificacoes, never()).notificarRenovacaoAprovada(any(), any());
        }

        @Test
        void naoDeveNotificarNovamentePedidoJaAnalisado() {
                RenovacaoService service = service(7);
                Emprestimo emprestimo = emprestimo();
                SolicitacaoRenovacao pedido = pedidoPendente(emprestimo);
                pedido.rejeitar("Primeira análise", LocalDateTime.of(2026, 9, 22, 14, 0));
                prepararAnalise(pedido, emprestimo);

                assertThrows(ExcecaoConflitoNegocio.class,
                                () -> service.rejeitar(20L, "Segunda análise"));

                verifyNoInteractions(notificacoes);
        }

        private RenovacaoService service(int dias) {
                PropriedadesRenovacao propriedades = new PropriedadesRenovacao();
                propriedades.setPrazoDias(dias);
                return new RenovacaoService(
                                emprestimos, pedidos, reservas, notificacoes, clock, propriedades,
                                bibliotecaAtual, vinculos);
        }

        private SolicitacaoRenovacao pedidoPendente() {
                return pedidoPendente(emprestimo());
        }

        private SolicitacaoRenovacao pedidoPendente(Emprestimo emprestimo) {
                SolicitacaoRenovacao pedido = new SolicitacaoRenovacao(
                                emprestimo, LocalDateTime.of(2026, 9, 22, 10, 0));
                ReflectionTestUtils.setField(pedido, "id", 20L);
                return pedido;
        }

        private void prepararAnalise(SolicitacaoRenovacao pedido, Emprestimo emprestimo) {
                when(pedidos.findByIdAndEmprestimoBibliotecaId(20L, 1L))
                                .thenReturn(Optional.of(pedido));
                when(emprestimos.bloquearPorIdEBiblioteca(10L, 1L))
                                .thenReturn(Optional.of(emprestimo));
                when(pedidos.bloquearPorIdEBiblioteca(20L, 1L))
                                .thenReturn(Optional.of(pedido));
        }

        private Emprestimo emprestimo() {
                Obra obra = new Obra();
                obra.setId(1L);
                obra.setTitulo("Dom Casmurro");
                obra.associarBiblioteca(biblioteca);
                Usuario usuario = new Usuario();
                usuario.setId(2L);
                usuario.setNomeUsuario("Leitor");
                Emprestimo emprestimo = new Emprestimo();
                ReflectionTestUtils.setField(emprestimo, "id", 10L);
                emprestimo.vincularAoAcervo(obra, registro, exemplar);
                emprestimo.setUsuario(usuario);
                emprestimo.setDataEmprestimo(LocalDate.of(2026, 9, 1));
                emprestimo.setDataDevolucaoPrevista(LocalDate.of(2026, 9, 30));
                return emprestimo;
        }
}
