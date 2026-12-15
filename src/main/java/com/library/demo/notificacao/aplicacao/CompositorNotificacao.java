package com.library.demo.notificacao.aplicacao;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Objects;

import com.library.demo.emprestimo.dominio.Emprestimo;
import com.library.demo.emprestimo.dominio.StatusEmprestimo;
import com.library.demo.notificacao.dominio.Notificacao;
import com.library.demo.notificacao.dominio.TipoNotificacao;
import com.library.demo.reserva.dominio.Reserva;
import com.library.demo.reserva.dominio.StatusReserva;
import com.library.demo.usuario.dominio.Usuario;

/** Monta mensagens e valida seus prazos, sem persistência; o chamador mantém a transação. */
final class CompositorNotificacao {

    private static final int LIMITE_AVISO_ADMINISTRATIVO = 240;
    private static final String LINK_RESERVAS = "/perfil#reservas";
    private static final String LINK_EMPRESTIMOS = "/perfil#emprestimos";
    private static final String LINK_PERFIL = "/perfil";

    private static final DateTimeFormatter FORMATADOR_DATA_HORA = DateTimeFormatter.ofPattern(
            "dd/MM/yyyy 'às' HH:mm");

    private static final DateTimeFormatter FORMATADOR_DATA = DateTimeFormatter.ofPattern(
            "dd/MM/yyyy");

    private final Clock relogio;

    CompositorNotificacao(Clock relogio) {
        this.relogio = relogio;
    }

    Notificacao comporReservaAprovada(
            Reserva reserva) {

        exigirReservaNoStatus(
                reserva,
                StatusReserva.APROVADA,
                "Somente reservas aprovadas podem gerar esta notificação.");

        if (reserva.getExpiraEm() == null) {
            throw new IllegalStateException(
                    "A reserva aprovada não possui prazo para retirada.");
        }

        String mensagem = "Sua reserva de \""
                + reserva.getObra().getTitulo()
                + "\" foi aprovada. "
                + "Retire a obra até "
                + reserva.getExpiraEm().format(FORMATADOR_DATA_HORA)
                + ".";

        return criar(
                reserva.getUsuario(),
                TipoNotificacao.RESERVA_APROVADA,
                "Reserva aprovada",
                mensagem,
                LINK_RESERVAS);
    }

    Notificacao comporReservaRejeitada(
            Reserva reserva) {

        exigirReservaNoStatus(
                reserva,
                StatusReserva.REJEITADA,
                "Somente reservas rejeitadas podem gerar esta notificação.");

        String mensagem = "Sua solicitação de reserva para \""
                + reserva.getObra().getTitulo()
                + "\" foi rejeitada pela biblioteca.";

        return criar(
                reserva.getUsuario(),
                TipoNotificacao.RESERVA_REJEITADA,
                "Reserva rejeitada",
                mensagem,
                LINK_RESERVAS);
    }

    Notificacao comporReservaProximaDeExpirar(
            Reserva reserva) {

        exigirReservaNoStatus(
                reserva,
                StatusReserva.APROVADA,
                "Somente reservas aprovadas podem gerar aviso de expiração.");

        if (reserva.getExpiraEm() == null) {
            throw new IllegalStateException(
                    "A reserva aprovada não possui prazo para retirada.");
        }

        LocalDateTime agora = LocalDateTime.now(relogio);

        if (!reserva.getExpiraEm().isAfter(agora)) {
            throw new IllegalStateException(
                    "A reserva já atingiu o prazo de expiração.");
        }

        String mensagem = "Sua reserva de \""
                + reserva.getObra().getTitulo()
                + "\" está próxima de expirar. "
                + "Retire a obra até "
                + reserva.getExpiraEm().format(FORMATADOR_DATA_HORA)
                + ".";

        return criar(
                reserva.getUsuario(),
                TipoNotificacao.RESERVA_EXPIRANDO,
                "Reserva próxima de expirar",
                mensagem,
                LINK_RESERVAS);
    }

    Notificacao comporEmprestimoRealizado(
            Emprestimo emprestimo) {

        exigirEmprestimoAtivo(emprestimo);

        String mensagem = "O empréstimo de \""
                + emprestimo.getObra().getTitulo()
                + "\" foi registrado. "
                + "A devolução está prevista para "
                + emprestimo.getDataDevolucaoPrevista().format(FORMATADOR_DATA)
                + ".";

        return criar(
                emprestimo.getUsuario(),
                TipoNotificacao.EMPRESTIMO_REALIZADO,
                "Empréstimo registrado",
                mensagem,
                LINK_EMPRESTIMOS);
    }

    Notificacao comporEmprestimoProximoDoPrazo(
            Emprestimo emprestimo) {

        exigirEmprestimoAtivo(emprestimo);

        LocalDate hoje = LocalDate.now(relogio);
        LocalDate devolucao = emprestimo.getDataDevolucaoPrevista();
        long dias = ChronoUnit.DAYS.between(hoje, devolucao);

        if (dias < 0) {
            throw new IllegalStateException(
                    "O empréstimo informado já está em atraso.");
        }

        String descricaoPrazo = switch (Long.compare(dias, 1L)) {
            case -1 -> "vence hoje";
            case 0 -> "vence amanhã";
            default -> "vence em " + dias + " dias";
        };

        String mensagem = "O prazo de devolução de \""
                + emprestimo.getObra().getTitulo()
                + "\" "
                + descricaoPrazo
                + " ("
                + devolucao.format(FORMATADOR_DATA)
                + ").";

        return criar(
                emprestimo.getUsuario(),
                TipoNotificacao.EMPRESTIMO_VENCENDO,
                "Prazo de devolução próximo",
                mensagem,
                LINK_EMPRESTIMOS);
    }

    Notificacao comporRenovacaoAprovada(Emprestimo emprestimo, LocalDate novaData) {
        Objects.requireNonNull(
                emprestimo,
                "O empréstimo da notificação é obrigatório.");
        Objects.requireNonNull(
                novaData,
                "A nova data da renovação é obrigatória.");

        return criar(emprestimo.getUsuario(), TipoNotificacao.RENOVACAO_APROVADA,
                "Renovação aprovada", "Seu empréstimo de \"" + emprestimo.getObra().getTitulo()
                        + "\" foi renovado até " + novaData.format(FORMATADOR_DATA) + ".",
                LINK_EMPRESTIMOS);
    }

    Notificacao comporRenovacaoRejeitada(Emprestimo emprestimo) {
        Objects.requireNonNull(
                emprestimo,
                "O empréstimo da notificação é obrigatório.");

        return criar(emprestimo.getUsuario(), TipoNotificacao.RENOVACAO_REJEITADA,
                "Renovação rejeitada", "Sua solicitação de renovação de \""
                        + emprestimo.getObra().getTitulo() + "\" não foi aprovada.",
                LINK_EMPRESTIMOS);
    }

    Notificacao comporAvisoAdministrativo(
            Usuario destinatario,
            Usuario remetente,
            String mensagem) {
        Objects.requireNonNull(
                destinatario,
                "O destinatário da mensagem é obrigatório.");
        Objects.requireNonNull(
                remetente,
                "O remetente da mensagem é obrigatório.");

        String texto = mensagem == null ? "" : mensagem.trim();
        if (texto.isBlank()) {
            throw new IllegalArgumentException(
                    "Escreva uma mensagem antes de enviar.");
        }
        if (texto.length() > LIMITE_AVISO_ADMINISTRATIVO) {
            throw new IllegalArgumentException(
                    "A mensagem deve ter no máximo 240 caracteres.");
        }

        String nomeRemetente = remetente.getNomeUsuario();
        String titulo = nomeRemetente == null || nomeRemetente.isBlank()
                ? "Mensagem da biblioteca"
                : "Mensagem de " + nomeRemetente.trim();
        if (titulo.length() > 120) {
            titulo = titulo.substring(0, 120);
        }

        return criar(
                destinatario,
                TipoNotificacao.AVISO_ADMINISTRATIVO,
                titulo,
                texto,
                LINK_PERFIL);
    }

    private Notificacao criar(
            Usuario usuario,
            TipoNotificacao tipo,
            String titulo,
            String mensagem,
            String link) {

        Notificacao notificacao = Notificacao.construtor()
                .usuario(usuario)
                .tipo(tipo)
                .titulo(titulo)
                .mensagem(mensagem)
                .link(link)
                .criadoEm(LocalDateTime.now(relogio))
                .construir();

        return notificacao;
    }

    private void exigirReservaNoStatus(
            Reserva reserva,
            StatusReserva statusEsperado,
            String mensagem) {

        Objects.requireNonNull(
                reserva,
                "A reserva da notificação é obrigatória.");

        if (reserva.getStatus() != statusEsperado) {
            throw new IllegalArgumentException(mensagem);
        }
    }

    private void exigirEmprestimoAtivo(
            Emprestimo emprestimo) {

        Objects.requireNonNull(
                emprestimo,
                "O empréstimo da notificação é obrigatório.");

        if (emprestimo.getStatus() != StatusEmprestimo.ATIVO) {
            throw new IllegalArgumentException(
                    "Somente empréstimos ativos podem gerar esta notificação.");
        }

        if (emprestimo.getDataDevolucaoPrevista() == null) {
            throw new IllegalStateException(
                    "O empréstimo não possui previsão de devolução.");
        }
    }

}
