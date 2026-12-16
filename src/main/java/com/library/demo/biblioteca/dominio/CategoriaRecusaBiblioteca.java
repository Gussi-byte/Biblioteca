package com.library.demo.biblioteca.dominio;

public enum CategoriaRecusaBiblioteca {
    INFORMACAO_INCOMPLETA("Informação incompleta"),
    DADOS_INAPROPRIADOS("Dados inapropriados"),
    DADOS_SENSIVEIS("Dados sensíveis"),
    OUTRO("Outro");

    private final String rotulo;
    CategoriaRecusaBiblioteca(String rotulo) { this.rotulo = rotulo; }
    public String getRotulo() { return rotulo; }
}
