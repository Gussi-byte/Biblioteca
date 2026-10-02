package com.library.demo.preferencia.dto;

import com.library.demo.preferencia.model.DestinoImagemMarca;
import com.library.demo.preferencia.model.ImagemMarca;

/** Imagem já resolvida para uma área específica da interface. */
public record ImagemAplicadaRespostaDTO(
        String url,
        String textoAlternativo,
        String efeito,
        String tamanho) {

    public static ImagemAplicadaRespostaDTO de(
            ImagemMarca imagem,
            DestinoImagemMarca destino) {
        String tamanho = imagem.tamanhoEm(destino);
        return new ImagemAplicadaRespostaDTO(
                imagem.getUrl(),
                imagem.getTextoAlternativo(),
                imagem.getEfeito(),
                tamanho == null ? "standard" : tamanho);
    }
}
