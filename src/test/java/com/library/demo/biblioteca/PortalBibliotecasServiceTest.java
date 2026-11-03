package com.library.demo.biblioteca;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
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

import com.library.demo.acervo.persistencia.RegistroAcervoRepository;
import com.library.demo.biblioteca.aplicacao.PortalBibliotecasService;
import com.library.demo.biblioteca.dominio.Biblioteca;
import com.library.demo.biblioteca.dominio.VisibilidadeBiblioteca;
import com.library.demo.biblioteca.persistencia.BibliotecaRepository;

@ExtendWith(MockitoExtension.class)
class PortalBibliotecasServiceTest {

    @Mock
    private BibliotecaRepository bibliotecas;

    @Mock
    private RegistroAcervoRepository registrosAcervo;

    private PortalBibliotecasService portal;

    @BeforeEach
    void configurar() {
        portal = new PortalBibliotecasService(bibliotecas, registrosAcervo);
    }

    @Test
    void deveListarSomenteInstituicoesPublicasEAtivas() {
        Biblioteca municipal = new Biblioteca(
                Biblioteca.NOME_PADRAO,
                Biblioteca.SLUG_PADRAO);
        municipal.publicar();
        when(bibliotecas.findAllByAtivaTrueAndVisibilidadeOrderByNomeAsc(
                VisibilidadeBiblioteca.PUBLICA))
                .thenReturn(List.of(municipal));

        var resultado = portal.listarPublicas();

        assertEquals(1, resultado.size());
        assertEquals(Biblioteca.NOME_PADRAO, resultado.getFirst().nome());
        assertEquals(Biblioteca.SLUG_PADRAO, resultado.getFirst().slug());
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
        when(bibliotecas.findBySlugAndAtivaTrueAndVisibilidade(
                Biblioteca.SLUG_PADRAO,
                VisibilidadeBiblioteca.PUBLICA))
                .thenReturn(Optional.of(municipal));

        var resultado = portal.localizarPublicaAtiva(Biblioteca.SLUG_PADRAO);

        assertEquals(Biblioteca.SLUG_PADRAO, resultado.orElseThrow().slug());
    }
}
