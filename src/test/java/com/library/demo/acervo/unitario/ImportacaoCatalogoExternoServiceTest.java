package com.library.demo.acervo.unitario;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

import com.library.demo.acervo.aplicacao.ImportacaoCatalogoExternoService;
import com.library.demo.acervo.aplicacao.PersistenciaImportacaoCatalogoExternoService;
import com.library.demo.acervo.aplicacao.dto.item.ItemAcervoCriacaoRequest;
import com.library.demo.acervo.compatibilidade.Obra;
import com.library.demo.catalogo.aplicacao.ConsultaCatalogoExternoService;
import com.library.demo.catalogo.aplicacao.dto.externo.CapaExternaResponse;
import com.library.demo.catalogo.aplicacao.dto.externo.EdicaoExternaResumoResponse;
import com.library.demo.catalogo.aplicacao.dto.externo.ObraExternaDetalheResponse;
import com.library.demo.catalogo.dominio.TipoObra;

/** Confere a escolha da capa e a importação do catálogo externo com colaboradores simulados. */
@ExtendWith(MockitoExtension.class)
class ImportacaoCatalogoExternoServiceTest {

        @Mock
        ConsultaCatalogoExternoService catalogo;
        @Mock
        PersistenciaImportacaoCatalogoExternoService persistencia;

        @Test
        void deveBaixarCapaDaEdicaoConfirmadaAntesDePersistir() {
                ObraExternaDetalheResponse obraExterna = obraExterna();
                EdicaoExternaResumoResponse edicaoExterna = edicaoExterna();
                CapaExternaResponse capa = new CapaExternaResponse(
                                "open-library-456.jpg",
                                "image/jpeg",
                                new byte[] { 1, 2, 3 });
                Obra entrada = new Obra();
                Obra resultado = new Obra();
                when(catalogo.detalhar("OL123W")).thenReturn(obraExterna);
                when(catalogo.detalharEdicao("OL123W", "OL456M"))
                                .thenReturn(edicaoExterna);
                when(catalogo.baixarCapa("456")).thenReturn(capa);
                when(persistencia.importarOpenLibrary(
                                eq(obraExterna),
                                eq(edicaoExterna),
                                eq(capa),
                                eq(entrada),
                                eq("Machado de Assis"),
                                eq("Romance"),
                                isNull(),
                                any(ItemAcervoCriacaoRequest.class)))
                                .thenReturn(resultado);

                Obra importada = service().importarOpenLibrary(
                                "OL123W",
                                "OL456M",
                                entrada,
                                "Machado de Assis",
                                "Romance",
                                null,
                                ItemAcervoCriacaoRequest.compatibilidadeLegada());

                assertSame(resultado, importada);
                verify(catalogo).baixarCapa("456");
        }

        @Test
        void devePriorizarArquivoEnviadoPeloBibliotecario() {
                ObraExternaDetalheResponse obraExterna = obraExterna();
                EdicaoExternaResumoResponse edicaoExterna = edicaoExterna();
                MockMultipartFile arquivo = new MockMultipartFile(
                                "arquivoCapa",
                                "capa.jpg",
                                "image/jpeg",
                                new byte[] { 1 });
                when(catalogo.detalhar("OL123W")).thenReturn(obraExterna);
                when(catalogo.detalharEdicao("OL123W", "OL456M"))
                                .thenReturn(edicaoExterna);

                service().importarOpenLibrary(
                                "OL123W",
                                "OL456M",
                                new Obra(),
                                null,
                                null,
                                arquivo,
                                ItemAcervoCriacaoRequest.compatibilidadeLegada());

                verify(catalogo, never()).baixarCapa(any());
                verify(persistencia).importarOpenLibrary(
                                eq(obraExterna),
                                eq(edicaoExterna),
                                isNull(),
                                any(Obra.class),
                                isNull(),
                                isNull(),
                                eq(arquivo),
                                any(ItemAcervoCriacaoRequest.class));
        }

        private ImportacaoCatalogoExternoService service() {
                return new ImportacaoCatalogoExternoService(catalogo, persistencia);
        }

        private ObraExternaDetalheResponse obraExterna() {
                return new ObraExternaDetalheResponse(
                                "OL123W",
                                "Dom Casmurro",
                                null,
                                null,
                                TipoObra.LIVRO,
                                1899,
                                List.of("Romance"),
                                "123",
                                "https://covers.openlibrary.org/b/id/123-M.jpg?default=false",
                                "https://openlibrary.org/works/OL123W");
        }

        private EdicaoExternaResumoResponse edicaoExterna() {
                return new EdicaoExternaResumoResponse(
                                "OL456M",
                                "OL123W",
                                "Dom Casmurro",
                                null,
                                "Editora Brasileira",
                                "9780000000001",
                                null,
                                null,
                                2019,
                                "Português",
                                "Brochura",
                                208,
                                "456",
                                "https://covers.openlibrary.org/b/id/456-M.jpg?default=false",
                                "https://openlibrary.org/books/OL456M");
        }
}
