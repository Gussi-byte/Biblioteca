package com.library.demo.acervo.aplicacao.dto.item;

import java.util.List;

/** Resumo público da disponibilidade física de uma obra na biblioteca ativa. */
public record DisponibilidadeObraResponse(
        int totalExemplares,
        int exemplaresDisponiveis,
        boolean podeReservar,
        List<String> localizacoes) {

    public DisponibilidadeObraResponse {
        localizacoes = localizacoes == null ? List.of() : List.copyOf(localizacoes);
    }
}
