package com.library.demo.biblioteca.aplicacao.dto;

import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.library.demo.biblioteca.dominio.ClassificacaoBiblioteca;
import com.library.demo.biblioteca.dominio.CategoriaRecusaBiblioteca;

public record DecisaoBibliotecaRequest(Boolean aprovar, ClassificacaoBiblioteca classificacao, String motivo,
        CategoriaRecusaBiblioteca categoriaRecusa) {
    public DecisaoBibliotecaRequest {
        if (aprovar == null) throw new IllegalArgumentException("Informe a decisão de aprovação ou recusa.");
        if (!aprovar && categoriaRecusa == null)
            throw new IllegalArgumentException("Selecione uma categoria para a recusa.");
        if (aprovar && (categoriaRecusa != null || (motivo != null && !motivo.isBlank())))
            throw new IllegalArgumentException("A aprovação não deve conter dados de recusa.");
    }
    @JsonAnySetter
    public void recusarCampo(String chave, Object valor) {
        throw new IllegalArgumentException("A decisão contém um campo não permitido.");
    }
}
