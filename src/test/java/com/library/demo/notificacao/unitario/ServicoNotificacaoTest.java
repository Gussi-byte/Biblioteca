package com.library.demo.notificacao.unitario;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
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
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import com.library.demo.acervo.compatibilidade.Obra;
import com.library.demo.acervo.dominio.RegistroAcervo;
import com.library.demo.biblioteca.dominio.Biblioteca;
import com.library.demo.emprestimo.dominio.Emprestimo;
import com.library.demo.notificacao.dominio.Notificacao;
import com.library.demo.notificacao.dominio.TipoNotificacao;
import com.library.demo.notificacao.persistencia.RepositorioNotificacao;
import com.library.demo.notificacao.persistencia.RepositorioNotificacao.ResumoNotificacao;
import com.library.demo.notificacao.aplicacao.ServicoNotificacao;
import com.library.demo.reserva.dominio.Reserva;
import com.library.demo.usuario.dominio.Usuario;

/** Confere criação e gestão das notificações com repositórios simulados. */
@ExtendWith(MockitoExtension.class)
class ServicoNotificacaoTest {

        private static final Instant INSTANTE_ATUAL = Instant.parse("2026-10-08T15:00:00Z");
        private static final LocalDateTime AGORA = LocalDateTime.ofInstant(INSTANTE_ATUAL, ZoneOffset.UTC);

        @Mock
        private RepositorioNotificacao notificacoes;

        private ServicoNotificacao servico;

        @BeforeEach
        void configurar() {
                servico = new ServicoNotificacao(
                                notificacoes,
                                Clock.fixed(INSTANTE_ATUAL, ZoneOffset.UTC));
        }

        @Test
        void deveNotificarReservaAprovadaComPrazoDeRetirada() {
                Reserva reserva = reservaAprovada(AGORA.plusDays(3));
                permitirPersistencia();

                var resposta = servico.notificarReservaAprovada(reserva);

                ArgumentCaptor<Notificacao> captor = ArgumentCaptor.forClass(Notificacao.class);
                verify(notificacoes).save(captor.capture());
                Notificacao criada = captor.getValue();

                assertEquals(TipoNotificacao.RESERVA_APROVADA, criada.getTipo());
                assertEquals("Reserva aprovada", criada.getTitulo());
                assertTrue(criada.getMensagem().contains("11/10/2026 às 15:00"));
                assertEquals("/perfil#reservas", criada.getLink());
                assertEquals(AGORA, criada.getCriadoEm());
                assertFalse(resposta.lida());
        }

        @Test
        void deveRegistrarAvisoAdministrativoComRemetenteELimiteVisual() {
                Usuario destinatario = usuario(2L);
                Usuario remetente = usuario(3L);
                remetente.setNomeUsuario("Bibliotecária Ana");
                permitirPersistencia();

                servico.notificarAvisoAdministrativo(
                                destinatario,
                                remetente,
                                "  Sua reserva está disponível no balcão.  ");

                ArgumentCaptor<Notificacao> captor = ArgumentCaptor.forClass(Notificacao.class);
                verify(notificacoes).save(captor.capture());
                Notificacao criada = captor.getValue();
                assertEquals(TipoNotificacao.AVISO_ADMINISTRATIVO, criada.getTipo());
                assertEquals("Mensagem de Bibliotecária Ana", criada.getTitulo());
                assertEquals("Sua reserva está disponível no balcão.", criada.getMensagem());
                assertEquals("/perfil", criada.getLink());
        }

        @Test
        void deveRecusarAvisoAdministrativoVazioOuAcimaDe240Caracteres() {
                Usuario destinatario = usuario(2L);
                Usuario remetente = usuario(3L);

                assertThrows(
                                IllegalArgumentException.class,
                                () -> servico.notificarAvisoAdministrativo(
                                                destinatario,
                                                remetente,
                                                "   "));
                IllegalArgumentException excedente = assertThrows(
                                IllegalArgumentException.class,
                                () -> servico.notificarAvisoAdministrativo(
                                                destinatario,
                                                remetente,
                                                "a".repeat(241)));

                assertEquals(
                                "A mensagem deve ter no máximo 240 caracteres.",
                                excedente.getMessage());
                verify(notificacoes, never()).save(any());
        }

        @Test
        void deveExcluirCaixaPessoalAntesDaExclusaoDaConta() {
                servico.excluirTodasDoUsuario(2L);

                verify(notificacoes).deleteByUsuarioId(2L);
        }

        @Test
        void deveRecusarAvisoDeReservaQueJaExpirou() {
                Reserva reserva = reservaAprovada(AGORA);

                IllegalStateException erro = assertThrows(
                                IllegalStateException.class,
                                () -> servico.notificarReservaProximaDeExpirar(reserva));

                assertEquals(
                                "A reserva já atingiu o prazo de expiração.",
                                erro.getMessage());
                verify(notificacoes, never()).save(any());
        }

        @Test
        void deveInformarQuandoEmprestimoVenceHoje() {
                Emprestimo emprestimo = emprestimoAtivo(LocalDate.of(2026, 10, 8));
                permitirPersistencia();

                servico.notificarEmprestimoProximoDoPrazo(emprestimo);

                ArgumentCaptor<Notificacao> captor = ArgumentCaptor.forClass(Notificacao.class);
                verify(notificacoes).save(captor.capture());
                assertTrue(captor.getValue().getMensagem().contains("vence hoje"));
                assertTrue(captor.getValue().getMensagem().contains("08/10/2026"));
        }

        @Test
        void deveRecusarLembreteDeEmprestimoAtrasado() {
                Emprestimo emprestimo = emprestimoAtivo(LocalDate.of(2026, 10, 7));

                IllegalStateException erro = assertThrows(
                                IllegalStateException.class,
                                () -> servico.notificarEmprestimoProximoDoPrazo(emprestimo));

                assertEquals("O empréstimo informado já está em atraso.", erro.getMessage());
                verify(notificacoes, never()).save(any());
        }

        @Test
        void deveMarcarNotificacaoDoUsuarioComoLidaNoInstanteAtual() {
                Notificacao notificacao = notificacao(10L, usuario(2L));
                notificacao.marcarComoLida(AGORA);
                var projecao = resumo(notificacao);
                when(notificacoes.consultarResumoPorIdEUsuario(10L, 2L))
                                .thenReturn(Optional.of(projecao));

                var resposta = servico.marcarComoLida(10L, 2L);

                assertTrue(resposta.lida());
                assertEquals(AGORA, resposta.lidaEm());
                verify(notificacoes).marcarNaoLidaDoUsuario(10L, 2L, AGORA);
        }

        @Test
        void deveUsarMesmoInstanteAoMarcarTodasComoLidas() {
                when(notificacoes.marcarNaoLidasDoUsuario(2L, AGORA)).thenReturn(2);

                int quantidade = servico.marcarTodasComoLidas(2L);

                assertEquals(2, quantidade);
                verify(notificacoes).marcarNaoLidasDoUsuario(2L, AGORA);
                verify(notificacoes, never()).saveAll(any());
        }

        @Test
        void deveImpedirAcessoANotificacaoDeOutroUsuario() {
                when(notificacoes.consultarResumoPorIdEUsuario(10L, 2L))
                                .thenReturn(Optional.empty());

                IllegalArgumentException erro = assertThrows(
                                IllegalArgumentException.class,
                                () -> servico.marcarComoLida(10L, 2L));

                assertEquals(
                                "Notificação não encontrada para o usuário autenticado.",
                                erro.getMessage());
                verify(notificacoes, never()).save(any());
        }

        @Test
        void deveValidarDadosObrigatoriosDaRenovacaoAprovada() {
                NullPointerException emprestimoAusente = assertThrows(
                                NullPointerException.class,
                                () -> servico.notificarRenovacaoAprovada(
                                                null, LocalDate.of(2026, 10, 20)));
                NullPointerException dataAusente = assertThrows(
                                NullPointerException.class,
                                () -> servico.notificarRenovacaoAprovada(
                                                emprestimoAtivo(LocalDate.of(2026, 10, 10)), null));

                assertEquals(
                                "O empréstimo da notificação é obrigatório.",
                                emprestimoAusente.getMessage());
                assertEquals(
                                "A nova data da renovação é obrigatória.",
                                dataAusente.getMessage());
                verify(notificacoes, never()).save(any());
        }

        private ResumoNotificacao resumo(Notificacao notificacao) {
                var resumo = mock(ResumoNotificacao.class);
                when(resumo.getId()).thenReturn(notificacao.getId());
                when(resumo.getTipo()).thenReturn(notificacao.getTipo());
                when(resumo.getTitulo()).thenReturn(notificacao.getTitulo());
                when(resumo.getMensagem()).thenReturn(notificacao.getMensagem());
                when(resumo.getLink()).thenReturn(notificacao.getLink());
                when(resumo.getLida()).thenReturn(notificacao.getLida());
                when(resumo.getCriadoEm()).thenReturn(notificacao.getCriadoEm());
                when(resumo.getLidaEm()).thenReturn(notificacao.getLidaEm());
                return resumo;
        }

        private void permitirPersistencia() {
                when(notificacoes.save(any(Notificacao.class)))
                                .thenAnswer(chamada -> {
                                        Notificacao notificacao = chamada.getArgument(0);
                                        ReflectionTestUtils.setField(notificacao, "id", 50L);
                                        return notificacao;
                                });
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
                                .usuario(usuario(2L))
                                .criadoEm(AGORA.minusDays(1))
                                .build();
                reserva.aprovar(AGORA.minusHours(1), expiraEm);
                return reserva;
        }

        private Emprestimo emprestimoAtivo(LocalDate devolucao) {
                Emprestimo emprestimo = new Emprestimo();
                emprestimo.setObra(obra());
                emprestimo.setUsuario(usuario(2L));
                emprestimo.setDataEmprestimo(LocalDate.of(2026, 10, 1));
                emprestimo.setDataDevolucaoPrevista(devolucao);
                return emprestimo;
        }

        private Notificacao notificacao(Long id, Usuario usuario) {
                Notificacao notificacao = Notificacao.construtor()
                                .usuario(usuario)
                                .tipo(TipoNotificacao.RESERVA_APROVADA)
                                .titulo("Reserva aprovada")
                                .mensagem("Sua reserva foi aprovada.")
                                .link("/perfil#reservas")
                                .criadoEm(AGORA.minusHours(1))
                                .construir();
                ReflectionTestUtils.setField(notificacao, "id", id);
                return notificacao;
        }

        private Obra obra() {
                Obra obra = new Obra();
                obra.setId(1L);
                obra.setTitulo("Dom Casmurro");
                return obra;
        }

        private Usuario usuario(Long id) {
                Usuario usuario = new Usuario();
                usuario.setId(id);
                usuario.setNomeUsuario("Leitor");
                usuario.setEmail("leitor@example.com");
                usuario.setAtivo(true);
                return usuario;
        }
}
