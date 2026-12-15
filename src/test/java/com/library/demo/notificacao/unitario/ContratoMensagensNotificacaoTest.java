package com.library.demo.notificacao.unitario;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.ArgumentMatchers.any;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import com.library.demo.acervo.compatibilidade.Obra;
import com.library.demo.acervo.dominio.RegistroAcervo;
import com.library.demo.biblioteca.dominio.Biblioteca;
import com.library.demo.emprestimo.dominio.Emprestimo;
import com.library.demo.notificacao.aplicacao.ServicoNotificacao;
import com.library.demo.notificacao.aplicacao.dto.NotificacaoResponse;
import com.library.demo.notificacao.dominio.Notificacao;
import com.library.demo.notificacao.dominio.TipoNotificacao;
import com.library.demo.notificacao.persistencia.RepositorioNotificacao;
import com.library.demo.reserva.dominio.Reserva;
import com.library.demo.reserva.dominio.StatusReserva;
import com.library.demo.usuario.dominio.Usuario;

/** Congela conteúdo, destino e tempo da fachada antes/depois da extração do compositor. */
@ExtendWith(MockitoExtension.class)
class ContratoMensagensNotificacaoTest {
    private static final Instant INSTANTE = Instant.parse("2026-10-08T15:00:00Z");
    private static final LocalDateTime AGORA = LocalDateTime.ofInstant(INSTANTE, ZoneOffset.UTC);
    @Mock RepositorioNotificacao repositorio;
    private ServicoNotificacao servico;
    private Usuario destinatario;

    @BeforeEach
    void preparar() {
        servico = new ServicoNotificacao(repositorio, Clock.fixed(INSTANTE, ZoneOffset.UTC));
        destinatario = new Usuario();
        destinatario.setId(7L);
    }

    @ParameterizedTest
    @EnumSource(TipoNotificacao.class)
    void conteudoDosOitoEventosPermaneceExato(TipoNotificacao tipo) {
        permitirGravacao();
        var resposta = switch (tipo) {
            case RESERVA_APROVADA -> servico.notificarReservaAprovada(reserva(StatusReserva.APROVADA));
            case RESERVA_REJEITADA -> servico.notificarReservaRejeitada(reserva(StatusReserva.REJEITADA));
            case RESERVA_EXPIRANDO -> servico.notificarReservaProximaDeExpirar(reserva(StatusReserva.APROVADA));
            case EMPRESTIMO_REALIZADO -> servico.notificarEmprestimoRealizado(emprestimo(2));
            case EMPRESTIMO_VENCENDO -> servico.notificarEmprestimoProximoDoPrazo(emprestimo(2));
            case RENOVACAO_APROVADA -> servico.notificarRenovacaoAprovada(emprestimo(2), AGORA.toLocalDate().plusDays(7));
            case RENOVACAO_REJEITADA -> servico.notificarRenovacaoRejeitada(emprestimo(2));
            case AVISO_ADMINISTRATIVO -> servico.notificarAvisoAdministrativo(destinatario, remetente(" Equipe "), "  Aviso <b>literal</b>.  ");
        };
        String titulo = switch (tipo) {
            case RESERVA_APROVADA -> "Reserva aprovada";
            case RESERVA_REJEITADA -> "Reserva rejeitada";
            case RESERVA_EXPIRANDO -> "Reserva próxima de expirar";
            case EMPRESTIMO_REALIZADO -> "Empréstimo registrado";
            case EMPRESTIMO_VENCENDO -> "Prazo de devolução próximo";
            case RENOVACAO_APROVADA -> "Renovação aprovada";
            case RENOVACAO_REJEITADA -> "Renovação rejeitada";
            case AVISO_ADMINISTRATIVO -> "Mensagem de Equipe";
        };
        String mensagem = switch (tipo) {
            case RESERVA_APROVADA -> "Sua reserva de \"Dom Casmurro\" foi aprovada. Retire a obra até 10/10/2026 às 15:00.";
            case RESERVA_REJEITADA -> "Sua solicitação de reserva para \"Dom Casmurro\" foi rejeitada pela biblioteca.";
            case RESERVA_EXPIRANDO -> "Sua reserva de \"Dom Casmurro\" está próxima de expirar. Retire a obra até 10/10/2026 às 15:00.";
            case EMPRESTIMO_REALIZADO -> "O empréstimo de \"Dom Casmurro\" foi registrado. A devolução está prevista para 10/10/2026.";
            case EMPRESTIMO_VENCENDO -> "O prazo de devolução de \"Dom Casmurro\" vence em 2 dias (10/10/2026).";
            case RENOVACAO_APROVADA -> "Seu empréstimo de \"Dom Casmurro\" foi renovado até 15/10/2026.";
            case RENOVACAO_REJEITADA -> "Sua solicitação de renovação de \"Dom Casmurro\" não foi aprovada.";
            case AVISO_ADMINISTRATIVO -> "Aviso <b>literal</b>.";
        };
        String link = switch (tipo) {
            case RESERVA_APROVADA, RESERVA_REJEITADA, RESERVA_EXPIRANDO -> "/perfil#reservas";
            case AVISO_ADMINISTRATIVO -> "/perfil";
            default -> "/perfil#emprestimos";
        };
        assertEquals(new NotificacaoResponse(50L, tipo, titulo, mensagem, link, false, AGORA, null), resposta);
        var captor = ArgumentCaptor.forClass(Notificacao.class);
        verify(repositorio).save(captor.capture());
        assertSame(destinatario, captor.getValue().getUsuario());
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 5})
    void prazoDoLembreteDistingueHojeAmanhaEOutrosDias(int dias) {
        permitirGravacao();
        var resposta = servico.notificarEmprestimoProximoDoPrazo(emprestimo(dias));
        String prazo = dias == 0 ? "vence hoje" : dias == 1 ? "vence amanhã" : "vence em 5 dias";
        assertTrue(resposta.mensagem().contains(prazo));
    }

    @Test
    void avisoTemLimitesAposTrimETituloLimitado() {
        permitirGravacao();
        var resposta = servico.notificarAvisoAdministrativo(destinatario, remetente("R".repeat(150)), "  " + "x".repeat(240) + "  ");
        assertEquals(240, resposta.mensagem().length());
        assertEquals(("Mensagem de " + "R".repeat(150)).substring(0, 120), resposta.titulo());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "  "})
    void remetenteSemNomeUsaTituloDaBiblioteca(String nome) {
        permitirGravacao();
        assertEquals("Mensagem da biblioteca", servico.notificarAvisoAdministrativo(destinatario, remetente(nome), "Aviso").titulo());
    }

    @ParameterizedTest
    @EnumSource(value = StatusReserva.class, names = {"PENDENTE", "CANCELADA"})
    void estadoIncompativelRecusaComposicaoAntesDePersistir(StatusReserva estado) {
        var reserva = mock(Reserva.class);
        when(reserva.getStatus()).thenReturn(estado);
        assertThrows(IllegalArgumentException.class, () -> servico.notificarReservaAprovada(reserva));
        assertThrows(IllegalArgumentException.class, () -> servico.notificarReservaRejeitada(reserva));
        assertThrows(IllegalArgumentException.class, () -> servico.notificarReservaProximaDeExpirar(reserva));
        verifyNoInteractions(repositorio);
    }

    @Test
    void prazoAusenteDaReservaMantemRecusaSemPersistir() {
        var reserva = reserva(StatusReserva.APROVADA);
        ReflectionTestUtils.setField(reserva, "expiraEm", null);
        assertThrows(IllegalStateException.class, () -> servico.notificarReservaAprovada(reserva));
        assertThrows(IllegalStateException.class, () -> servico.notificarReservaProximaDeExpirar(reserva));
        verifyNoInteractions(repositorio);
    }

    @ParameterizedTest
    @ValueSource(longs = {0, -1})
    void idsInvalidosNaoAcessamRepositorio(long id) {
        assertThrows(IllegalArgumentException.class, () -> servico.listarDoUsuario(id));
        assertThrows(IllegalArgumentException.class, () -> servico.contarNaoLidas(id));
        assertThrows(IllegalArgumentException.class, () -> servico.marcarTodasComoLidas(id));
        assertThrows(IllegalArgumentException.class, () -> servico.marcarComoLida(1L, id));
        assertThrows(IllegalArgumentException.class, () -> servico.excluirDoUsuario(1L, id));
        assertThrows(IllegalArgumentException.class, () -> servico.excluirTodasDoUsuario(id));
        verifyNoInteractions(repositorio);
    }

    private void permitirGravacao() {
        when(repositorio.save(any(Notificacao.class))).thenAnswer(chamada -> {
            Notificacao notificacao = chamada.getArgument(0);
            ReflectionTestUtils.setField(notificacao, "id", 50L);
            return notificacao;
        });
    }

    private Usuario remetente(String nome) {
        // Simula dados legados carregados pelo JPA, sem relaxar a validação do cadastro.
        var usuario = mock(Usuario.class);
        when(usuario.getNomeUsuario()).thenReturn(nome);
        return usuario;
    }

    private Obra obra() {
        var obra = new Obra();
        obra.setTitulo("Dom Casmurro");
        return obra;
    }

    private Reserva reserva(StatusReserva estado) {
        var biblioteca = mock(Biblioteca.class);
        var obra = obra();
        obra.associarBiblioteca(biblioteca);
        var registro = mock(RegistroAcervo.class);
        when(registro.getBiblioteca()).thenReturn(biblioteca);
        when(registro.getObraLegada()).thenReturn(obra);
        var reserva = Reserva.builder().obra(obra).registroAcervo(registro).usuario(destinatario)
                .criadoEm(AGORA.minusDays(1)).build();
        if (estado == StatusReserva.APROVADA) reserva.aprovar(AGORA, AGORA.plusDays(2));
        else if (estado == StatusReserva.REJEITADA) reserva.rejeitar(AGORA);
        return reserva;
    }

    private Emprestimo emprestimo(int dias) {
        var emprestimo = new Emprestimo();
        emprestimo.setObra(obra());
        emprestimo.setUsuario(destinatario);
        emprestimo.setDataDevolucaoPrevista(AGORA.toLocalDate().plusDays(dias));
        return emprestimo;
    }
}
