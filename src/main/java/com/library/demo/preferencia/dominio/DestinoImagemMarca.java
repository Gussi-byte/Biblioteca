package com.library.demo.preferencia.dominio;

import java.util.Arrays;

/** Áreas da interface que aceitam uma imagem da identidade visual. */
public enum DestinoImagemMarca {

    CABECALHO_PUBLICO("publicHeader"),
    MENU_ADMINISTRATIVO("adminSidebar"),
    PAGINAS_ACESSO("authPages"),
    RODAPE_PUBLICO("footer");

    private final String codigo;

    DestinoImagemMarca(String codigo) {
        this.codigo = codigo;
    }

    public String getCodigo() {
        return codigo;
    }

    public static DestinoImagemMarca porCodigo(String codigo) {
        return Arrays.stream(values())
                .filter(destino -> destino.codigo.equals(codigo))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "Destino de imagem desconhecido."));
    }
}
