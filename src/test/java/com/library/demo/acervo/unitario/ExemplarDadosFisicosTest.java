package com.library.demo.acervo.unitario;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.library.demo.acervo.compatibilidade.Obra;
import com.library.demo.acervo.dominio.CondicaoExemplar;
import com.library.demo.acervo.dominio.Exemplar;
import com.library.demo.acervo.dominio.RegistroAcervo;
import com.library.demo.acervo.dominio.StatusExemplar;
import com.library.demo.biblioteca.dominio.Biblioteca;
import com.library.demo.catalogo.dominio.Edicao;
import com.library.demo.catalogo.dominio.ObraBibliografica;
import com.library.demo.catalogo.dominio.TipoObra;

/** Invariantes físicas são validadas antes de alterar qualquer campo da entidade. */
class ExemplarDadosFisicosTest {
    @ParameterizedTest
    @MethodSource("dadosInvalidos")
    void entradaInvalidaNaoAlteraEstadoAnterior(String tombo, CondicaoExemplar condicao,
            String localizacao, String observacoes) {
        Exemplar exemplar = exemplar();
        assertThrows(IllegalArgumentException.class,
                () -> exemplar.atualizarDadosFisicos(tombo, condicao, localizacao, observacoes));
        assertEquals("TOMBO-ORIGINAL", exemplar.getCodigoTombo());
        assertEquals(CondicaoExemplar.REGULAR, exemplar.getCondicao());
        assertEquals("Sala A", exemplar.getLocalizacao());
        assertEquals("Conservar", exemplar.getObservacoes());
        assertEquals(StatusExemplar.DISPONIVEL, exemplar.getStatus());
    }

    static Stream<Arguments> dadosInvalidos() {
        return Stream.of(Arguments.of(null, CondicaoExemplar.BOM, "Outra sala", "Outra nota"),
                Arguments.of("   ", CondicaoExemplar.BOM, "Outra sala", "Outra nota"),
                Arguments.of("T".repeat(81), CondicaoExemplar.BOM, "Outra sala", "Outra nota"),
                Arguments.of("NOVO", null, "Outra sala", "Outra nota"),
                Arguments.of("NOVO", CondicaoExemplar.BOM, "L".repeat(121), "Outra nota"),
                Arguments.of("NOVO", CondicaoExemplar.BOM, "Outra sala", "O".repeat(501)));
    }

    @Test
    void aceitaLimitesAposNormalizarSemMudarDisponibilidade() {
        Exemplar exemplar = exemplar();
        exemplar.reservar();
        exemplar.atualizarDadosFisicos(" " + "T".repeat(80) + " ", CondicaoExemplar.DANIFICADO,
                " " + "L".repeat(120) + " ", " " + "O".repeat(500) + " ");
        assertEquals("T".repeat(80), exemplar.getCodigoTombo());
        assertEquals(CondicaoExemplar.DANIFICADO, exemplar.getCondicao());
        assertEquals("L".repeat(120), exemplar.getLocalizacao());
        assertEquals("O".repeat(500), exemplar.getObservacoes());
        assertEquals(StatusExemplar.RESERVADO, exemplar.getStatus());
    }

    private Exemplar exemplar() {
        var obra = new Obra();
        obra.setTitulo("Exemplar sintético");
        obra.associarBiblioteca(new Biblioteca("Biblioteca sintética", "exemplar-unitario"));
        var bibliografica = ObraBibliografica.nova(obra.getTitulo(), null, null, TipoObra.LIVRO,
                List.of(), List.of());
        var edicao = Edicao.nova(bibliografica, null, null, null, null, null, null, null);
        return Exemplar.novo(RegistroAcervo.vincular(obra, edicao), "TOMBO-ORIGINAL",
                CondicaoExemplar.REGULAR, "Sala A", "Conservar");
    }
}
