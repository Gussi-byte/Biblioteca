package com.library.demo.preferencia.dto;

import java.util.ArrayList;
import java.util.List;

import com.library.demo.preferencia.model.ImagemMarca;

/** Imagem da galeria com metadados e tamanhos configurados por destino. */
public record ImagemMarcaRespostaDTO(
        String id,
        String nome,
        String url,
        String textoAlternativo,
        String efeito,
        String formatoRecorte,
        String metadados,
        String recursoPadrao,
        boolean removivel,
        String cabecalhoPublicoTamanho,
        String menuAdministrativoTamanho,
        String paginasAcessoTamanho,
        String rodapePublicoTamanho) {

    public static ImagemMarcaRespostaDTO de(ImagemMarca imagem) {
        return new ImagemMarcaRespostaDTO(
                imagem.getId(),
                imagem.getNome(),
                imagem.getUrl(),
                imagem.getTextoAlternativo(),
                imagem.getEfeito(),
                imagem.getFormatoRecorte(),
                imagem.getMetadados(),
                imagem.getRecursoPadrao(),
                imagem.isRemovivel(),
                imagem.getCabecalhoPublicoTamanho(),
                imagem.getMenuAdministrativoTamanho(),
                imagem.getPaginasAcessoTamanho(),
                imagem.getRodapePublicoTamanho());
    }

    public String destinosCsv() {
        List<String> destinos = new ArrayList<>();
        if (cabecalhoPublicoTamanho != null) destinos.add("publicHeader");
        if (menuAdministrativoTamanho != null) destinos.add("adminSidebar");
        if (paginasAcessoTamanho != null) destinos.add("authPages");
        if (rodapePublicoTamanho != null) destinos.add("footer");
        return String.join(",", destinos);
    }
}
