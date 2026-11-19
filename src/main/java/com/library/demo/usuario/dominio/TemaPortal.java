package com.library.demo.usuario.dominio;

/** Aparência da conta global, independente da identidade visual das bibliotecas. */
public enum TemaPortal {
    CLARO("light"),
    ESCURO("dark");

    private final String valor;

    TemaPortal(String valor) {
        this.valor = valor;
    }

    public String valor() {
        return valor;
    }

    public static TemaPortal de(String valor) {
        for (TemaPortal tema : values()) {
            if (tema.valor.equals(valor)) return tema;
        }
        throw new IllegalArgumentException("Escolha o tema claro ou escuro.");
    }
}
