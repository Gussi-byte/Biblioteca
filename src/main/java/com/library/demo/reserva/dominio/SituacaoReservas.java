package com.library.demo.reserva.dominio;

import java.util.Arrays;
import java.util.List;

/** Grupos fechados de estados para as leituras paginadas do titular. */
public enum SituacaoReservas {
    TODAS, ATIVAS, ENCERRADAS;

    public List<StatusReserva> estados() {
        return Arrays.stream(StatusReserva.values())
                .filter(status -> this == TODAS || (this == ATIVAS ? status.bloqueiaObra() : status.encerraReserva()))
                .toList();
    }
}
