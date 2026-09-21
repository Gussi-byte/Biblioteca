package com.library.demo.service;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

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
