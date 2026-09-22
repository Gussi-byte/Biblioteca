package com.library.demo.emprestimo.dto;

import java.time.LocalDate;

/** Dados estritamente necessários para a área pessoal do leitor. */
public record EmprestimoPerfilDTO(
                Long id, Long obraId, String titulo, String autor,
                String capa, String categoria, String descricao,
                Integer ano, String edicao, String isbn, Integer paginas,
                String idioma, LocalDate dataEmprestimo,
                LocalDate dataDevolucaoPrevista, LocalDate dataDevolucaoReal,
                String status, long diasRestantes) {
}
