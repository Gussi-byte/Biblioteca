package com.library.demo.biblioteca.unitario;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import java.time.Instant;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.EnumSource;
import com.library.demo.biblioteca.dominio.*;
import com.library.demo.usuario.dominio.Usuario;

/** Regras do pedido antes da persistência, sem conta real, SMTP ou arquivos. */
class SolicitacaoCriacaoBibliotecaTest {
    private static final Instant AGORA = Instant.parse("2026-12-11T12:00:00Z");

    private DadosBibliotecaSolicitada dados(String campo, String valor) {
        String[] campos = {"Biblioteca de teste", "Descrição", "Brasil", "Recife", "PE", "Rua de teste"};
        int posicao = List.of("nome", "descricao", "pais", "cidade", "regiao", "endereco").indexOf(campo);
        if (posicao >= 0) campos[posicao] = valor;
        return new DadosBibliotecaSolicitada(campos[0], VisibilidadeBiblioteca.PUBLICA,
                campos[1], campos[2], campos[3], campos[4], campos[5]);
    }
    private Usuario conta() {
        Usuario conta = mock(Usuario.class);
        when(conta.getId()).thenReturn(25L);
        return conta;
    }
    private HorarioBibliotecaSolicitada horario(int dia) {
        return new HorarioBibliotecaSolicitada(dia, LocalTime.of(9, 0), LocalTime.of(18, 0));
    }

    @ParameterizedTest @EnumSource(VisibilidadeBiblioteca.class)
    void aceitaAsDuasVisibilidadesENormalizaEspacos(VisibilidadeBiblioteca visibilidade) {
        var d = new DadosBibliotecaSolicitada("  Biblioteca Municipal  ", visibilidade,
                "  Leitura\ne pesquisa. ", " Brasil ", " Recife ", " PE ", " Rua, 10 ");
        assertEquals("Biblioteca Municipal", d.getNome());
        assertEquals(visibilidade, d.getVisibilidade());
        assertEquals("Leitura\ne pesquisa.", d.getDescricao());
        assertEquals("Brasil", d.getPais());
        assertEquals("Recife", d.getCidade());
        assertEquals("PE", d.getRegiao());
        assertEquals("Rua, 10", d.getEndereco());
    }

    static Stream<Arguments> textosInvalidos() {
        return Stream.of(
                Arguments.of("nome", null), Arguments.of("nome", "  "),
                Arguments.of("nome", "a".repeat(151)), Arguments.of("descricao", "a".repeat(601)),
                Arguments.of("pais", null), Arguments.of("pais", "\t "),
                Arguments.of("pais", "a".repeat(101)), Arguments.of("cidade", " "),
                Arguments.of("cidade", "a".repeat(121)), Arguments.of("regiao", "a".repeat(61)),
                Arguments.of("endereco", "a".repeat(181)), Arguments.of("nome", "Nome\nquebrado"),
                Arguments.of("cidade", "Recife\u0000"), Arguments.of("regiao", "P\tE"),
                Arguments.of("endereco", "Rua\rTeste"), Arguments.of("descricao", "Texto\u0000inseguro"));
    }
    @ParameterizedTest @MethodSource("textosInvalidos")
    void rejeitaObrigatoriosAusentesExcessosEControles(String campo, String valor) {
        assertThrows(IllegalArgumentException.class, () -> dados(campo, valor));
    }

    @Test
    void opcionaisVaziosViramAusenciaETextoNaoViraMarkup() {
        var d = new DadosBibliotecaSolicitada("<img src=x>", VisibilidadeBiblioteca.PRIVADA,
                null, "Brasil", "Recife", "  ", "\t");
        assertEquals("<img src=x>", d.getNome());
        assertNull(d.getDescricao());
        assertNull(d.getRegiao());
        assertNull(d.getEndereco());
        assertThrows(IllegalArgumentException.class,
                () -> new DadosBibliotecaSolicitada("Nome", null, null, "Brasil", "Recife", null, null));
    }

    @Test
    void aceitaOsLimitesExatosDeCadaTexto() {
        var d = new DadosBibliotecaSolicitada("n".repeat(150), VisibilidadeBiblioteca.PUBLICA,
                "d".repeat(600), "p".repeat(100), "c".repeat(120), "r".repeat(60), "e".repeat(180));
        assertEquals(150, d.getNome().length());
        assertEquals(600, d.getDescricao().length());
        assertEquals(100, d.getPais().length());
        assertEquals(120, d.getCidade().length());
        assertEquals(60, d.getRegiao().length());
        assertEquals(180, d.getEndereco().length());
    }

    @Test
    void horariosExigemDiaValidoEIntervaloDentroDoMesmoDia() {
        assertThrows(IllegalArgumentException.class, () -> horario(-1));
        assertThrows(IllegalArgumentException.class, () -> horario(7));
        assertThrows(IllegalArgumentException.class, () -> new HorarioBibliotecaSolicitada(0, null, LocalTime.NOON));
        assertThrows(IllegalArgumentException.class, () -> new HorarioBibliotecaSolicitada(0, LocalTime.NOON, null));
        assertThrows(IllegalArgumentException.class, () -> new HorarioBibliotecaSolicitada(0, LocalTime.NOON, LocalTime.NOON));
        assertThrows(IllegalArgumentException.class, () -> new HorarioBibliotecaSolicitada(0, LocalTime.of(22, 0), LocalTime.of(6, 0)));
        assertThrows(IllegalArgumentException.class, () -> new HorarioBibliotecaSolicitada(0, LocalTime.of(9, 0, 1), LocalTime.NOON));
        assertThrows(IllegalArgumentException.class, () -> new HorarioBibliotecaSolicitada(0, LocalTime.of(9, 0), LocalTime.NOON.plusNanos(1)));
        assertEquals(0, horario(0).getDia());
        assertEquals(6, horario(6).getDia());
    }

    @Test
    void pedidoProtegeSuaListaOrdenaPorDiaEMantemInstanteDoServidor() {
        var entrada = new ArrayList<>(List.of(horario(6), horario(0)));
        var pedido = new SolicitacaoCriacaoBiblioteca(conta(), dados("", ""), entrada, AGORA);
        entrada.clear();
        assertEquals(List.of(0, 6), pedido.getHorarios().stream().map(horario -> horario.getDia()).toList());
        assertThrows(UnsupportedOperationException.class, () -> pedido.getHorarios().clear());
        assertEquals(AGORA, pedido.getCriadoEm());
        assertNotNull(pedido.getId());
        assertNotEquals(pedido.getId(),
                new SolicitacaoCriacaoBiblioteca(conta(), dados("", ""), List.of(), AGORA).getId());
        assertEquals(0, new SolicitacaoCriacaoBiblioteca(conta(), dados("", ""), List.of(), AGORA).getHorarios().size());
        assertEquals(7, new SolicitacaoCriacaoBiblioteca(conta(), dados("", ""),
                java.util.stream.IntStream.range(0, 7).mapToObj(this::horario).toList(), AGORA).getHorarios().size());
    }

    @Test
    void pedidoRecusaContaSemIdentidadeHorariosDuplicadosEExcesso() {
        Usuario semId = new Usuario();
        assertThrows(IllegalArgumentException.class, () -> new SolicitacaoCriacaoBiblioteca(null, dados("", ""), List.of(), AGORA));
        assertThrows(IllegalArgumentException.class, () -> new SolicitacaoCriacaoBiblioteca(semId, dados("", ""), List.of(), AGORA));
        assertThrows(IllegalArgumentException.class, () -> new SolicitacaoCriacaoBiblioteca(conta(), null, List.of(), AGORA));
        assertThrows(IllegalArgumentException.class, () -> new SolicitacaoCriacaoBiblioteca(conta(), dados("", ""), List.of(), null));
        assertThrows(IllegalArgumentException.class, () -> new SolicitacaoCriacaoBiblioteca(conta(), dados("", ""), null, AGORA));
        assertThrows(IllegalArgumentException.class, () -> new SolicitacaoCriacaoBiblioteca(conta(), dados("", ""), Arrays.asList((HorarioBibliotecaSolicitada) null), AGORA));
        assertThrows(IllegalArgumentException.class, () -> new SolicitacaoCriacaoBiblioteca(conta(), dados("", ""), List.of(horario(1), horario(1)), AGORA));
        assertThrows(IllegalArgumentException.class, () -> new SolicitacaoCriacaoBiblioteca(conta(), dados("", ""),
                java.util.stream.IntStream.range(0, 8).mapToObj(i -> horario(i % 7)).toList(), AGORA));
    }
}
