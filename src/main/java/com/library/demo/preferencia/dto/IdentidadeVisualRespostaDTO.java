package com.library.demo.preferencia.dto;

import java.util.List;

import com.library.demo.preferencia.model.DestinoImagemMarca;
import com.library.demo.preferencia.model.ImagemMarca;

/** Galeria persistida e imagens resolvidas para cada área da interface. */
public record IdentidadeVisualRespostaDTO(
        List<ImagemMarcaRespostaDTO> imagens,
        ImagemAplicadaRespostaDTO cabecalhoPublico,
        ImagemAplicadaRespostaDTO menuAdministrativo,
        ImagemAplicadaRespostaDTO paginasAcesso,
        ImagemAplicadaRespostaDTO rodapePublico) {

    public static IdentidadeVisualRespostaDTO de(List<ImagemMarca> imagens) {
        ImagemMarca generica = imagens.stream()
                .filter(imagem -> "generica".equals(imagem.getId()))
                .findFirst()
                .orElseGet(ImagemMarca::logoGenericaPadrao);

        return new IdentidadeVisualRespostaDTO(
                imagens.stream().map(ImagemMarcaRespostaDTO::de).toList(),
                aplicadaEm(imagens, DestinoImagemMarca.CABECALHO_PUBLICO, generica),
                aplicadaEm(imagens, DestinoImagemMarca.MENU_ADMINISTRATIVO, generica),
                aplicadaEm(imagens, DestinoImagemMarca.PAGINAS_ACESSO, generica),
                aplicadaEm(imagens, DestinoImagemMarca.RODAPE_PUBLICO, generica));
    }

    private static ImagemAplicadaRespostaDTO aplicadaEm(
            List<ImagemMarca> imagens,
            DestinoImagemMarca destino,
            ImagemMarca fallback) {
        ImagemMarca aplicada = imagens.stream()
                .filter(imagem -> imagem.tamanhoEm(destino) != null)
                .findFirst()
                .orElse(fallback);
        return ImagemAplicadaRespostaDTO.de(aplicada, destino);
    }
}
