package com.library.demo.acervo.dto;

import jakarta.validation.constraints.Size;

/** Dados locais usados ao vincular uma edição existente à biblioteca ativa. */
public record NovoRegistroAcervoDTO(
        @Size(max = 64, message = "O CDU deve ter no máximo 64 caracteres.")
        String codigoCdu) {
}
