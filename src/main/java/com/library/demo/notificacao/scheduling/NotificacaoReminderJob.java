package com.library.demo.notificacao.scheduling;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.library.demo.notificacao.service.NotificacaoReminderService;
/** Dispara periodicamente a busca de reservas e empréstimos próximos do prazo. */
@Component
public class NotificacaoReminderJob {

    private final NotificacaoReminderService reminderService;

    public NotificacaoReminderJob(
            NotificacaoReminderService reminderService) {
        this.reminderService = reminderService;
    }

    @Scheduled(fixedDelayString = "${biblioteca.notificacao.verificacao-lembretes-ms:60000}", initialDelayString = "${biblioteca.notificacao.verificacao-lembretes-ms:60000}")
    public void processarLembretes() {
        reminderService.processarLembretes();
    }
}
