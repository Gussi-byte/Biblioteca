package com.library.demo.preferencia.aplicacao.dto;

import java.util.List;

import com.library.demo.preferencia.dominio.DestinoImagemMarca;
import com.library.demo.preferencia.dominio.ImagemMarca;

/** Galeria persistida e imagens resolvidas para cada área da interface. */
public record IdentidadeVisualResponse(
        List<ImagemMarcaResponse> imagens,
        ImagemAplicadaResponse cabecalhoPublico,
        ImagemAplicadaResponse menuAdministrativo,
        ImagemAplicadaResponse paginasAcesso,
        ImagemAplicadaResponse rodapePublico) {

    public static IdentidadeVisualResponse de(List<ImagemMarca> imagens) {
        ImagemMarca generica = imagens.stream()
                .filter(imagem -> "generica".equals(imagem.getId()))
                .findFirst()
                .orElseGet(ImagemMarca::logoGenericaPadrao);

        return new IdentidadeVisualResponse(
                imagens.stream().map(ImagemMarcaResponse::de).toList(),
                aplicadaEm(imagens, DestinoImagemMarca.CABECALHO_PUBLICO, generica),
                aplicadaEm(imagens, DestinoImagemMarca.MENU_ADMINISTRATIVO, generica),
                aplicadaEm(imagens, DestinoImagemMarca.PAGINAS_ACESSO, generica),
                aplicadaEm(imagens, DestinoImagemMarca.RODAPE_PUBLICO, generica));
    }

    private static ImagemAplicadaResponse aplicadaEm(
            List<ImagemMarca> imagens,
            DestinoImagemMarca destino,
            ImagemMarca fallback) {
        ImagemMarca aplicada = imagens.stream()
                .filter(imagem -> imagem.tamanhoEm(destino) != null)
                .findFirst()
                .orElse(fallback);
        return ImagemAplicadaResponse.de(aplicada, destino);
    }
}
