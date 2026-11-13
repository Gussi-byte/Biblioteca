package com.library.demo.observabilidade.dominio;

import java.time.Instant;
import java.util.List;

/** Somente metadados selecionados pelo servidor; nunca conteúdo da requisição. */
public record EventoOperacional(String id, Instant instante, NivelLog nivel, String codigo,
        String descricao, String origem, String metodo, String rota, int status,
        double duracaoMs, String traceId, List<String> pilha) {
    public EventoOperacional {
        pilha = pilha == null ? List.of() : List.copyOf(pilha);
    }
}
