package com.library.demo.emprestimo.aplicacao.dto;

import java.time.LocalDate;

/** Dados operacionais informados ao transformar uma reserva em empréstimo. */
public record AtendimentoReservaRequest(
        LocalDate dataEmprestimo,
        LocalDate dataDevolucaoPrevista,
        String observacoes) {
}
