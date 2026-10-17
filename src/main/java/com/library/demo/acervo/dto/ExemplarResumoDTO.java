package com.library.demo.acervo.dto;

import com.library.demo.acervo.model.CondicaoExemplar;
import com.library.demo.acervo.model.StatusExemplar;

/** Dados físicos expostos na consulta administrativa do registro de acervo. */
public record ExemplarResumoDTO(
        Long id,
        String codigoTombo,
        StatusExemplar status,
        CondicaoExemplar condicao,
        String localizacao,
        String observacoes) {
}
