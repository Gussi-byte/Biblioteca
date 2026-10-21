package com.library.demo.acervo.aplicacao.dto.exemplar;

import com.library.demo.acervo.dominio.CondicaoExemplar;
import com.library.demo.acervo.dominio.StatusExemplar;

/** Confirma a criação da cópia física dentro do registro solicitado. */
public record ExemplarCriacaoResponse(
        Long registroAcervoId,
        Long exemplarId,
        String codigoTombo,
        StatusExemplar status,
        CondicaoExemplar condicao) {
}
