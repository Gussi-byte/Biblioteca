package com.library.demo.reserva.scheduling;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.library.demo.reserva.service.ReservaService;

/**
 * Mantém o estado das reservas consistente mesmo quando ninguém
 * acessa a tela de perfil ou o painel administrativo.
 */
@Component
public class ReservaExpirationJob {

    private final ReservaService reservaService;

    public ReservaExpirationJob(ReservaService reservaService) {
        this.reservaService = reservaService;
    }

    @Scheduled(fixedDelayString = "${biblioteca.reserva.verificacao-expiracao-ms:60000}", initialDelayString = "${biblioteca.reserva.verificacao-expiracao-ms:60000}")
    public void expirarReservasVencidas() {
        reservaService.expirarVencidas();
    }
}
