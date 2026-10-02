package com.library.demo.preferencia.dto;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Tema, galeria e atribuições enviados pelo editor de identidade visual. */
public record AtualizacaoIdentidadeVisualDTO(
        @NotBlank(message = "Selecione um tema para a biblioteca.")
        String tema,
        @NotNull @Size(max = 12)
        List<@NotNull @Valid AtualizacaoImagemMarcaDTO> imagens) {

    /** Facilita testes unitários focados somente nas regras da galeria. */
    public AtualizacaoIdentidadeVisualDTO(List<AtualizacaoImagemMarcaDTO> imagens) {
        this(null, imagens);
    }
}
