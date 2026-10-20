package com.library.demo.acervo.dto;

/** Edição compartilhada disponível para vínculo com um acervo local. */
public record EdicaoCatalogoResumoDTO(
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
