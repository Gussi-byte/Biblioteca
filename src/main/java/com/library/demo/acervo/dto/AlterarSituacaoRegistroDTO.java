package com.library.demo.acervo.dto;

import com.library.demo.acervo.model.SituacaoRegistroAcervo;

import jakarta.validation.constraints.NotNull;

/** Solicitação explícita de publicação ou retirada de um registro do catálogo. */
public record AlterarSituacaoRegistroDTO(
        @NotNull(message = "A situação do registro é obrigatória.")
        SituacaoRegistroAcervo situacao) {
}
