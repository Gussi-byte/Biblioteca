package com.library.demo.catalogo.unitario;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.test.util.ReflectionTestUtils;

import com.library.demo.catalogo.aplicacao.CadastroCatalogoService;
import com.library.demo.catalogo.aplicacao.ConsultaCatalogoService;
import com.library.demo.catalogo.aplicacao.dto.obra.ObraCriacaoRequest;
import com.library.demo.catalogo.dominio.Autor;
import com.library.demo.catalogo.dominio.Categoria;
import com.library.demo.catalogo.dominio.Edicao;
import com.library.demo.catalogo.dominio.ObraBibliografica;
import com.library.demo.catalogo.dominio.TipoObra;
import com.library.demo.catalogo.persistencia.AutorRepository;
import com.library.demo.catalogo.persistencia.CategoriaRepository;
import com.library.demo.catalogo.persistencia.EdicaoRepository;
import com.library.demo.catalogo.persistencia.ObraBibliograficaRepository;

/** Confere cadastro, paginação e consulta de edições no catálogo compartilhado. */
@ExtendWith(MockitoExtension.class)
class CatalogoAplicacaoServiceTest {

    @Mock
    ObraBibliograficaRepository obras;
    @Mock
    EdicaoRepository edicoes;
    @Mock
    AutorRepository autores;
    @Mock
    CategoriaRepository categorias;

    private CadastroCatalogoService cadastro;
    private ConsultaCatalogoService consulta;

    @BeforeEach
    void configurar() {
        cadastro = new CadastroCatalogoService(obras, autores, categorias);
        consulta = new ConsultaCatalogoService(obras, edicoes);
    }

    @Test
    void deveCadastrarObraSemAgruparAutomaticamentePorTitulo() {
        Autor autor = new Autor("Machado de Assis");
        Categoria categoria = new Categoria();
        categoria.setNome("Literatura brasileira");
        when(autores.findByNomeIgnoreCase("Machado de Assis"))
                .thenReturn(Optional.of(autor));
        when(categorias.findByNomeIgnoreCase("Literatura brasileira"))
                .thenReturn(Optional.of(categoria));
        when(obras.save(any(ObraBibliografica.class))).thenAnswer(chamada -> {
            ObraBibliografica obra = chamada.getArgument(0);
            ReflectionTestUtils.setField(obra, "id", 11L);
            return obra;
        });

        var resposta = cadastro.cadastrar(new ObraCriacaoRequest(
                " Dom Casmurro ",
                null,
                "Romance brasileiro",
                TipoObra.LIVRO,
                List.of(" Machado de Assis ", "machado de assis"),
                List.of(" Literatura brasileira ")));

        assertEquals(11L, resposta.id());
        assertEquals("Dom Casmurro", resposta.titulo());
        assertEquals(List.of("Machado de Assis"), resposta.autores());
        assertEquals(List.of("Literatura brasileira"), resposta.categorias());
        verify(obras).save(any(ObraBibliografica.class));
    }

    @Test
    void devePesquisarCatalogoComPaginacaoLimitada() {
        ObraBibliografica obra = obra(11L, "Dom Casmurro");
        when(obras.buscar(any(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(obra)));

        var resposta = consulta.pesquisar(" Machado ", 0, 20);

        assertEquals(1, resposta.itens().size());
        assertEquals("Dom Casmurro", resposta.itens().getFirst().titulo());
        assertEquals(1, resposta.totalItens());
        verify(obras).buscar(any(), any(Pageable.class));
    }

    @Test
    void deveRecusarPaginaAcimaDoLimite() {
        assertThrows(
                IllegalArgumentException.class,
                () -> consulta.pesquisar(null, 0, 51));
    }

    @Test
    void deveListarEdicoesDaObraComVolume() {
        ObraBibliografica obra = obra(11L, "Enciclopédia");
        Edicao edicao = Edicao.nova(
                obra,
                2024,
                "Editora Municipal",
                "978-85-12345-67-8",
                "2ª",
                "3",
                "Português",
                400);
        ReflectionTestUtils.setField(edicao, "id", 21L);
        when(obras.findById(11L)).thenReturn(Optional.of(obra));
        when(edicoes.findAllByObraBibliograficaIdOrderByAnoPublicacaoDescIdAsc(11L))
                .thenReturn(List.of(edicao));

        var resposta = consulta.listarEdicoes(11L);

        assertEquals(1, resposta.size());
        assertEquals(21L, resposta.getFirst().id());
        assertEquals("3", resposta.getFirst().volume());
        assertEquals("978-85-12345-67-8", resposta.getFirst().isbn());
    }

    private ObraBibliografica obra(Long id, String titulo) {
        ObraBibliografica obra = ObraBibliografica.nova(
                titulo,
                null,
                null,
                TipoObra.LIVRO,
                List.of(),
                List.of());
        ReflectionTestUtils.setField(obra, "id", id);
        return obra;
    }
}
