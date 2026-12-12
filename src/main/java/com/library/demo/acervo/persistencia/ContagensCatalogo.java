package com.library.demo.acervo.persistencia;

import java.util.List;
import java.util.Map;

/** Agregados da consulta, sem dependência do contrato HTTP. */
public record ContagensCatalogo(Map<String, Long> tipos, Map<String, Long> periodos,
        List<Categoria> categorias, int pagina, int tamanho, long totalCategorias, boolean haMais) {
    public record Categoria(String nome, long quantidade) { }
}
