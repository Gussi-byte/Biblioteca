package com.library.demo.emprestimo.configuracao;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/** Configuração do prazo acrescentado ao aprovar uma renovação. */
@Component
@ConfigurationProperties(prefix = "biblioteca.renovacao")
public class PropriedadesRenovacao {

    private int prazoDias = 7;

    public int getPrazoDias() {
        return prazoDias;
    }

    public void setPrazoDias(int prazoDias) {
        if (prazoDias < 1) {
            throw new IllegalArgumentException(
                    "biblioteca.renovacao.prazo-dias deve ser maior que zero.");
        }

        this.prazoDias = prazoDias;
    }
}
