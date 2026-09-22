package com.library.demo.emprestimo.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record SolicitacaoRenovacaoDTO(Long id, Long emprestimoId, Long usuarioId, String usuario, String obra,
                String status, LocalDate devolucaoAtual, LocalDate dataDevolucaoAnterior, LocalDate novaDataDevolucao,
                LocalDate dataMinimaPermitida, LocalDate dataMaximaPermitida,
                LocalDateTime solicitadoEm,
                LocalDateTime analisadoEm, String observacao) {
}
