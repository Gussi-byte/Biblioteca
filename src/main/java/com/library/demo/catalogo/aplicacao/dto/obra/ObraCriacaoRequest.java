package com.library.demo.catalogo.aplicacao.dto.obra;

import java.util.List;

import com.library.demo.catalogo.dominio.TipoObra;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Dados compartilhados usados no cadastro manual de uma obra bibliográfica. */
public record ObraCriacaoRequest(
        @NotBlank(message = "O título da obra é obrigatório.")
        @Size(max = 255, message = "O título deve ter no máximo 255 caracteres.")
        String titulo,

        @Size(max = 255, message = "O subtítulo deve ter no máximo 255 caracteres.")
        String subtitulo,

        @Size(max = 10000, message = "A descrição deve ter no máximo 10000 caracteres.")
        String descricao,

        TipoObra tipo,

        @Size(max = 30, message = "Informe no máximo 30 autores.")
        List<@Valid @NotBlank(message = "O nome do autor não pode ficar vazio.")
                @Size(max = 255, message = "O nome do autor deve ter no máximo 255 caracteres.") String> autores,

        @Size(max = 30, message = "Informe no máximo 30 categorias.")
        List<@Valid @NotBlank(message = "O nome da categoria não pode ficar vazio.")
                @Size(max = 255, message = "O nome da categoria deve ter no máximo 255 caracteres.") String> categorias) {
}
