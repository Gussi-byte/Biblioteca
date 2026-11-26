package com.library.demo.catalogo.unitario;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.library.demo.catalogo.infraestrutura.catalogoexterno.openlibrary.MapeadorCategoriasOpenLibrary;

/** Confere a normalização e o mapeamento de assuntos externos para categorias permitidas. */
class MapeadorCategoriasOpenLibraryTest {

    private final MapeadorCategoriasOpenLibrary mapeador = new MapeadorCategoriasOpenLibrary();

    @Test
    void deveMapearSomenteAssuntosPermitidosSemDuplicarCategorias() {
        assertEquals(
                List.of("Romance", "Hist\u00f3rico", "Acad\u00eamico"),
                mapeador.mapear(List.of(
                        "Love stories",
                        "Romantic fiction",
                        "Brazil -- History",
                        "Study guides",
                        "Rio de Janeiro (Brazil)",
                        "Married people")));
    }

    @Test
    void naoDeveConfundirLinguasRomanicasComCategoriaRomance() {
        assertEquals(List.of(), mapeador.mapear(List.of("Romance languages")));
    }

    @Test
    void deveNormalizarIdiomaAcentosECaixa() {
        assertEquals(
                List.of("Cl\u00e1ssico", "Hist\u00f3rico"),
                mapeador.mapear(List.of("LITERATURA CL\u00c1SSICA", "Hist\u00f3ria")));
    }
}
