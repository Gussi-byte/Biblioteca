package com.library.demo.biblioteca.aplicacao.dto;

import java.util.stream.Stream;
import com.library.demo.biblioteca.dominio.Biblioteca;

/** Imagens institucionais locais; fotografias legadas pertencem apenas à Municipal. */
public record ApresentacaoBibliotecaResponse(
        String nome, String localidade, String endereco, boolean municipal,
        String principal, String cultura, String sobre) {
    public static final String PLACEHOLDER = "/img/placeholder.png";

    public static ApresentacaoBibliotecaResponse de(Biblioteca biblioteca) {
        boolean municipal = Biblioteca.SLUG_PADRAO.equals(biblioteca.getSlug());
        String localidade = Stream.of(biblioteca.getCidade(), biblioteca.getRegiao())
                .filter(valor -> valor != null && !valor.isBlank())
                .collect(java.util.stream.Collectors.joining(" - "));
        if (municipal && localidade.isBlank()) localidade = "Pires do Rio - GO";
        return new ApresentacaoBibliotecaResponse(biblioteca.getNome(), localidade, biblioteca.getLocalizacao(), municipal,
                municipal ? "/img/biblioteca.png" : PLACEHOLDER,
                municipal ? "/img/mulher.png" : PLACEHOLDER,
                municipal ? "/img/livros.png" : PLACEHOLDER);
    }
}
