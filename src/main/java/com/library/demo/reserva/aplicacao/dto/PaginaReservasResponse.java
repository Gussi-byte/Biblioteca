package com.library.demo.reserva.aplicacao.dto;

import java.util.List;

public record PaginaReservasResponse(List<ReservaResponse> itens, int pagina, int tamanho,
        long totalItens, int totalPaginas) { }
