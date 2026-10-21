package com.library.demo.emprestimo.aplicacao.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** Visão completa de um pedido de renovação para leitor e administração. */
public record RenovacaoSolicitacaoRequest(Long id, Long emprestimoId, Long usuarioId, String usuario, String obra,
                String status, LocalDate devolucaoAtual, LocalDate dataDevolucaoAnterior, LocalDate novaDataDevolucao,
                LocalDate dataMinimaPermitida, LocalDate dataMaximaPermitida,
                LocalDateTime solicitadoEm,
                LocalDateTime analisadoEm, String observacao) {
}
