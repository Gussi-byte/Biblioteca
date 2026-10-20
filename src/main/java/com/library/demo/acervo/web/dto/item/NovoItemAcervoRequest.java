package com.library.demo.acervo.web.dto.item;

import com.library.demo.acervo.dominio.CondicaoExemplar;

/** Complementos do cadastro manual que não pertencem à entidade legada. */
public record NovoItemAcervoRequest(
        Long obraBibliograficaId,
        Long edicaoCatalogoId,
        String editora,
        String codigoTombo,
        CondicaoExemplar condicao,
        String localizacao,
        String observacoes) {

    public static NovoItemAcervoRequest compatibilidadeLegada() {
        return new NovoItemAcervoRequest(null, null, null, null, null, null, null);
    }
}
