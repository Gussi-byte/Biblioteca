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
 * Seleciona itens dentro das janelas configuradas e envia cada lembrete uma
 * única vez, registrando o instante do aviso na própria entidade.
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

        /** Processa em uma transação os dois tipos de lembrete e retorna totais. */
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
                                .findByStatusAndExpiraEmAfterAndExpiraEmLessThanEqualAndAvisoExpiracaoEnviadoEmIsNull(
                                                StatusReserva.APROVADA,
                                                agora,
                                                limite);

                for (Reserva reserva : reservas) {
                        // O marcador salvo junto com a reserva impede reenvio no próximo job.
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
                                .findByStatusAndDataDevolucaoPrevistaBetweenAndAvisoDevolucaoEnviadoEmIsNull(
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
