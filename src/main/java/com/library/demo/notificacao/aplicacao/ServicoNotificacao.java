package com.library.demo.notificacao.aplicacao;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.library.demo.emprestimo.dominio.Emprestimo;
import com.library.demo.notificacao.aplicacao.dto.NotificacaoResponse;
import com.library.demo.notificacao.dominio.Notificacao;
import com.library.demo.notificacao.persistencia.RepositorioNotificacao;
import com.library.demo.reserva.dominio.Reserva;
import com.library.demo.usuario.dominio.Usuario;

/**
 * Persiste as mensagens preparadas pelo compositor e oferece as operações
 * da caixa pessoal, preservando a transação de cada caso de uso.
 */
@Service
public class ServicoNotificacao {

        private final RepositorioNotificacao repositorioNotificacao;
        private final Clock relogio;
        private final CompositorNotificacao compositor;

        public ServicoNotificacao(
                        RepositorioNotificacao repositorioNotificacao,
                        Clock relogio) {
                this.repositorioNotificacao = repositorioNotificacao;
                this.relogio = relogio;
                this.compositor = new CompositorNotificacao(relogio);
        }

        /** Registra a aprovação e informa ao leitor a data-limite de retirada. */
        @Transactional
        public NotificacaoResponse notificarReservaAprovada(
                        Reserva reserva) {
                return persistir(compositor.comporReservaAprovada(reserva));
        }

        @Transactional
        public NotificacaoResponse notificarReservaRejeitada(
                        Reserva reserva) {
                return persistir(compositor.comporReservaRejeitada(reserva));
        }

        /** Avisa que a janela de retirada está próxima do fim. */
        @Transactional
        public NotificacaoResponse notificarReservaProximaDeExpirar(
                        Reserva reserva) {
                return persistir(compositor.comporReservaProximaDeExpirar(reserva));
        }

        /** Confirma o empréstimo e apresenta seu prazo de devolução. */
        @Transactional
        public NotificacaoResponse notificarEmprestimoRealizado(
                        Emprestimo emprestimo) {
                return persistir(compositor.comporEmprestimoRealizado(emprestimo));
        }

        /** Gera lembrete com texto ajustado à quantidade de dias restante. */
        @Transactional
        public NotificacaoResponse notificarEmprestimoProximoDoPrazo(
                        Emprestimo emprestimo) {
                return persistir(compositor.comporEmprestimoProximoDoPrazo(emprestimo));
        }

        @Transactional
        public NotificacaoResponse notificarRenovacaoAprovada(Emprestimo emprestimo, LocalDate novaData) {
                return persistir(compositor.comporRenovacaoAprovada(emprestimo, novaData));
        }

        @Transactional
        public NotificacaoResponse notificarRenovacaoRejeitada(Emprestimo emprestimo) {
                return persistir(compositor.comporRenovacaoRejeitada(emprestimo));
        }

        /** Registra uma mensagem curta enviada pela equipe da biblioteca. */
        @Transactional
        public NotificacaoResponse notificarAvisoAdministrativo(
                        Usuario destinatario,
                        Usuario remetente,
                        String mensagem) {
                return persistir(compositor.comporAvisoAdministrativo(destinatario, remetente, mensagem));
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

        private NotificacaoResponse persistir(Notificacao notificacao) {
                return paraResposta(repositorioNotificacao.save(notificacao));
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
