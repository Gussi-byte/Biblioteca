package com.library.demo.notificacao.aplicacao;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.library.demo.notificacao.configuracao.PropriedadesNotificacao;
import com.library.demo.emprestimo.dominio.Emprestimo;
import com.library.demo.reserva.dominio.Reserva;
import com.library.demo.emprestimo.dominio.StatusEmprestimo;
import com.library.demo.reserva.dominio.StatusReserva;
import com.library.demo.emprestimo.persistencia.EmprestimoRepository;
import com.library.demo.reserva.persistencia.ReservaRepository;

/**
 * Seleciona lotes dentro das janelas configuradas e registra o instante do aviso
 * na própria entidade, evitando reenvio nos ciclos sequenciais seguintes.
 */
@Service
public class ServicoLembreteNotificacao {

        private final ReservaRepository reservaRepository;
        private final EmprestimoRepository emprestimoRepository;
        private final ServicoNotificacao servicoNotificacao;
        private final PropriedadesNotificacao propriedades;
        private final Clock relogio;

        public ServicoLembreteNotificacao(
                        ReservaRepository reservaRepository,
                        EmprestimoRepository emprestimoRepository,
                        ServicoNotificacao servicoNotificacao,
                        PropriedadesNotificacao propriedades,
                        Clock relogio) {
                this.reservaRepository = reservaRepository;
                this.emprestimoRepository = emprestimoRepository;
                this.servicoNotificacao = servicoNotificacao;
                this.propriedades = propriedades;
                this.relogio = relogio;
        }

        /** Limita a transação a 100 reservas e 100 empréstimos; pendentes ficam para o próximo ciclo. */
        @Transactional
        public Resultado processarLembretes() {

                LocalDateTime agora = LocalDateTime.now(relogio);
                LocalDate hoje = LocalDate.now(relogio);

                int reservasAvisadas = avisarReservasProximasDeExpirar(agora);
                int emprestimosAvisados = avisarEmprestimosProximosDoPrazo(agora, hoje);

                return new Resultado(
                                reservasAvisadas,
                                emprestimosAvisados);
        }

        private int avisarReservasProximasDeExpirar(
                        LocalDateTime agora) {

                LocalDateTime limite = agora.plusHours(
                                propriedades.getReservaAvisoHoras());

                List<Reserva> reservas = reservaRepository
                                .findTop100ByStatusAndExpiraEmAfterAndExpiraEmLessThanEqualAndAvisoExpiracaoEnviadoEmIsNullOrderByExpiraEmAscIdAsc(
                                                StatusReserva.APROVADA,
                                                agora,
                                                limite);

                for (Reserva reserva : reservas) {
                        // Sem offset: o marcador retira os avisados da próxima seleção, sem pular itens.
                        servicoNotificacao.notificarReservaProximaDeExpirar(reserva);
                        reserva.registrarAvisoExpiracao(agora);
                        reservaRepository.save(reserva);
                }

                return reservas.size();
        }

        private int avisarEmprestimosProximosDoPrazo(
                        LocalDateTime agora,
                        LocalDate hoje) {

                LocalDate limite = hoje.plusDays(
                                propriedades.getEmprestimoAvisoDias());

                List<Emprestimo> emprestimos = emprestimoRepository
                                .findTop100ByStatusAndDataDevolucaoPrevistaBetweenAndAvisoDevolucaoEnviadoEmIsNullOrderByDataDevolucaoPrevistaAscIdAsc(
                                                StatusEmprestimo.ATIVO,
                                                hoje,
                                                limite);

                for (Emprestimo emprestimo : emprestimos) {
                        // Notificação e marcador são confirmados na mesma transação.
                        servicoNotificacao.notificarEmprestimoProximoDoPrazo(emprestimo);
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
