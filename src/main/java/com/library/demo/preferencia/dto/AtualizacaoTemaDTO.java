package com.library.demo.preferencia.dto;

import jakarta.validation.constraints.NotBlank;

public record AtualizacaoTemaDTO(
        @NotBlank(message = "Selecione um tema para a biblioteca.")
        String tema) {
}
