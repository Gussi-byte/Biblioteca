package com.library.demo.preferencia.aplicacao.dto;

import java.util.ArrayList;
import java.util.List;

import com.library.demo.preferencia.dominio.ImagemMarca;

/** Imagem da galeria com metadados e tamanhos configurados por destino. */
public record ImagemMarcaResponse(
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

    public static ImagemMarcaResponse de(ImagemMarca imagem) {
        return de(imagem, imagem.getUrl());
    }

    static ImagemMarcaResponse de(ImagemMarca imagem, String url) {
        return new ImagemMarcaResponse(
                imagem.getId(),
                imagem.getNome(),
                url,
                "/img/placeholder.png".equals(url) ? "Biblioteca sem imagem cadastrada" : imagem.getTextoAlternativo(),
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
