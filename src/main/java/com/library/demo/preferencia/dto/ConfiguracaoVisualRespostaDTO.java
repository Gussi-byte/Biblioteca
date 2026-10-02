package com.library.demo.preferencia.dto;

import java.time.LocalDateTime;

import com.library.demo.preferencia.model.ConfiguracaoVisual;
import com.library.demo.preferencia.model.TemaBiblioteca;

/**
 * Representa o tema visual ativo e os dados da última alteração realizada.
 */
public record ConfiguracaoVisualRespostaDTO(
        String tema,
        LocalDateTime atualizadoEm,
        String atualizadoPor) {

    public static ConfiguracaoVisualRespostaDTO de(ConfiguracaoVisual configuracao) {
        return new ConfiguracaoVisualRespostaDTO(
                configuracao.getTema().getCodigo(),
                configuracao.getAtualizadoEm(),
                configuracao.getAtualizadoPor());
    }

    public static ConfiguracaoVisualRespostaDTO padrao() {
        return new ConfiguracaoVisualRespostaDTO(
                TemaBiblioteca.VERDE.getCodigo(),
                null,
                null);
    }
}
