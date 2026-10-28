package com.library.demo.preferencia.aplicacao.dto;

import java.time.LocalDateTime;

import com.library.demo.preferencia.dominio.ConfiguracaoVisual;
import com.library.demo.preferencia.dominio.TemaBiblioteca;

/**
 * Representa o tema visual ativo e os dados da última alteração realizada.
 */
public record ConfiguracaoVisualResponse(
        String tema,
        LocalDateTime atualizadoEm,
        String atualizadoPor) {

    public static ConfiguracaoVisualResponse de(ConfiguracaoVisual configuracao) {
        return new ConfiguracaoVisualResponse(
                configuracao.getTema().getCodigo(),
                configuracao.getAtualizadoEm(),
                configuracao.getAtualizadoPor());
    }

    public static ConfiguracaoVisualResponse padrao() {
        return new ConfiguracaoVisualResponse(
                TemaBiblioteca.VERDE.getCodigo(),
                null,
                null);
    }
}
