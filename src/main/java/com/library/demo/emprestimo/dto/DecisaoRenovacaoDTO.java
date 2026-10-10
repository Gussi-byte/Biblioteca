package com.library.demo.emprestimo.dto;

import java.time.LocalDate;

/** Dados informados pela equipe ao aprovar ou rejeitar uma renovação. */
public record DecisaoRenovacaoDTO(LocalDate novaDataDevolucao, String observacao) {
}
