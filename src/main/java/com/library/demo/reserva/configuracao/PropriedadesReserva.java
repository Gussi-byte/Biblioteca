package com.library.demo.reserva.configuracao;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/** Configuração do prazo concedido após a aprovação de uma reserva. */
@Component
@ConfigurationProperties(prefix = "biblioteca.reserva")
public class PropriedadesReserva {

    private int prazoDias = 3;
    private long verificacaoExpiracaoMs = 60_000;

    public int getPrazoDias() {
        return prazoDias;
    }

    public void setPrazoDias(int prazoDias) {
        if (prazoDias <= 0) {
            throw new IllegalArgumentException(
                    "biblioteca.reserva.prazo-dias deve ser maior que zero.");
        }

        this.prazoDias = prazoDias;
    }

    public long getVerificacaoExpiracaoMs() {
        return verificacaoExpiracaoMs;
    }

    public void setVerificacaoExpiracaoMs(long verificacaoExpiracaoMs) {
        if (verificacaoExpiracaoMs <= 0) {
            throw new IllegalArgumentException(
                    "biblioteca.reserva.verificacao-expiracao-ms deve ser maior que zero.");
        }
        this.verificacaoExpiracaoMs = verificacaoExpiracaoMs;
    }
}
