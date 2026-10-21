package com.library.demo.catalogo.aplicacao.dto.obra;

import java.util.List;

import com.library.demo.catalogo.dominio.TipoObra;

/** Obra compartilhada apresentada na busca do cadastro manual. */
public record ObraResumoResponse(
        Long id,
        String titulo,
        String subtitulo,
        String descricao,
        TipoObra tipo,
        List<String> autores,
        List<String> categorias) {
}
