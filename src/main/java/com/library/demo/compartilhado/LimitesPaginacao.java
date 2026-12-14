package com.library.demo.compartilhado;

/** Valida limites e overflow antes de construir um recorte SQL. */
public final class LimitesPaginacao {
    private LimitesPaginacao() { }

    public static void validar(int pagina, int tamanho, int maximo) {
        if (pagina < 0 || tamanho < 1 || tamanho > maximo
                || (long) pagina * tamanho > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("Página ou tamanho inválido.");
        }
    }
}
