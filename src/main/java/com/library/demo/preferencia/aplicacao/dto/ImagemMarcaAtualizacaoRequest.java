package com.library.demo.preferencia.aplicacao.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Dados editáveis de uma imagem da galeria de identidade visual. */
public record ImagemMarcaAtualizacaoRequest(
        @NotBlank @Size(max = 64) String id,
        @NotBlank @Size(max = 60) String nome,
        @Size(max = 120) String textoAlternativo,
        @NotBlank @Size(max = 20) String efeito,
        @NotBlank @Size(max = 20) String formatoRecorte,
        @Size(max = 180) String metadados,
        @Size(max = 30) String recursoPadrao,
        @Size(max = 20) String cabecalhoPublicoTamanho,
        @Size(max = 20) String menuAdministrativoTamanho,
        @Size(max = 20) String paginasAcessoTamanho,
        @Size(max = 20) String rodapePublicoTamanho) {
}
