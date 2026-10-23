package com.library.demo.catalogo.aplicacao.dto.externo;

import java.util.List;

import com.library.demo.catalogo.dominio.TipoObra;

/** Detalhes confirmados da obra externa selecionada para importacao. */
public record ObraExternaDetalheResponse(
        String idExterno,
        String titulo,
        String subtitulo,
        String descricao,
        TipoObra tipo,
        Integer primeiraPublicacao,
        List<String> categoriasSugeridas,
        String identificadorCapa,
        String urlCapa,
        String urlFonte) {
}
