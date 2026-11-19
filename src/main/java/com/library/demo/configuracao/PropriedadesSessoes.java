package com.library.demo.configuracao;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/** Limite de autenticações simultâneas por conta na instância atual. */
@Component
@ConfigurationProperties(prefix = "biblioteca.seguranca.sessoes")
public class PropriedadesSessoes {
    private int maximoPorConta = 3;

    public int getMaximoPorConta() {
        return maximoPorConta;
    }

    public void setMaximoPorConta(int maximoPorConta) {
        if (maximoPorConta < 1 || maximoPorConta > 10) {
            throw new IllegalArgumentException("O limite de sessões deve estar entre 1 e 10.");
        }
        this.maximoPorConta = maximoPorConta;
    }
}
