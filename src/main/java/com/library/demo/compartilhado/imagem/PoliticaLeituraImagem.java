package com.library.demo.compartilhado.imagem;

import java.util.Set;

/** Formatos reais e limites do cabeçalho; bytes e transformação pertencem ao consumidor. */
public record PoliticaLeituraImagem(
        Set<String> formatosPermitidos,
        int dimensaoMaxima,
        long pixelsMaximos) {

    public PoliticaLeituraImagem {
        formatosPermitidos = Set.copyOf(formatosPermitidos);
        if (formatosPermitidos.isEmpty()
                || formatosPermitidos.stream().anyMatch(formato -> formato.isBlank()
                        || !formato.equals(formato.toLowerCase(java.util.Locale.ROOT)))
                || dimensaoMaxima < 1 || pixelsMaximos < 1) {
            throw new IllegalArgumentException("Política de leitura de imagem inválida.");
        }
    }
}
