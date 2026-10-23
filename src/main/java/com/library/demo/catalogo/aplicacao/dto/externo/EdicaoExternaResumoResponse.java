package com.library.demo.catalogo.aplicacao.dto.externo;

/** Edicao externa reduzida aos campos editaveis do cadastro do acervo. */
public record EdicaoExternaResumoResponse(
        String idExterno,
        String obraExternaId,
        String titulo,
        String subtitulo,
        String editora,
        String isbn,
        String numeroEdicao,
        String volume,
        Integer anoPublicacao,
        String idioma,
        String formato,
        Integer quantidadePaginas,
        String identificadorCapa,
        String urlCapa,
        String urlFonte) {
}
