package com.library.demo.acervo.dto;

import java.util.List;

/** Contrato estável de paginação para as consultas administrativas. */
public record PaginaDTO<T>(
        List<T> itens,
        int pagina,
        int tamanho,
        long totalItens,
        int totalPaginas) {
}
