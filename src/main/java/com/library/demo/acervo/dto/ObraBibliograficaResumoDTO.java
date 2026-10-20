package com.library.demo.acervo.dto;

import java.util.List;

import com.library.demo.acervo.model.TipoObra;

/** Obra compartilhada apresentada na busca do cadastro manual. */
public record ObraBibliograficaResumoDTO(
        Long id,
        String titulo,
        String subtitulo,
        String descricao,
        TipoObra tipo,
        List<String> autores,
        List<String> categorias) {
}
