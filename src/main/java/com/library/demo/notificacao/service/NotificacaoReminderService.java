package com.library.demo.notificacao.service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.library.demo.notificacao.config.NotificacaoProperties;
import com.library.demo.emprestimo.model.Emprestimo;
import com.library.demo.reserva.model.Reserva;
import com.library.demo.emprestimo.model.StatusEmprestimo;
import com.library.demo.reserva.model.StatusReserva;
import com.library.demo.emprestimo.repository.EmprestimoRepository;
import com.library.demo.reserva.repository.ReservaRepository;

/**
 * Seleciona itens dentro das janelas configuradas e envia cada lembrete uma
 * única vez, registrando o instante do aviso na própria entidade.
 */
@Service
public class NotificacaoReminderService {

        private final ReservaRepository reservaRepository;
        private final EmprestimoRepository emprestimoRepository;
        private final NotificacaoService notificacaoService;
        private final NotificacaoProperties properties;
        private final Clock clock;

        public NotificacaoReminderService(
                        ReservaRepository reservaRepository,
                        EmprestimoRepository emprestimoRepository,
                        NotificacaoService notificacaoService,
                        NotificacaoProperties properties,
                        Clock clock) {
                this.reservaRepository = reservaRepository;
                this.emprestimoRepository = emprestimoRepository;
                this.notificacaoService = notificacaoService;
                this.properties = properties;
                this.clock = clock;
        }

        /** Processa em uma transação os dois tipos de lembrete e retorna totais. */
        @Transactional
        public Resultado processarLembretes() {

                LocalDateTime agora = LocalDateTime.now(clock);
                LocalDate hoje = LocalDate.now(clock);

                int reservasAvisadas = avisarReservasProximasDeExpirar(agora);
                int emprestimosAvisados = avisarEmprestimosProximosDoPrazo(agora, hoje);

                return new Resultado(
                                reservasAvisadas,
                                emprestimosAvisados);
        }

        private int avisarReservasProximasDeExpirar(
                        LocalDateTime agora) {

                LocalDateTime limite = agora.plusHours(
                                properties.getReservaAvisoHoras());

                List<Reserva> reservas = reservaRepository
                                .findByStatusAndExpiraEmAfterAndExpiraEmLessThanEqualAndAvisoExpiracaoEnviadoEmIsNull(
                                                StatusReserva.APROVADA,
                                                agora,
                                                limite);

                for (Reserva reserva : reservas) {
                        // O marcador salvo junto com a reserva impede reenvio no próximo job.
                        notificacaoService.notificarReservaProximaDeExpirar(reserva);
                        reserva.registrarAvisoExpiracao(agora);
                        reservaRepository.save(reserva);
                }

                return reservas.size();
        }

        private int avisarEmprestimosProximosDoPrazo(
                        LocalDateTime agora,
                        LocalDate hoje) {

                LocalDate limite = hoje.plusDays(
                                properties.getEmprestimoAvisoDias());

                List<Emprestimo> emprestimos = emprestimoRepository
                                .findByStatusAndDataDevolucaoPrevistaBetweenAndAvisoDevolucaoEnviadoEmIsNull(
                                                StatusEmprestimo.ATIVO,
                                                hoje,
                                                limite);

                for (Emprestimo emprestimo : emprestimos) {
                        // Notificação e marcador são confirmados na mesma transação.
                        notificacaoService.notificarEmprestimoProximoDoPrazo(emprestimo);
                        emprestimo.registrarAvisoDevolucao(agora);
                        emprestimoRepository.save(emprestimo);
                }

                return emprestimos.size();
        }

        public record Resultado(
                        int reservasAvisadas,
                        int emprestimosAvisados) {
        }
}
