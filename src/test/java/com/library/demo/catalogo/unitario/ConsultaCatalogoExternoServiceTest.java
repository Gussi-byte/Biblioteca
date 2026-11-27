package com.library.demo.catalogo.unitario;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.library.demo.catalogo.aplicacao.CatalogoExternoGateway;
import com.library.demo.catalogo.aplicacao.ConsultaCatalogoExternoService;
import com.library.demo.catalogo.aplicacao.dto.PaginaResponse;
import com.library.demo.catalogo.aplicacao.dto.externo.ObraExternaResumoResponse;
import com.library.demo.catalogo.aplicacao.dto.externo.EdicaoExternaResumoResponse;
import com.library.demo.integracao.aplicacao.ConsultaIntegracaoExternaService;
import com.library.demo.integracao.dominio.CodigoIntegracaoExterna;

/** Confere limites de pesquisa e identificadores aceitos nas consultas externas. */
@ExtendWith(MockitoExtension.class)
class ConsultaCatalogoExternoServiceTest {

        @Mock
        private CatalogoExternoGateway gateway;

        @Mock
        private ConsultaIntegracaoExternaService integracoesExternas;

        private ConsultaCatalogoExternoService consulta;

        @BeforeEach
        void preparar() {
                consulta = new ConsultaCatalogoExternoService(gateway, integracoesExternas);
        }

        @Test
        void deveNormalizarPaginacaoEEncaminharTermoSeguro() {
                PaginaResponse<ObraExternaResumoResponse> esperado = new PaginaResponse<>(List.of(), 0, 8, 0, 0);
                when(gateway.pesquisarObras("Dom Casmurro", 0, 8))
                                .thenReturn(esperado);

                assertEquals(esperado, consulta.pesquisar("  Dom Casmurro  ", null, null));
                verify(integracoesExternas).exigirAtiva(
                                CodigoIntegracaoExterna.OPEN_LIBRARY);
                verify(gateway).pesquisarObras("Dom Casmurro", 0, 8);
        }

        @Test
        void deveRecusarEntradaLivreForaDosLimites() {
                assertThrows(
                                IllegalArgumentException.class,
                                () -> consulta.pesquisar(" ", 0, 8));
                assertThrows(
                                IllegalArgumentException.class,
                                () -> consulta.pesquisar("titulo\nforjado", 0, 8));
                assertThrows(
                                IllegalArgumentException.class,
                                () -> consulta.pesquisar("livro", -1, 8));
                assertThrows(
                                IllegalArgumentException.class,
                                () -> consulta.pesquisar("livro", 1001, 8));
                assertThrows(
                                IllegalArgumentException.class,
                                () -> consulta.pesquisar("livro", 0, 21));
        }

        @Test
        void deveAceitarPesquisaCurtaQueSeraRestritaAoTitulo() {
                PaginaResponse<ObraExternaResumoResponse> esperado = new PaginaResponse<>(List.of(), 0, 8, 0, 0);
                when(gateway.pesquisarObras("M", 0, 8)).thenReturn(esperado);

                assertEquals(esperado, consulta.pesquisar("M", 0, 8));

                verify(gateway).pesquisarObras("M", 0, 8);
        }

        @Test
        void deveAceitarSomenteIdentificadorDeObraOpenLibrary() {
                assertThrows(
                                IllegalArgumentException.class,
                                () -> consulta.listarEdicoes("../books/OL1M", 0, 8));
                assertThrows(
                                IllegalArgumentException.class,
                                () -> consulta.listarEdicoes("OL123M", 0, 8));
        }

        @Test
        void deveConfirmarEdicaoSomenteComIdentificadoresValidos() {
                EdicaoExternaResumoResponse esperada = new EdicaoExternaResumoResponse(
                                "OL456M",
                                "OL123W",
                                "Dom Casmurro",
                                null,
                                null,
                                null,
                                null,
                                null,
                                null,
                                "Português",
                                null,
                                null,
                                null,
                                null,
                                null);
                when(gateway.detalharEdicao("OL123W", "OL456M"))
                                .thenReturn(esperada);

                assertEquals(
                                esperada,
                                consulta.detalharEdicao("OL123W", "OL456M"));
                verify(integracoesExternas).exigirAtiva(
                                CodigoIntegracaoExterna.OPEN_LIBRARY);

                assertThrows(
                                IllegalArgumentException.class,
                                () -> consulta.detalharEdicao("OL123W", "OL456W"));
        }

        @Test
        void deveRecusarIdentificadorDeCapaQueNaoSejaNumerico() {
                assertThrows(
                                IllegalArgumentException.class,
                                () -> consulta.baixarCapa("../../segredo"));
                assertThrows(
                                IllegalArgumentException.class,
                                () -> consulta.baixarCapa("0"));
        }
}
