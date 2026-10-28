package com.library.demo.emprestimo.aplicacao.dto;

import java.time.LocalDate;

/** Confirma os vínculos criados ao concluir a retirada de uma reserva. */
public record AtendimentoReservaResponse(
        Long emprestimoId,
        Long reservaId,
        Long exemplarId,
        LocalDate dataEmprestimo,
        LocalDate dataDevolucaoPrevista) {
}
