package com.library.demo.biblioteca.aplicacao.dto;

import com.library.demo.biblioteca.dominio.Biblioteca;

/** Dados públicos mínimos de uma instituição exibida no portal. */
public record BibliotecaPortalResponse(
        String nome,
        String slug,
        String descricao,
        String localizacao,
        String cidade,
        String pais,
        long quantidadeObras) {

    public static BibliotecaPortalResponse de(
            Biblioteca biblioteca,
            long quantidadeObras) {
        return new BibliotecaPortalResponse(
                biblioteca.getNome(),
                biblioteca.getSlug(),
                biblioteca.getDescricao(),
                biblioteca.getLocalizacao(),
                biblioteca.getCidade(),
                biblioteca.getPais(),
                quantidadeObras);
    }
}
