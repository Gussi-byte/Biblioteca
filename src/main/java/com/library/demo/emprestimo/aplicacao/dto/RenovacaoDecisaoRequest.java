package com.library.demo.emprestimo.aplicacao.dto;

import java.time.LocalDate;

/** Dados informados pela equipe ao aprovar ou rejeitar uma renovação. */
public record RenovacaoDecisaoRequest(LocalDate novaDataDevolucao, String observacao) {
}
