package com.library.demo.acervo.aplicacao.dto.item;

import com.library.demo.acervo.dominio.CondicaoExemplar;

/** Dados locais do primeiro exemplar exibido durante a transição do acervo. */
public record ComplementoItemAcervoResponse(
        Long registroAcervoId,
        Long exemplarId,
        String codigoTombo,
        CondicaoExemplar condicao,
        String localizacao,
        String observacoes) {

    public static ComplementoItemAcervoResponse vazio() {
        return new ComplementoItemAcervoResponse(null, null, null, null, null, null);
    }
}
