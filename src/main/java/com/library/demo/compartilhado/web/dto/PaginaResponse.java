package com.library.demo.compartilhado.web.dto;

import java.util.List;

/** Contrato estável de paginação para as consultas administrativas. */
public record PaginaResponse<T>(
        List<T> itens,
        int pagina,
        int tamanho,
        long totalItens,
        int totalPaginas) {
}
