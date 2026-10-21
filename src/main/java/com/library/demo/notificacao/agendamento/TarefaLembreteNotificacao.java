package com.library.demo.notificacao.agendamento;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.library.demo.notificacao.aplicacao.ServicoLembreteNotificacao;
/** Dispara periodicamente a busca de reservas e empréstimos próximos do prazo. */
@Component
public class TarefaLembreteNotificacao {

    private final ServicoLembreteNotificacao servicoLembretes;

    public TarefaLembreteNotificacao(
            ServicoLembreteNotificacao servicoLembretes) {
        this.servicoLembretes = servicoLembretes;
    }

    @Scheduled(
            fixedDelayString = "${biblioteca.notificacao.verificacao-lembretes-ms}",
            initialDelayString = "${biblioteca.notificacao.verificacao-lembretes-ms}")
    public void processarLembretes() {
        servicoLembretes.processarLembretes();
    }
}
