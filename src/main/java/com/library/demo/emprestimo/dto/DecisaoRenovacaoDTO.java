package com.library.demo.emprestimo.dto;

import java.time.LocalDate;

public record DecisaoRenovacaoDTO(LocalDate novaDataDevolucao, String observacao) {
}
