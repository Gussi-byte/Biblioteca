package com.library.demo.acervo.dto;

import com.library.demo.acervo.model.CondicaoExemplar;
import com.library.demo.acervo.model.StatusExemplar;

/** Confirma a criação da cópia física dentro do registro solicitado. */
public record ExemplarCriadoDTO(
        Long registroAcervoId,
        Long exemplarId,
        String codigoTombo,
        StatusExemplar status,
        CondicaoExemplar condicao) {
}
