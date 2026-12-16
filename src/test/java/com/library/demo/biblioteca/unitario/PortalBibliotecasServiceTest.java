package com.library.demo.biblioteca.unitario;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.test.util.ReflectionTestUtils;

import com.library.demo.acervo.dominio.SituacaoRegistroAcervo;
import com.library.demo.acervo.persistencia.RegistroAcervoRepository;
import com.library.demo.biblioteca.aplicacao.PortalBibliotecasService;
import com.library.demo.biblioteca.dominio.Biblioteca;
import com.library.demo.biblioteca.dominio.VisibilidadeBiblioteca;
import com.library.demo.biblioteca.persistencia.BibliotecaRepository;

/** Confere a descoberta de bibliotecas públicas e ativas, com contagens consultadas em lote. */
@ExtendWith(MockitoExtension.class)
class PortalBibliotecasServiceTest {

    @Mock
    private BibliotecaRepository bibliotecas;

    @Mock
    private RegistroAcervoRepository registrosAcervo;

    @Mock private com.library.demo.biblioteca.persistencia.ImagemBibliotecaRepository imagens;
    @Mock private com.library.demo.biblioteca.aplicacao.AcessoBibliotecaPrivada acesso;

    private PortalBibliotecasService portal;

    @BeforeEach
    void configurar() {
        portal = new PortalBibliotecasService(bibliotecas, registrosAcervo, imagens, acesso);
    }

    @Test
    void deveListarSomenteInstituicoesPublicasEAtivas() {
        Biblioteca municipal = new Biblioteca(
                Biblioteca.NOME_PADRAO,
                Biblioteca.SLUG_PADRAO);
        municipal.publicar();
        ReflectionTestUtils.setField(municipal, "id", 1L);
        when(bibliotecas.findAllByAtivaTrueAndVisibilidadeOrderByNomeAsc(
                VisibilidadeBiblioteca.PUBLICA))
                .thenReturn(List.of(municipal));

        var resultado = portal.listarPublicas();

        assertEquals(1, resultado.size());
        assertEquals(Biblioteca.NOME_PADRAO, resultado.getFirst().nome());
        assertEquals(Biblioteca.SLUG_PADRAO, resultado.getFirst().slug());
    }

    @Test
    void deveContarAcervosEmLotePreservandoOrdemEBibliotecasSemObras() {
        Biblioteca primeira = new Biblioteca("Alfa", "alfa");
        Biblioteca segunda = new Biblioteca("Beta", "beta");
        Biblioteca terceira = new Biblioteca("Gama", "gama");
        ReflectionTestUtils.setField(primeira, "id", 1L);
        ReflectionTestUtils.setField(segunda, "id", 2L);
        ReflectionTestUtils.setField(terceira, "id", 3L);
        when(bibliotecas.findAllByAtivaTrueAndVisibilidadeOrderByNomeAsc(
                VisibilidadeBiblioteca.PUBLICA)).thenReturn(List.of(primeira, segunda, terceira));
        when(registrosAcervo.contarPorBibliotecasESituacao(List.of(1L, 2L, 3L), SituacaoRegistroAcervo.ATIVO))
                .thenReturn(List.of(new Contagem(3L, 4), new Contagem(1L, 7)));

        var resultado = portal.listarPublicas();

        assertEquals(List.of("alfa", "beta", "gama"), resultado.stream().map(item -> item.slug()).toList());
        assertEquals(List.of(7L, 0L, 4L), resultado.stream().map(item -> item.quantidadeObras()).toList());
        verify(registrosAcervo).contarPorBibliotecasESituacao(List.of(1L, 2L, 3L), SituacaoRegistroAcervo.ATIVO);
        verifyNoMoreInteractions(registrosAcervo);
    }

    @Test
    void listaVaziaNaoDeveConsultarContagens() {
        when(bibliotecas.findAllByAtivaTrueAndVisibilidadeOrderByNomeAsc(
                VisibilidadeBiblioteca.PUBLICA)).thenReturn(List.of());

        assertEquals(List.of(), portal.listarPublicas());
        verifyNoInteractions(registrosAcervo);
    }

    @Test
    void deveOcultarSlugPrivadoOuInativoComoNaoEncontrado() {
        when(bibliotecas.findBySlugAndAtivaTrueAndVisibilidade(
                "biblioteca-privada",
                VisibilidadeBiblioteca.PUBLICA))
                .thenReturn(Optional.empty());

        ResponseStatusException erro = assertThrows(
                ResponseStatusException.class,
                () -> portal.obterPublicaAtiva("biblioteca-privada"));

        assertEquals(HttpStatus.NOT_FOUND, erro.getStatusCode());
        verify(bibliotecas).findBySlugAndAtivaTrueAndVisibilidade(
                "biblioteca-privada",
                VisibilidadeBiblioteca.PUBLICA);
    }

    @Test
    void deveLocalizarUltimaBibliotecaSomenteQuandoPublicaEAtiva() {
        Biblioteca municipal = new Biblioteca(
                Biblioteca.NOME_PADRAO,
                Biblioteca.SLUG_PADRAO);
        municipal.publicar();
        ReflectionTestUtils.setField(municipal, "id", 1L);
        when(registrosAcervo.countByBibliotecaIdAndSituacao(1L, SituacaoRegistroAcervo.ATIVO))
                .thenReturn(7L);
        when(bibliotecas.findBySlugAndAtivaTrueAndVisibilidade(
                Biblioteca.SLUG_PADRAO,
                VisibilidadeBiblioteca.PUBLICA))
                .thenReturn(Optional.of(municipal));

        var resultado = portal.localizarPublicaAtiva(Biblioteca.SLUG_PADRAO);

        assertEquals(Biblioteca.SLUG_PADRAO, resultado.orElseThrow().slug());
        assertEquals(7L, resultado.orElseThrow().quantidadeObras());
    }

    private record Contagem(Long getBibliotecaId, long getQuantidade)
            implements RegistroAcervoRepository.ContagemPorBiblioteca { }
}
