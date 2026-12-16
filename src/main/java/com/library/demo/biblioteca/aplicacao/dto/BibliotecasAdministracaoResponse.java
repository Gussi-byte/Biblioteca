package com.library.demo.biblioteca.aplicacao.dto;

import java.time.LocalDateTime;
import java.util.List;
import com.library.demo.biblioteca.dominio.VisibilidadeBiblioteca;

/** Dados institucionais da página e resumo da rede; não expõe entidades nem contas. */
public record BibliotecasAdministracaoResponse(List<Item> itens, int pagina, int tamanho,
        long total, int paginas, Resumo resumo) {
    public record Item(Long id, String nome, String slug, VisibilidadeBiblioteca visibilidade,
            boolean ativa, String cidade, String pais, LocalDateTime criadoEm,
            LocalDateTime atualizadoEm, String descricao, String localizacao,
            String responsavel, com.library.demo.biblioteca.dominio.ClassificacaoBiblioteca classificacao) { }
    public record Resumo(long total, long publicas, long privadas, long ativas, long inativas) { }
}
