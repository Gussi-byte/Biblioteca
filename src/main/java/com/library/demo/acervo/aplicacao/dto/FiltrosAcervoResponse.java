package com.library.demo.acervo.aplicacao.dto;

import java.util.List;
import java.util.Map;

/** Contagens globais da instituição, com categorias paginadas separadamente. */
public record FiltrosAcervoResponse(Map<String, Long> tipos, Map<String, Long> periodos,
        List<Categoria> categorias, int pagina, int tamanho, long totalCategorias, boolean haMais) {
    public record Categoria(String nome, long quantidade) { }
}
