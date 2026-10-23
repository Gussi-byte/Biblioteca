package com.library.demo.emprestimo.aplicacao.dto;

import java.time.LocalDate;

/**
 * Dados necessários para a área pessoal do leitor, incluindo o prazo calculado
 * para orientar a interface sem expor a entidade completa.
 */
public record EmprestimoPerfilResponse(
                Long id, Long obraId, Long exemplarId, String codigoTombo,
                String titulo, String autor,
                String capa, String categoria, String descricao,
                Integer ano, String edicao, String isbn, Integer paginas,
                String idioma, LocalDate dataEmprestimo,
                LocalDate dataDevolucaoPrevista, LocalDate dataDevolucaoReal,
                String status, long diasRestantes) {
}
