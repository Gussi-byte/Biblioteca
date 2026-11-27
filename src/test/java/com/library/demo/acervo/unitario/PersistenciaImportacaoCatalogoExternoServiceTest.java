package com.library.demo.acervo.unitario;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.never;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import com.library.demo.acervo.aplicacao.PersistenciaImportacaoCatalogoExternoService;
import com.library.demo.acervo.aplicacao.dto.item.ItemAcervoCriacaoRequest;
import com.library.demo.acervo.capa.ArmazenamentoCapaService;
import com.library.demo.acervo.compatibilidade.Obra;
import com.library.demo.acervo.compatibilidade.ObraService;
import com.library.demo.acervo.dominio.CondicaoExemplar;
import com.library.demo.acervo.dominio.RegistroAcervo;
import com.library.demo.acervo.persistencia.RegistroAcervoRepository;
import com.library.demo.biblioteca.dominio.Biblioteca;
import com.library.demo.catalogo.aplicacao.dto.externo.CapaExternaResponse;
import com.library.demo.catalogo.aplicacao.dto.externo.EdicaoExternaResumoResponse;
import com.library.demo.catalogo.aplicacao.dto.externo.ObraExternaDetalheResponse;
import com.library.demo.catalogo.dominio.Edicao;
import com.library.demo.catalogo.dominio.ObraBibliografica;
import com.library.demo.catalogo.dominio.ReferenciaCatalogoExterno;
import com.library.demo.catalogo.dominio.TipoObra;
import com.library.demo.catalogo.dominio.TipoRecursoCatalogoExterno;
import com.library.demo.catalogo.persistencia.ReferenciaCatalogoExternoRepository;
import com.library.demo.integracao.aplicacao.ConsultaIntegracaoExternaService;
import com.library.demo.integracao.dominio.CodigoIntegracaoExterna;
import com.library.demo.integracao.dominio.IntegracaoExterna;
import com.library.demo.integracao.dominio.TipoIntegracaoExterna;

/** Confere a montagem do acervo importado e o reaproveitamento de referências externas. */
@ExtendWith(MockitoExtension.class)
class PersistenciaImportacaoCatalogoExternoServiceTest {

        @Mock
        ObraService obras;
        @Mock
        RegistroAcervoRepository registros;
        @Mock
        ReferenciaCatalogoExternoRepository referencias;
        @Mock
        ConsultaIntegracaoExternaService integracoes;
        @Mock
        ArmazenamentoCapaService armazenamentoCapas;

        @Test
        void deveCriarCatalogoAcervoExemplarEReferenciasNaMesmaOperacao() {
                IntegracaoExterna integracao = new IntegracaoExterna(
                                CodigoIntegracaoExterna.OPEN_LIBRARY,
                                TipoIntegracaoExterna.CATALOGO,
                                "Open Library");
                Biblioteca biblioteca = new Biblioteca("Biblioteca Municipal", "municipal");
                ReflectionTestUtils.setField(biblioteca, "id", 7L);
                Obra legado = new Obra();
                legado.setTitulo("Dom Casmurro");
                legado.associarBiblioteca(biblioteca);
                ReflectionTestUtils.setField(legado, "id", 31L);

                ObraBibliografica obraLocal = ObraBibliografica.nova(
                                "Dom Casmurro",
                                null,
                                null,
                                TipoObra.LIVRO,
                                List.of(),
                                List.of());
                ReflectionTestUtils.setField(obraLocal, "id", 41L);
                Edicao edicaoLocal = Edicao.nova(
                                obraLocal,
                                1998,
                                "Editora Brasileira",
                                "9780000000001",
                                "2ª edição",
                                null,
                                "Português",
                                256);
                ReflectionTestUtils.setField(edicaoLocal, "id", 51L);
                RegistroAcervo registro = RegistroAcervo.vincular(legado, edicaoLocal);

                when(integracoes.exigirAtiva(CodigoIntegracaoExterna.OPEN_LIBRARY))
                                .thenReturn(integracao);
                when(referencias
                                .findByIntegracaoExternaCodigoAndTipoRecursoAndIdentificadorExterno(
                                                eq(CodigoIntegracaoExterna.OPEN_LIBRARY),
                                                any(TipoRecursoCatalogoExterno.class),
                                                any(String.class)))
                                .thenReturn(Optional.empty());
                when(obras.salvarComRelacionamentos(
                                eq(legado),
                                eq("Machado de Assis"),
                                eq("Romance"),
                                isNull(),
                                any(ItemAcervoCriacaoRequest.class)))
                                .thenReturn(legado);
                when(registros.findByObraLegadaIdAndBibliotecaId(31L, 7L))
                                .thenReturn(Optional.of(registro));
                when(armazenamentoCapas.salvarCapaExterna(
                                any(byte[].class),
                                eq("open-library-456.jpg"),
                                eq("image/jpeg")))
                                .thenReturn("capa-importada.jpg");

                ItemAcervoCriacaoRequest dadosLocais = new ItemAcervoCriacaoRequest(
                                null,
                                null,
                                null,
                                "TOMBO-1",
                                CondicaoExemplar.BOM,
                                "Estante A",
                                null);
                service().importarOpenLibrary(
                                obraExterna(),
                                edicaoExterna(),
                                new CapaExternaResponse(
                                                "open-library-456.jpg",
                                                "image/jpeg",
                                                new byte[] { 1, 2, 3 }),
                                legado,
                                "Machado de Assis",
                                "Romance",
                                null,
                                dadosLocais);

                ArgumentCaptor<ItemAcervoCriacaoRequest> complemento = ArgumentCaptor
                                .forClass(ItemAcervoCriacaoRequest.class);
                verify(obras).salvarComRelacionamentos(
                                eq(legado),
                                eq("Machado de Assis"),
                                eq("Romance"),
                                isNull(),
                                complemento.capture());
                assertNull(complemento.getValue().obraBibliograficaId());
                assertNull(complemento.getValue().edicaoCatalogoId());
                assertEquals("Editora Brasileira", complemento.getValue().editora());
                assertEquals("TOMBO-1", complemento.getValue().codigoTombo());
                assertEquals("capa-importada.jpg", legado.getNomeArquivoCapa());
                assertEquals("Edição comentada", legado.getSubtitulo());
                assertEquals("Volume II", legado.getVolume());

                ArgumentCaptor<ReferenciaCatalogoExterno> referenciasCriadas = ArgumentCaptor
                                .forClass(ReferenciaCatalogoExterno.class);
                verify(referencias, times(2)).save(referenciasCriadas.capture());
                assertEquals(
                                List.of(
                                                TipoRecursoCatalogoExterno.OBRA,
                                                TipoRecursoCatalogoExterno.EDICAO),
                                referenciasCriadas.getAllValues().stream()
                                                .map(referencia -> referencia.getTipoRecurso())
                                                .toList());
                assertEquals("123", referenciasCriadas.getAllValues().getFirst()
                                .getIdentificadorCapa());
                assertEquals("456", referenciasCriadas.getAllValues().getLast()
                                .getIdentificadorCapa());
        }

        @Test
        void deveReutilizarObraEEdicaoJaConhecidasPeloIdentificadorExterno() {
                IntegracaoExterna integracao = new IntegracaoExterna(
                                CodigoIntegracaoExterna.OPEN_LIBRARY,
                                TipoIntegracaoExterna.CATALOGO,
                                "Open Library");
                ObraBibliografica obraLocal = ObraBibliografica.nova(
                                "Dom Casmurro",
                                null,
                                null,
                                TipoObra.LIVRO,
                                List.of(),
                                List.of());
                ReflectionTestUtils.setField(obraLocal, "id", 41L);
                Edicao edicaoLocal = Edicao.nova(
                                obraLocal,
                                1998,
                                "Editora Brasileira",
                                "9780000000001",
                                "2ª edição",
                                null,
                                "Português",
                                256);
                ReflectionTestUtils.setField(edicaoLocal, "id", 51L);
                ReferenciaCatalogoExterno referenciaObra = ReferenciaCatalogoExterno.paraObra(
                                integracao,
                                "OL123W",
                                "123",
                                obraLocal);
                ReferenciaCatalogoExterno referenciaEdicao = ReferenciaCatalogoExterno.paraEdicao(
                                integracao,
                                "OL456M",
                                "456",
                                edicaoLocal);
                Biblioteca biblioteca = new Biblioteca("Biblioteca Municipal", "municipal");
                ReflectionTestUtils.setField(biblioteca, "id", 7L);
                Obra legado = new Obra();
                legado.setTitulo("Dom Casmurro");
                legado.associarBiblioteca(biblioteca);
                ReflectionTestUtils.setField(legado, "id", 31L);
                RegistroAcervo registro = RegistroAcervo.vincular(legado, edicaoLocal);

                when(integracoes.exigirAtiva(CodigoIntegracaoExterna.OPEN_LIBRARY))
                                .thenReturn(integracao);
                when(referencias
                                .findByIntegracaoExternaCodigoAndTipoRecursoAndIdentificadorExterno(
                                                CodigoIntegracaoExterna.OPEN_LIBRARY,
                                                TipoRecursoCatalogoExterno.OBRA,
                                                "OL123W"))
                                .thenReturn(Optional.of(referenciaObra));
                when(referencias
                                .findByIntegracaoExternaCodigoAndTipoRecursoAndIdentificadorExterno(
                                                CodigoIntegracaoExterna.OPEN_LIBRARY,
                                                TipoRecursoCatalogoExterno.EDICAO,
                                                "OL456M"))
                                .thenReturn(Optional.of(referenciaEdicao));
                when(obras.salvarComRelacionamentos(
                                eq(legado),
                                eq("Machado de Assis"),
                                eq("Romance"),
                                isNull(),
                                any(ItemAcervoCriacaoRequest.class)))
                                .thenReturn(legado);
                when(registros.findByObraLegadaIdAndBibliotecaId(31L, 7L))
                                .thenReturn(Optional.of(registro));

                service().importarOpenLibrary(
                                obraExterna(),
                                edicaoExterna(),
                                null,
                                legado,
                                "Machado de Assis",
                                "Romance",
                                null,
                                ItemAcervoCriacaoRequest.compatibilidadeLegada());

                ArgumentCaptor<ItemAcervoCriacaoRequest> complemento = ArgumentCaptor
                                .forClass(ItemAcervoCriacaoRequest.class);
                verify(obras).salvarComRelacionamentos(
                                eq(legado),
                                eq("Machado de Assis"),
                                eq("Romance"),
                                isNull(),
                                complemento.capture());
                assertEquals(41L, complemento.getValue().obraBibliograficaId());
                assertEquals(51L, complemento.getValue().edicaoCatalogoId());
                verify(referencias, never()).save(any(ReferenciaCatalogoExterno.class));
        }

        private PersistenciaImportacaoCatalogoExternoService service() {
                return new PersistenciaImportacaoCatalogoExternoService(
                                obras,
                                registros,
                                referencias,
                                integracoes,
                                armazenamentoCapas);
        }

        private ObraExternaDetalheResponse obraExterna() {
                return new ObraExternaDetalheResponse(
                                "OL123W",
                                "Dom Casmurro",
                                null,
                                "Romance brasileiro.",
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
                                "Edição comentada",
                                "Editora Brasileira",
                                "9780000000001",
                                "2ª edição",
                                "Volume II",
                                1998,
                                "Português",
                                "Brochura",
                                256,
                                "456",
                                "https://covers.openlibrary.org/b/id/456-M.jpg?default=false",
                                "https://openlibrary.org/books/OL456M");
        }
}
