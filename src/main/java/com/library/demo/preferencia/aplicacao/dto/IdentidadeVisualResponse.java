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
        return de(imagens, "/img/logo_generica.png");
    }

    public static IdentidadeVisualResponse de(List<ImagemMarca> imagens, String urlPadrao) {
        ImagemMarca generica = imagens.stream()
                .filter(imagem -> "generica".equals(imagem.getId()))
                .findFirst()
                .orElseGet(ImagemMarca::logoGenericaPadrao);

        return new IdentidadeVisualResponse(
                imagens.stream().map(imagem -> ImagemMarcaResponse.de(imagem, url(imagem, urlPadrao))).toList(),
                aplicadaEm(imagens, DestinoImagemMarca.CABECALHO_PUBLICO, generica, urlPadrao),
                aplicadaEm(imagens, DestinoImagemMarca.MENU_ADMINISTRATIVO, generica, urlPadrao),
                aplicadaEm(imagens, DestinoImagemMarca.PAGINAS_ACESSO, generica, urlPadrao),
                aplicadaEm(imagens, DestinoImagemMarca.RODAPE_PUBLICO, generica, urlPadrao));
    }

    private static ImagemAplicadaResponse aplicadaEm(
            List<ImagemMarca> imagens,
            DestinoImagemMarca destino,
            ImagemMarca fallback, String urlPadrao) {
        ImagemMarca aplicada = imagens.stream()
                .filter(imagem -> imagem.tamanhoEm(destino) != null)
                .findFirst()
                .orElse(fallback);
        return ImagemAplicadaResponse.de(aplicada, destino, url(aplicada, urlPadrao));
    }

    private static String url(ImagemMarca imagem, String urlPadrao) {
        return "generica".equals(imagem.getRecursoPadrao()) ? urlPadrao : imagem.getUrl();
    }
}
