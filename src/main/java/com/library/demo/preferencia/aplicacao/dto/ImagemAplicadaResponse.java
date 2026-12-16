package com.library.demo.preferencia.aplicacao.dto;

import com.library.demo.preferencia.dominio.DestinoImagemMarca;
import com.library.demo.preferencia.dominio.ImagemMarca;

/** Imagem já resolvida para uma área específica da interface. */
public record ImagemAplicadaResponse(
        String url,
        String textoAlternativo,
        String efeito,
        String tamanho) {

    public static ImagemAplicadaResponse de(
            ImagemMarca imagem,
            DestinoImagemMarca destino) {
        return de(imagem, destino, imagem.getUrl());
    }

    static ImagemAplicadaResponse de(ImagemMarca imagem, DestinoImagemMarca destino, String url) {
        String tamanho = imagem.tamanhoEm(destino);
        return new ImagemAplicadaResponse(
                url,
                "/img/placeholder.png".equals(url) ? "Biblioteca sem imagem cadastrada" : imagem.getTextoAlternativo(),
                imagem.getEfeito(),
                tamanho == null ? "standard" : tamanho);
    }
}
