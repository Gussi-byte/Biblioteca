package com.library.demo.catalogo.unitario;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Duration;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.client.RestClient;

import com.library.demo.acervo.aplicacao.ImportacaoCatalogoExternoService;
import com.library.demo.acervo.aplicacao.PersistenciaImportacaoCatalogoExternoService;
import com.library.demo.acervo.aplicacao.dto.item.ItemAcervoCriacaoRequest;
import com.library.demo.acervo.compatibilidade.Obra;
import com.library.demo.catalogo.aplicacao.ConsultaCatalogoExternoService;
import com.library.demo.catalogo.aplicacao.dto.PaginaResponse;
import com.library.demo.catalogo.aplicacao.dto.externo.EdicaoExternaResumoResponse;
import com.library.demo.catalogo.aplicacao.dto.externo.ObraExternaResumoResponse;
import com.library.demo.catalogo.infraestrutura.catalogoexterno.openlibrary.MapeadorCategoriasOpenLibrary;
import com.library.demo.catalogo.infraestrutura.catalogoexterno.openlibrary.OpenLibraryClient;
import com.library.demo.catalogo.infraestrutura.catalogoexterno.openlibrary.OpenLibraryCoverClient;
import com.library.demo.catalogo.infraestrutura.catalogoexterno.openlibrary.PropriedadesOpenLibrary;
import com.library.demo.catalogo.web.controller.CatalogoExternoRestController;
import com.library.demo.compartilhado.excecao.ExcecaoServicoExternoIndisponivel;
import com.library.demo.compartilhado.web.ManipuladorExcecoesApi;
import com.library.demo.integracao.aplicacao.ConsultaIntegracaoExternaService;

/** Usa JSON e adaptador reais; simula somente o transporte e a fronteira de persistência. */
class ResilienciaOpenLibraryTest {
    private MockRestServiceServer servidor;
    private OpenLibraryClient cliente;

    @BeforeEach
    void preparar() {
        var construtor = RestClient.builder().baseUrl("https://openlibrary.org");
        servidor = MockRestServiceServer.bindTo(construtor).build();
        var propriedades = new PropriedadesOpenLibrary();
        propriedades.setIntervaloMinimo(Duration.ZERO);
        var http = construtor.build();
        cliente = new OpenLibraryClient(http, propriedades, new MapeadorCategoriasOpenLibrary(),
                new OpenLibraryCoverClient(http, propriedades));
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void listaComApenasNuloFalhaComoCatalogoIndisponivel(boolean edicoes) {
        responder(caminho(edicoes), paginaJson(edicoes, "[null]", 1));
        assertThrows(ExcecaoServicoExternoIndisponivel.class, () -> consultar(edicoes, 0));
        servidor.verify();
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void paginaMistaPreservaTotalRecorteEOrdenacaoDosRegistrosValidos(boolean edicoes) {
        String registros = edicoes ? """
                [null,{"key":"OL2M","title":"Inglês","publish_date":"1999","languages":[{"key":"/languages/eng"}]},
                 {},{"key":"OL3M","title":" "},
                 {"key":"OL1M","title":"Português","publish_date":"2022","languages":[{"key":"/languages/por"}]},null]
                """ : """
                [null,{"key":"OL2W","title":"Segunda"},{"key":"OL9M","title":"Identidade errada"},
                 {"key":"OL3W","title":" "},{"key":"OL1W","title":"Primeira"},null]
                """;
        responder(caminho(edicoes), paginaJson(edicoes, registros, 23));
        var pagina = consultar(edicoes, 2);
        assertEquals(23, pagina.totalItens());
        assertEquals(3, pagina.totalPaginas());
        assertEquals(2, pagina.pagina());
        assertEquals(8, pagina.tamanho());
        assertEquals(edicoes ? List.of("OL1M", "OL2M") : List.of("OL2W", "OL1W"),
                pagina.itens().stream().map(this::id).toList());
        servidor.verify();
    }

    @ParameterizedTest
    @MethodSource("respostasInvalidas")
    void respostaInvalidaNaoSeTornaAusenciaDeResultados(boolean edicoes, String json) {
        responder(caminho(edicoes), json);
        assertThrows(ExcecaoServicoExternoIndisponivel.class, () -> consultar(edicoes, 0));
        servidor.verify();
    }

    static Stream<Arguments> respostasInvalidas() {
        return Stream.of(false, true).flatMap(edicoes -> Stream.of("", "null", "{}",
                paginaJson(edicoes, null, 3), paginaJson(edicoes, "null", 3),
                paginaJson(edicoes, "[{}]", 3),
                paginaJson(edicoes, "[null,{\"key\":\"INVALIDO\",\"title\":\"Sem identidade\"}]", 3),
                paginaJson(edicoes, "7", 3))
                .map(json -> Arguments.of(edicoes, json)));
    }

    @ParameterizedTest
    @MethodSource("paginasRealmenteVazias")
    void zeroRegistrosContinuaVazioLegitimo(boolean edicoes, String json) {
        responder(caminho(edicoes), json);
        var pagina = consultar(edicoes, 0);
        assertTrue(pagina.itens().isEmpty());
        assertEquals(0, pagina.totalItens());
        assertEquals(0, pagina.totalPaginas());
        servidor.verify();
    }

    static Stream<Arguments> paginasRealmenteVazias() {
        return Stream.of(false, true).flatMap(edicoes -> Stream.of(
                paginaJson(edicoes, null, 0), paginaJson(edicoes, "null", 0), paginaJson(edicoes, "[]", 0))
                .map(json -> Arguments.of(edicoes, json)));
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void recorteVazioAlemDaUltimaPaginaMantemTotalDoProvedor(boolean edicoes) {
        responder(caminho(edicoes), paginaJson(edicoes, "[]", 5));
        var pagina = consultar(edicoes, 1);
        assertTrue(pagina.itens().isEmpty());
        assertEquals(5, pagina.totalItens());
        assertEquals(1, pagina.totalPaginas());
        assertEquals(1, pagina.pagina());
        servidor.verify();
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void consultaPosteriorPodeRecuperarSemRepeticaoAutomatica(boolean edicoes) {
        responder(caminho(edicoes), paginaJson(edicoes, "[null]", 1));
        String item = edicoes ? "{\"key\":\"OL1M\",\"title\":\"Edição\"}"
                : "{\"key\":\"OL1W\",\"title\":\"Obra\"}";
        responder(caminho(edicoes), paginaJson(edicoes, "[" + item + "]", 1));
        assertThrows(ExcecaoServicoExternoIndisponivel.class, () -> consultar(edicoes, 0));
        assertEquals(1, consultar(edicoes, 0).itens().size());
        servidor.verify();
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void apiTraduzFalhaRealDeMapeamentoPara503SemInventarListaVazia(boolean edicoes) throws Exception {
        responder(caminho(edicoes), paginaJson(edicoes, "[null]", 1));
        var mvc = MockMvcBuilders.standaloneSetup(new CatalogoExternoRestController(servico()))
                .setControllerAdvice(new ManipuladorExcecoesApi()).build();
        String rota = "/api/admin/acervo/catalogo-externo/open-library/obras"
                + (edicoes ? "/OL1W/edicoes" : "");
        mvc.perform(get(rota).param("termo", "Obra"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.codigo").value("CATALOGO_INDISPONIVEL"))
                .andExpect(jsonPath("$.detail").value("O catálogo externo está temporariamente indisponível."))
                .andExpect(jsonPath("$.itens").doesNotExist());
        servidor.verify();
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "null"})
    void detalheDeEdicaoAusenteInterrompeImportacaoAntesDePersistirOuBaixarCapa(String json) {
        responder("/works/OL1W.json", "{\"title\":\"Obra\",\"covers\":[7]}");
        responder("/books/OL1M.json", json);
        var persistencia = mock(PersistenciaImportacaoCatalogoExternoService.class);
        var importacao = new ImportacaoCatalogoExternoService(servico(), persistencia);
        assertThrows(ExcecaoServicoExternoIndisponivel.class,
                () -> importacao.importarOpenLibrary("OL1W", "OL1M", new Obra(), null, null, null,
                        ItemAcervoCriacaoRequest.compatibilidadeLegada()));
        verifyNoInteractions(persistencia);
        servidor.verify();
    }

    private ConsultaCatalogoExternoService servico() {
        return new ConsultaCatalogoExternoService(cliente, mock(ConsultaIntegracaoExternaService.class));
    }

    private PaginaResponse<?> consultar(boolean edicoes, int pagina) {
        return edicoes ? cliente.listarEdicoes("OL1W", pagina, 8) : cliente.pesquisarObras("Obra", pagina, 8);
    }

    private String id(Object item) {
        return item instanceof ObraExternaResumoResponse obra ? obra.idExterno()
                : ((EdicaoExternaResumoResponse) item).idExterno();
    }

    private static String caminho(boolean edicoes) {
        return edicoes ? "/works/OL1W/editions.json" : "/search.json";
    }

    private static String paginaJson(boolean edicoes, String lista, long total) {
        return "{\"" + (edicoes ? "size" : "numFound") + "\":" + total
                + (lista == null ? "" : ",\"" + (edicoes ? "entries" : "docs") + "\":" + lista) + "}";
    }

    private void responder(String caminho, String json) {
        servidor.expect(requisicao -> assertEquals(caminho, requisicao.getURI().getPath()))
                .andRespond(withSuccess(json, MediaType.APPLICATION_JSON));
    }
}
