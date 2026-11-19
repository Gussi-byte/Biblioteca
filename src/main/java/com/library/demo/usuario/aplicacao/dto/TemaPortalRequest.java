package com.library.demo.usuario.aplicacao.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record TemaPortalRequest(
        @NotNull @Pattern(regexp = "light|dark", message = "Escolha o tema claro ou escuro.") String tema) { }
