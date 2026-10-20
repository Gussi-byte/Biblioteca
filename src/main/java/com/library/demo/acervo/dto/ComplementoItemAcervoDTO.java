package com.library.demo.acervo.dto;

import com.library.demo.acervo.model.CondicaoExemplar;

/** Dados locais do primeiro exemplar exibido durante a transição do acervo. */
public record ComplementoItemAcervoDTO(
        Long registroAcervoId,
        Long exemplarId,
        String codigoTombo,
        CondicaoExemplar condicao,
        String localizacao,
        String observacoes) {

    public static ComplementoItemAcervoDTO vazio() {
        return new ComplementoItemAcervoDTO(null, null, null, null, null, null);
    }
}
