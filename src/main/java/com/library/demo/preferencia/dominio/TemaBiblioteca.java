package com.library.demo.preferencia.dominio;

import java.util.Arrays;

/** Paletas visuais suportadas pela interface da biblioteca. */
public enum TemaBiblioteca {

    VERDE("verde"),
    AZUL("azul"),
    MONOCROMATICO("monocromatico"),
    AMARELO("amarelo");

    private final String codigo;

    TemaBiblioteca(String codigo) {
        this.codigo = codigo;
    }

    public String getCodigo() {
        return codigo;
    }

    public static TemaBiblioteca porCodigo(String codigo) {
        if (codigo == null || codigo.isBlank()) {
            throw new IllegalArgumentException("Selecione um tema para a biblioteca.");
        }

        return Arrays.stream(values())
                .filter(tema -> tema.codigo.equalsIgnoreCase(codigo.trim()))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "O tema informado não é suportado."));
    }
}
