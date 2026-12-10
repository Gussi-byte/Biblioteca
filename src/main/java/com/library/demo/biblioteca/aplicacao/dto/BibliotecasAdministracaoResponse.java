package com.library.demo.biblioteca.aplicacao.dto;

import java.time.LocalDateTime;
import java.util.List;

import com.library.demo.biblioteca.dominio.VisibilidadeBiblioteca;

/** Página administrativa com dados institucionais; não expõe entidades nem contas. */
public record BibliotecasAdministracaoResponse(List<Item> itens, int pagina, int tamanho,
        long total, int paginas) {
    public record Item(Long id, String nome, String slug, VisibilidadeBiblioteca visibilidade,
            boolean ativa, String cidade, String pais, LocalDateTime criadoEm) { }
}
