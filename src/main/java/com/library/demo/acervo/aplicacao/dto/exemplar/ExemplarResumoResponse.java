package com.library.demo.acervo.aplicacao.dto.exemplar;

import com.library.demo.acervo.dominio.CondicaoExemplar;
import com.library.demo.acervo.dominio.StatusExemplar;

/** Dados físicos expostos na consulta administrativa do registro de acervo. */
public record ExemplarResumoResponse(
        Long id,
        String codigoTombo,
        StatusExemplar status,
        CondicaoExemplar condicao,
        String localizacao,
        String observacoes) {
}
