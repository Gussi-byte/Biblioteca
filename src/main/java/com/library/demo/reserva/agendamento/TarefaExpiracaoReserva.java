package com.library.demo.reserva.agendamento;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.library.demo.reserva.aplicacao.ExpiracaoReservasService;

/**
 * Mantém o estado das reservas consistente mesmo quando ninguém
 * acessa a tela de perfil ou o painel administrativo.
 */
@Component
public class TarefaExpiracaoReserva {

    private final ExpiracaoReservasService expiracao;

    public TarefaExpiracaoReserva(ExpiracaoReservasService expiracao) {
        this.expiracao = expiracao;
    }

    @Scheduled(
            fixedDelayString = "${biblioteca.reserva.verificacao-expiracao-ms}",
            initialDelayString = "${biblioteca.reserva.verificacao-expiracao-ms}")
    public void expirarReservasVencidas() {
        expiracao.expirarVencidas();
    }
}
