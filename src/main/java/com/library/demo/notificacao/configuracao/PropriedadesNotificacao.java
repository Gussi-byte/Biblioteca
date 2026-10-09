package com.library.demo.notificacao.configuracao;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/** Define com quanta antecedência os lembretes automáticos são enviados. */
@Component
@ConfigurationProperties(prefix = "biblioteca.notificacao")
public class PropriedadesNotificacao {

    private int reservaAvisoHoras = 24;
    private int emprestimoAvisoDias = 2;

    public int getReservaAvisoHoras() {
        return reservaAvisoHoras;
    }

    public void setReservaAvisoHoras(int reservaAvisoHoras) {
        if (reservaAvisoHoras < 1) {
            throw new IllegalArgumentException(
                    "biblioteca.notificacao.reserva-aviso-horas deve ser maior que zero.");
        }

        this.reservaAvisoHoras = reservaAvisoHoras;
    }

    public int getEmprestimoAvisoDias() {
        return emprestimoAvisoDias;
    }

    public void setEmprestimoAvisoDias(int emprestimoAvisoDias) {
        if (emprestimoAvisoDias < 1) {
            throw new IllegalArgumentException(
                    "biblioteca.notificacao.emprestimo-aviso-dias deve ser maior que zero.");
        }

        this.emprestimoAvisoDias = emprestimoAvisoDias;
    }
}
