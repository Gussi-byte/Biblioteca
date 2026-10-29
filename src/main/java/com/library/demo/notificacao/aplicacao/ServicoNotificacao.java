package com.library.demo.notificacao.aplicacao;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Objects;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.library.demo.emprestimo.dominio.Emprestimo;
import com.library.demo.emprestimo.dominio.StatusEmprestimo;
import com.library.demo.notificacao.aplicacao.dto.NotificacaoResponse;
import com.library.demo.notificacao.dominio.Notificacao;
import com.library.demo.notificacao.dominio.TipoNotificacao;
import com.library.demo.notificacao.persistencia.RepositorioNotificacao;
import com.library.demo.reserva.dominio.Reserva;
import com.library.demo.reserva.dominio.StatusReserva;
import com.library.demo.usuario.dominio.Usuario;

/**
 * Constrói as mensagens originadas pelos eventos de reserva, empréstimo e
 * renovação e oferece as operações da caixa pessoal de notificações.
 */
@Service
public class ServicoNotificacao {

        private static final int LIMITE_AVISO_ADMINISTRATIVO = 240;
        private static final String LINK_RESERVAS = "/perfil#reservas";
        private static final String LINK_EMPRESTIMOS = "/perfil#emprestimos";
        private static final String LINK_PERFIL = "/perfil";

        private static final DateTimeFormatter FORMATADOR_DATA_HORA = DateTimeFormatter.ofPattern(
                        "dd/MM/yyyy 'às' HH:mm");

        private static final DateTimeFormatter FORMATADOR_DATA = DateTimeFormatter.ofPattern(
                        "dd/MM/yyyy");

        private final RepositorioNotificacao repositorioNotificacao;
        private final Clock relogio;

        public ServicoNotificacao(
                        RepositorioNotificacao repositorioNotificacao,
                        Clock relogio) {
                this.repositorioNotificacao = repositorioNotificacao;
                this.relogio = relogio;
        }

        /** Registra a aprovação e informa ao leitor a data-limite de retirada. */
        @Transactional
        public NotificacaoResponse notificarReservaAprovada(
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

        @Transactional
        public NotificacaoResponse notificarReservaRejeitada(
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

        /** Avisa que a janela de retirada está próxima do fim. */
        @Transactional
        public NotificacaoResponse notificarReservaProximaDeExpirar(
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

        /** Confirma o empréstimo e apresenta seu prazo de devolução. */
        @Transactional
        public NotificacaoResponse notificarEmprestimoRealizado(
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

        /** Gera lembrete com texto ajustado à quantidade de dias restante. */
        @Transactional
        public NotificacaoResponse notificarEmprestimoProximoDoPrazo(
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

        @Transactional
        public NotificacaoResponse notificarRenovacaoAprovada(Emprestimo emprestimo, LocalDate novaData) {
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

        @Transactional
        public NotificacaoResponse notificarRenovacaoRejeitada(Emprestimo emprestimo) {
                Objects.requireNonNull(
                                emprestimo,
                                "O empréstimo da notificação é obrigatório.");

                return criar(emprestimo.getUsuario(), TipoNotificacao.RENOVACAO_REJEITADA,
                                "Renovação rejeitada", "Sua solicitação de renovação de \""
                                                + emprestimo.getObra().getTitulo() + "\" não foi aprovada.",
                                LINK_EMPRESTIMOS);
        }

        /** Registra uma mensagem curta enviada pela equipe da biblioteca. */
        @Transactional
        public NotificacaoResponse notificarAvisoAdministrativo(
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

        /** Retorna as vinte mensagens mais recentes da caixa do usuário. */
        @Transactional(readOnly = true)
        public List<NotificacaoResponse> listarDoUsuario(
                        Long usuarioId) {

                validarId(
                                usuarioId,
                                "Usuário inválido.");

                return repositorioNotificacao
                                .findTop20ByUsuarioIdOrderByCriadoEmDesc(
                                                usuarioId)
                                .stream()
                                .map(this::paraResposta)
                                .toList();
        }

        @Transactional(readOnly = true)
        public long contarNaoLidas(
                        Long usuarioId) {

                validarId(
                                usuarioId,
                                "Usuário inválido.");

                return repositorioNotificacao
                                .countByUsuarioIdAndLidaFalse(
                                                usuarioId);
        }

        /** Marca somente uma notificação pertencente ao usuário informado. */
        @Transactional
        public NotificacaoResponse marcarComoLida(
                        Long notificacaoId,
                        Long usuarioId) {

                validarId(
                                notificacaoId,
                                "Notificação inválida.");

                validarId(
                                usuarioId,
                                "Usuário inválido.");

                Notificacao notificacao = repositorioNotificacao
                                .findByIdAndUsuarioId(
                                                notificacaoId,
                                                usuarioId)
                                .orElseThrow(
                                                () -> new IllegalArgumentException(
                                                                "Notificação não encontrada para o usuário autenticado."));

                notificacao.marcarComoLida(
                                LocalDateTime.now(relogio));

                return paraResposta(
                                repositorioNotificacao.save(notificacao));
        }

        /** Usa um único instante para marcar toda a caixa não lida. */
        @Transactional
        public int marcarTodasComoLidas(
                        Long usuarioId) {

                validarId(
                                usuarioId,
                                "Usuário inválido.");

                List<Notificacao> notificacoes = repositorioNotificacao
                                .findByUsuarioIdAndLidaFalseOrderByCriadoEmDesc(
                                                usuarioId);

                if (notificacoes.isEmpty()) {
                        return 0;
                }

                LocalDateTime agora = LocalDateTime.now(relogio);

                notificacoes.forEach(
                                notificacao -> notificacao.marcarComoLida(agora));

                repositorioNotificacao.saveAll(
                                notificacoes);

                return notificacoes.size();
        }

        @Transactional
        public void excluirDoUsuario(
                        Long notificacaoId,
                        Long usuarioId) {

                validarId(
                                notificacaoId,
                                "Notificação inválida.");

                validarId(
                                usuarioId,
                                "Usuário inválido.");

                Notificacao notificacao = repositorioNotificacao
                                .findByIdAndUsuarioId(
                                                notificacaoId,
                                                usuarioId)
                                .orElseThrow(
                                                () -> new IllegalArgumentException(
                                                                "Notificação não encontrada para o usuário autenticado."));

                repositorioNotificacao.delete(notificacao);
        }

        /** Remove a caixa pessoal antes da exclusão segura de uma conta. */
        @Transactional
        public void excluirTodasDoUsuario(Long usuarioId) {
                validarId(usuarioId, "Usuário inválido.");
                repositorioNotificacao.deleteByUsuarioId(usuarioId);
        }

        private NotificacaoResponse criar(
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

                return paraResposta(
                                repositorioNotificacao.save(notificacao));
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

        private NotificacaoResponse paraResposta(
                        Notificacao notificacao) {

                return new NotificacaoResponse(
                                notificacao.getId(),
                                notificacao.getTipo(),
                                notificacao.getTitulo(),
                                notificacao.getMensagem(),
                                notificacao.getLink(),
                                Boolean.TRUE.equals(
                                                notificacao.getLida()),
                                notificacao.getCriadoEm(),
                                notificacao.getLidaEm());
        }

        private void validarId(
                        Long id,
                        String mensagem) {

                if (id == null || id <= 0) {
                        throw new IllegalArgumentException(
                                        mensagem);
                }
        }
}
