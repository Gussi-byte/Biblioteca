package com.library.demo.acervo.dto;

import com.library.demo.acervo.model.CondicaoExemplar;

/** Complementos do cadastro manual que não pertencem à entidade legada. */
public record NovoItemAcervoDTO(
        Long obraBibliograficaId,
        Long edicaoCatalogoId,
        String editora,
        String codigoTombo,
        CondicaoExemplar condicao,
        String localizacao,
        String observacoes) {

    public static NovoItemAcervoDTO compatibilidadeLegada() {
        return new NovoItemAcervoDTO(null, null, null, null, null, null, null);
    }
}
