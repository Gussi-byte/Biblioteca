package com.library.demo.catalogo.aplicacao.dto.edicao;

/** Edição compartilhada disponível para vínculo com um acervo local. */
public record EdicaoResumoResponse(
        Long id,
        Long obraBibliograficaId,
        Integer anoPublicacao,
        String editora,
        String isbn,
        String numeroEdicao,
        String volume,
        String idioma,
        Integer quantidadePaginas,
        String nomeArquivoCapa) {
}
