package com.library.demo.acervo.web.dto.registro;

import jakarta.validation.constraints.Size;

/** Dados locais usados ao vincular uma edição existente à biblioteca ativa. */
public record NovoRegistroRequest(
        @Size(max = 64, message = "O CDU deve ter no máximo 64 caracteres.")
        String codigoCdu) {
}
