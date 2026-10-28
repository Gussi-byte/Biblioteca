package com.library.demo.acervo.aplicacao.dto.item;

import com.library.demo.acervo.dominio.CondicaoExemplar;

/** Complementos do cadastro manual que não pertencem à entidade legada. */
public record ItemAcervoCriacaoRequest(
        Long obraBibliograficaId,
        Long edicaoCatalogoId,
        String editora,
        String codigoTombo,
        CondicaoExemplar condicao,
        String localizacao,
        String observacoes) {

    public static ItemAcervoCriacaoRequest compatibilidadeLegada() {
        return new ItemAcervoCriacaoRequest(null, null, null, null, null, null, null);
    }
}
