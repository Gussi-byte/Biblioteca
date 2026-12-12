package com.library.demo.catalogo.unitario;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.net.URI;
import java.time.Duration;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import com.library.demo.catalogo.dominio.TipoObra;
import com.library.demo.catalogo.infraestrutura.catalogoexterno.openlibrary.MapeadorCategoriasOpenLibrary;
import com.library.demo.catalogo.infraestrutura.catalogoexterno.openlibrary.OpenLibraryClient;
import com.library.demo.catalogo.infraestrutura.catalogoexterno.openlibrary.OpenLibraryCoverClient;
import com.library.demo.catalogo.infraestrutura.catalogoexterno.openlibrary.PropriedadesOpenLibrary;
import com.library.demo.compartilhado.excecao.ExcecaoRecursoNaoEncontrado;
import com.library.demo.compartilhado.excecao.ExcecaoServicoExternoIndisponivel;

/** Caracteriza a conversão JSON pelo adaptador real, usando apenas transporte simulado. */
class ContratoRespostasOpenLibraryTest {
    private MockRestServiceServer servidor;
    private OpenLibraryClient cliente;
    private PropriedadesOpenLibrary propriedades;

    @BeforeEach
    void preparar() {
        var construtor = RestClient.builder().baseUrl("https://openlibrary.org");
        servidor = MockRestServiceServer.bindTo(construtor).build();
        propriedades = new PropriedadesOpenLibrary();
        propriedades.setIntervaloMinimo(Duration.ZERO);
        var http = construtor.build();
        cliente = new OpenLibraryClient(http, propriedades, new MapeadorCategoriasOpenLibrary(),
                new OpenLibraryCoverClient(http, propriedades));
    }

    @ParameterizedTest
    @ValueSource(strings = {"numFound", "num_found"})
    void pesquisaPreservaTotaisEPaginaAoDescartarDocumentosSemIdentidadeOuTitulo(String campoTotal) {
        responder("/search.json", """
                {"%s":5,"ignorado":true,"docs":[
                    {"key":"/works/OL1M","title":"Identificador de edição"},
                    {"key":"/works/OL2W","title":"   "},
                    {"key":"/works/OL3W","title":"  Obra válida  "}
                ]}
                """.formatted(campoTotal));
        var pagina = cliente.pesquisarObras("Obra", 2, 2);
        assertEquals(5, pagina.totalItens());
        assertEquals(3, pagina.totalPaginas());
        assertEquals(2, pagina.pagina());
        assertEquals(2, pagina.tamanho());
        assertEquals(1, pagina.itens().size());
        assertEquals("OL3W", pagina.itens().getFirst().idExterno());
        assertEquals("Obra válida", pagina.itens().getFirst().titulo());
        servidor.verify();
    }

    @ParameterizedTest
    @ValueSource(strings = {"{\"numFound\":0}", "{\"numFound\":-4,\"docs\":null}", "{\"numFound\":0,\"docs\":[]}"})
    void camposAusentesENegativosDaPesquisaResultamEmPaginaVazia(String json) {
        responder("/search.json", json);
        var pagina = cliente.pesquisarObras("Obra", 0, 8);
        assertTrue(pagina.itens().isEmpty());
        assertEquals(0, pagina.totalItens());
        assertEquals(0, pagina.totalPaginas());
        servidor.verify();
    }

    @ParameterizedTest
    @ValueSource(strings = {"{}", "{\"docs\":[]}"})
    void pesquisaSemTotalObrigatorioMantemFalhaControlada(String json) {
        responder("/search.json", json);
        assertThrows(ExcecaoServicoExternoIndisponivel.class, () -> cliente.pesquisarObras("Obra", 0, 8));
        servidor.verify();
    }

    @Test
    void limitaTextosEAutoriaSemRepassarAssuntosLivresOuCapasInvalidas() {
        String autores = IntStream.range(0, 35).mapToObj(i -> "\"Autor " + i + "\"")
                .collect(Collectors.joining(","));
        responder("/search.json", """
                {"numFound":1,"docs":[{"key":"OL1W","title":"%s","subtitle":"%s",
                  "author_name":[null,"","  Autora repetida  ","Autora repetida",%s],
                  "subject":["periodicals","Love stories","Assunto desconhecido"],"cover_i":-1}]}
                """.formatted("T".repeat(300), "S".repeat(300), autores));
        var obra = cliente.pesquisarObras("Obra", 0, 8).itens().getFirst();
        assertEquals(255, obra.titulo().length());
        assertEquals(255, obra.subtitulo().length());
        assertEquals(30, obra.autores().size());
        assertEquals("Autora repetida", obra.autores().getFirst());
        assertEquals(obra.autores().size(), obra.autores().stream().distinct().count());
        assertEquals(TipoObra.REVISTA, obra.tipo());
        assertEquals(List.of("Romance"), obra.categoriasSugeridas());
        assertNull(obra.identificadorCapa());
        assertNull(obra.urlCapa());
        servidor.verify();
    }

    @ParameterizedTest
    @ValueSource(strings = {"\"**texto**\\n> fim\"", "{\"value\":\"**texto**\\n> fim\"}"})
    void normalizaDescricaoTextualOuObjeto(String descricao) {
        responder("/works/OL1W.json", "{\"title\":\"Obra\",\"description\":" + descricao + "}");
        assertEquals("texto\nfim", cliente.detalharObra("OL1W").descricao());
        servidor.verify();
    }

    @ParameterizedTest
    @ValueSource(strings = {"null", "7", "{\"value\":7}"})
    void formatosDeDescricaoNaoSuportadosNaoSaoRepassados(String descricao) {
        responder("/works/OL1W.json", "{\"title\":\"Obra\",\"description\":" + descricao + "}");
        assertNull(cliente.detalharObra("OL1W").descricao());
        servidor.verify();
    }

    @ParameterizedTest
    @ValueSource(strings = {"null", "{}", "{\"title\":\"  \"}"})
    void detalheSemTituloObrigatorioMantemFalhaControlada(String json) {
        responder("/works/OL1W.json", json);
        assertThrows(ExcecaoServicoExternoIndisponivel.class, () -> cliente.detalharObra("OL1W"));
        servidor.verify();
    }

    @Test
    void descricaoTemLimiteEEscolhePrimeiraCapaPositiva() {
        responder("/works/OL1W.json", """
                {"title":"Obra","description":"%s","covers":[null,-1,0,321,456]}
                """.formatted("x".repeat(10_100)));
        var obra = cliente.detalharObra("OL1W");
        assertEquals(10_000, obra.descricao().length());
        assertEquals("321", obra.identificadorCapa());
        servidor.verify();
    }

    @Test
    void edicoesPreservamPrioridadeDoIdiomaAnoEPreferenciasDeMetadados() {
        responder("/works/OL1W/editions.json", """
                {"size":5,"entries":[
                  {"key":"OL4M","title":"Inglês","publish_date":"2025","languages":[{"key":"/languages/eng"}]},
                  {"key":"OL2M","title":"Antiga","publish_date":"Publicado em 2000, reimpresso em 2010",
                   "languages":[null,{"key":"/languages/por"}],"publishers":["",null," Editora "],
                   "isbn_13":["",null],"isbn_10":[" ISBN-10 "],"edition_name":"Volume IV",
                   "series":["Volume II"],"pagination":"xii, 128 p."},
                  {"key":"OL3M","title":"Sem ano","languages":[{"key":"/languages/por"}]},
                  {"key":"OL5M","title":"Sem idioma ou ano"},
                  {"key":"OL1M","title":"Recente","publish_date":"2022","languages":[{"key":"/languages/por"}],
                   "number_of_pages":320,"pagination":"999 pages"}
                ]}
                """);
        var pagina = cliente.listarEdicoes("OL1W", 0, 10);
        assertEquals(List.of("OL1M", "OL2M", "OL3M", "OL4M", "OL5M"),
                pagina.itens().stream().map(edicao -> edicao.idExterno()).toList());
        var antiga = pagina.itens().get(1);
        assertEquals(2000, antiga.anoPublicacao());
        assertEquals("ISBN-10", antiga.isbn());
        assertEquals("Editora", antiga.editora());
        assertEquals("Volume IV", antiga.volume());
        assertEquals(128, antiga.quantidadePaginas());
        assertEquals(320, pagina.itens().getFirst().quantidadePaginas());
        servidor.verify();
    }

    @ParameterizedTest
    @CsvSource({"fre,Francês,hardback,Capa dura", "fra,Francês,e-book,Livro digital",
            "eng,Inglês,mass market paperback,Brochura de bolso", "xyz,Outro,Personalizado,Personalizado"})
    void traduzIdiomaEFormatoPreservandoValoresDesconhecidos(String idioma, String nomeIdioma,
            String formato, String nomeFormato) {
        responder("/works/OL1W/editions.json", """
                {"num_found":1,"entries":[{"key":"OL1M","title":"Obra",
                 "languages":[{"key":"/languages/%s"}],"physical_format":"%s"}]}
                """.formatted(idioma, formato));
        var edicao = cliente.listarEdicoes("OL1W", 0, 10).itens().getFirst();
        assertEquals(nomeIdioma, edicao.idioma());
        assertEquals(nomeFormato, edicao.formato());
        servidor.verify();
    }

    @ParameterizedTest
    @CsvSource({"OL999W,OL1M", "OL1W,OL2M"})
    void detalheDaEdicaoExigeVinculoEIdentidadeConfirmados(String obra, String edicao) {
        responder("/books/OL1M.json", """
                {"key":"%s","title":"Obra","works":[{"key":"/works/%s"}]}
                """.formatted(edicao, obra));
        if (obra.equals("OL999W")) {
            assertThrows(ExcecaoRecursoNaoEncontrado.class, () -> cliente.detalharEdicao("OL1W", "OL1M"));
        } else {
            assertThrows(ExcecaoServicoExternoIndisponivel.class, () -> cliente.detalharEdicao("OL1W", "OL1M"));
        }
        servidor.verify();
    }

    @Test
    void urlsDeSaidaUsamConfiguracaoAtualSemAceitarUrlsDoDocumento() {
        propriedades.setUrlBase(URI.create("https://obras.exemplo.test"));
        propriedades.setUrlCapas(URI.create("https://capas.exemplo.test"));
        responder("/search.json", """
                {"numFound":1,"docs":[{"key":"OL1W","title":"Obra","cover_i":7,
                 "url":"https://destino-nao-confiavel.invalid"}]}
                """);
        var obra = cliente.pesquisarObras("Obra", 0, 8).itens().getFirst();
        assertEquals("https://obras.exemplo.test/works/OL1W", obra.urlFonte());
        assertEquals("https://capas.exemplo.test/b/id/7-M.jpg?default=false", obra.urlCapa());
        servidor.verify();
    }

    @Test
    void totalMuitoGrandeNaoEstouraNumeroDePaginas() {
        responder("/search.json", "{\"numFound\":" + Long.MAX_VALUE + ",\"docs\":[]}");
        var pagina = cliente.pesquisarObras("Obra", 0, 1);
        assertEquals(Long.MAX_VALUE, pagina.totalItens());
        assertEquals(Integer.MAX_VALUE, pagina.totalPaginas());
        servidor.verify();
    }

    private void responder(String caminho, String json) {
        servidor.expect(requisicao -> assertEquals(caminho, requisicao.getURI().getPath()))
                .andRespond(withSuccess(json, MediaType.APPLICATION_JSON));
    }
}
