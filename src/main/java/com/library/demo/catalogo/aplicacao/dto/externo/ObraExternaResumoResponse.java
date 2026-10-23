package com.library.demo.catalogo.aplicacao.dto.externo;

import java.util.List;

import com.library.demo.catalogo.dominio.TipoObra;

/** Obra externa reduzida aos dados aceitos pelo cadastro local. */
public record ObraExternaResumoResponse(
        String idExterno,
        String titulo,
        String subtitulo,
        List<String> autores,
        TipoObra tipo,
        Integer primeiraPublicacao,
        Integer quantidadeEdicoes,
        List<String> categoriasSugeridas,
        String identificadorCapa,
        String urlCapa,
        String urlFonte) {
}
