package com.library.demo.catalogo.unitario;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withTooManyRequests;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.net.URI;
import java.time.Duration;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import com.library.demo.catalogo.infraestrutura.catalogoexterno.openlibrary.MapeadorCategoriasOpenLibrary;
import com.library.demo.catalogo.infraestrutura.catalogoexterno.openlibrary.OpenLibraryClient;
import com.library.demo.catalogo.infraestrutura.catalogoexterno.openlibrary.OpenLibraryCoverClient;
import com.library.demo.catalogo.infraestrutura.catalogoexterno.openlibrary.PropriedadesOpenLibrary;
import com.library.demo.compartilhado.excecao.ExcecaoServicoExternoIndisponivel;

/** Confere requisições e respostas da Open Library com transporte HTTP simulado, sem rede externa. */
class OpenLibraryClientTest {

        private MockRestServiceServer servidor;
        private OpenLibraryClient cliente;
        private PropriedadesOpenLibrary propriedades;

        @BeforeEach
        void preparar() {
                RestClient.Builder construtor = RestClient.builder()
                                .baseUrl("https://openlibrary.org");
                servidor = MockRestServiceServer.bindTo(construtor).build();
                propriedades = new PropriedadesOpenLibrary();
                propriedades.setIntervaloMinimo(Duration.ZERO);
                RestClient clienteHttp = construtor.build();
                cliente = new OpenLibraryClient(
                                clienteHttp,
                                propriedades,
                                new MapeadorCategoriasOpenLibrary(),
                                new OpenLibraryCoverClient(clienteHttp, propriedades));
        }

        @Test
        void deveProjetarPesquisaSemRepassarAssuntosLivres() {
                servidor.expect(requisicao -> {
                        assertEquals("/search.json", requisicao.getURI().getPath());
                        String consulta = requisicao.getURI().getQuery();
                        assertTrue(consulta.contains("q=Dom"));
                        assertTrue(consulta.contains("Casmurro"));
                        assertTrue(consulta.contains("lang=pt"));
                        assertTrue(consulta.contains("limit=8"));
                }).andRespond(withSuccess("""
                                {
                                  "numFound": 1,
                                  "docs": [{
                                    "key": "/works/OL123W",
                                    "title": "Dom Casmurro",
                                    "subtitle": "Edi\u00e7\u00e3o comentada",
                                    "author_name": ["Machado de Assis"],
                                    "first_publish_year": 1899,
                                    "edition_count": 42,
                                    "subject": ["Brazil -- History", "Love stories", "Married people"],
                                    "cover_i": 987
                                  }]
                                }
                                """, MediaType.APPLICATION_JSON));

                var pagina = cliente.pesquisarObras("Dom Casmurro", 0, 8);

                assertEquals(1, pagina.totalItens());
                assertEquals("OL123W", pagina.itens().getFirst().idExterno());
                assertEquals(
                                java.util.List.of("Hist\u00f3rico", "Romance"),
                                pagina.itens().getFirst().categoriasSugeridas());
                assertEquals(
                                "https://covers.openlibrary.org/b/id/987-M.jpg?default=false",
                                pagina.itens().getFirst().urlCapa());
                servidor.verify();
        }

        @Test
        void deveMapearEPriorizarEdicaoEmPortugues() {
                servidor.expect(requisicao -> {
                        assertEquals(
                                        "/works/OL123W/editions.json",
                                        requisicao.getURI().getPath());
                        assertTrue(requisicao.getURI().getQuery().contains("limit=10"));
                }).andRespond(withSuccess("""
                                {
                                  "size": 2,
                                  "entries": [
                                    {
                                      "key": "/books/OL2M",
                                      "title": "Dom Casmurro",
                                      "publishers": ["Foreign Publisher"],
                                      "publish_date": "2005",
                                      "languages": [{"key": "/languages/eng"}]
                                    },
                                    {
                                      "key": "/books/OL1M",
                                      "title": "Dom Casmurro",
                                      "publishers": ["Editora Brasileira"],
                                      "isbn_13": ["9780000000001"],
                                      "edition_name": "2\u00aa edi\u00e7\u00e3o, Volume II",
                                      "publish_date": "S\u00e3o Paulo, 1998",
                                      "languages": [{"key": "/languages/por"}],
                                      "physical_format": "paperback",
                                      "pagination": "256 pages",
                                      "covers": [321]
                                    }
                                  ]
                                }
                                """, MediaType.APPLICATION_JSON));

                var pagina = cliente.listarEdicoes("OL123W", 0, 10);

                assertEquals("OL1M", pagina.itens().getFirst().idExterno());
                assertEquals("Portugu\u00eas", pagina.itens().getFirst().idioma());
                assertEquals(1998, pagina.itens().getFirst().anoPublicacao());
                assertEquals("9780000000001", pagina.itens().getFirst().isbn());
                assertEquals("Volume II", pagina.itens().getFirst().volume());
                assertEquals("Brochura", pagina.itens().getFirst().formato());
                assertEquals(256, pagina.itens().getFirst().quantidadePaginas());
                servidor.verify();
        }

        @Test
        void deveConfirmarQueEdicaoPertenceAObraSelecionada() {
                servidor.expect(requisicao -> assertEquals(
                                "/books/OL1M.json",
                                requisicao.getURI().getPath()))
                                .andRespond(withSuccess("""
                                                {
                                                  "key": "/books/OL1M",
                                                  "title": "Dom Casmurro",
                                                  "publishers": ["Editora Brasileira"],
                                                  "isbn_13": ["9780000000001"],
                                                  "publish_date": "1998",
                                                  "languages": [{"key": "/languages/por"}],
                                                  "covers": [321],
                                                  "works": [{"key": "/works/OL123W"}]
                                                }
                                                """, MediaType.APPLICATION_JSON));

                var edicao = cliente.detalharEdicao("OL123W", "OL1M");

                assertEquals("OL1M", edicao.idExterno());
                assertEquals("OL123W", edicao.obraExternaId());
                assertEquals("321", edicao.identificadorCapa());
                servidor.verify();
        }

        @Test
        void deveMapearDetalheDaObraEDescricaoPolimorfica() {
                servidor.expect(requisicao -> assertEquals(
                                "/works/OL123W.json",
                                requisicao.getURI().getPath()))
                                .andRespond(withSuccess(
                                                """
                                                                {
                                                                  "key": "/works/OL123W",
                                                                  "title": "Dom Casmurro",
                                                                  "subtitle": "Edi\u00e7\u00e3o de refer\u00eancia",
                                                                  "description": {
                                                                    "type": "/type/text",
                                                                    "value": "**Dom Casmurro**\\n> Descri\u00e7\u00e3o catalogr\u00e1fica da obra."
                                                                  },
                                                                  "first_publish_date": "1899",
                                                                  "subjects": ["Love stories", "Married people"],
                                                                  "covers": [456]
                                                                }
                                                                """,
                                                MediaType.APPLICATION_JSON));

                var detalhe = cliente.detalharObra("OL123W");

                assertEquals(
                                "Dom Casmurro\nDescri\u00e7\u00e3o catalogr\u00e1fica da obra.",
                                detalhe.descricao());
                assertEquals(1899, detalhe.primeiraPublicacao());
                assertEquals(java.util.List.of("Romance"), detalhe.categoriasSugeridas());
                assertEquals(
                                "https://covers.openlibrary.org/b/id/456-M.jpg?default=false",
                                detalhe.urlCapa());
                servidor.verify();
        }

        @Test
        void deveBaixarSomenteCapaJpegValidaDentroDosLimites() throws Exception {
                byte[] imagem = imagemJpeg();
                servidor.expect(requisicao -> assertEquals(
                                "/b/id/321-L.jpg",
                                requisicao.getURI().getPath()))
                                .andRespond(withSuccess(imagem, MediaType.IMAGE_JPEG));

                var capa = cliente.baixarCapa("321");

                assertEquals("open-library-321.jpg", capa.nomeArquivo());
                assertEquals(MediaType.IMAGE_JPEG_VALUE, capa.tipoConteudo());
                assertTrue(capa.conteudo().length > 0);
                servidor.verify();
        }

        @Test
        void deveSeguirSomenteRedirecionamentosOficiaisDaCapa() throws Exception {
                byte[] imagem = imagemJpeg();
                servidor.expect(requisicao -> assertEquals(
                                "covers.openlibrary.org",
                                requisicao.getURI().getHost()))
                                .andRespond(withStatus(HttpStatus.FOUND)
                                                .location(URI.create(
                                                                "https://archive.org/download/olcovers/321-L.jpg")));
                servidor.expect(requisicao -> assertEquals(
                                "archive.org",
                                requisicao.getURI().getHost()))
                                .andRespond(withStatus(HttpStatus.FOUND)
                                                .location(URI.create(
                                                                "https://ia801900.us.archive.org/view_archive.php?file=321-L.jpg")));
                servidor.expect(requisicao -> assertEquals(
                                "ia801900.us.archive.org",
                                requisicao.getURI().getHost()))
                                .andRespond(withSuccess(imagem, MediaType.IMAGE_JPEG));

                var capa = cliente.baixarCapa("321");

                assertEquals("open-library-321.jpg", capa.nomeArquivo());
                servidor.verify();
        }

        @Test
        void deveRecusarRedirecionamentoDeCapaParaHostNaoPermitido() {
                servidor.expect(requisicao -> assertEquals(
                                "covers.openlibrary.org",
                                requisicao.getURI().getHost()))
                                .andRespond(withStatus(HttpStatus.FOUND)
                                                .location(URI.create("https://exemplo.invalid/capa.jpg")));

                assertThrows(
                                ExcecaoServicoExternoIndisponivel.class,
                                () -> cliente.baixarCapa("321"));
                servidor.verify();
        }

        @Test
        void deveUsarPesquisaPorTituloParaTermoCurto() {
                servidor.expect(requisicao -> {
                        String consulta = requisicao.getURI().getQuery();
                        assertTrue(consulta.contains("title=Ma"));
                        assertTrue(!consulta.contains("q=Ma"));
                }).andRespond(withSuccess(
                                "{\"numFound\":0,\"docs\":[]}",
                                MediaType.APPLICATION_JSON));

                cliente.pesquisarObras("Ma", 0, 8);

                servidor.verify();
        }

        @Test
        void deveRecusarRespostaQueNaoSejaImagemJpeg() {
                servidor.expect(requisicao -> assertEquals(
                                "/b/id/321-L.jpg",
                                requisicao.getURI().getPath()))
                                .andRespond(withSuccess("conteúdo inválido", MediaType.TEXT_HTML));

                assertThrows(
                                ExcecaoServicoExternoIndisponivel.class,
                                () -> cliente.baixarCapa("321"));
                servidor.verify();
        }

        @Test
        void deveRecusarConteudoDisfarcadoComTipoJpeg() throws Exception {
                servidor.expect(requisicao -> assertEquals(
                                "/b/id/321-L.jpg",
                                requisicao.getURI().getPath()))
                                .andRespond(withSuccess(imagem("png"), MediaType.IMAGE_JPEG));

                assertThrows(
                                ExcecaoServicoExternoIndisponivel.class,
                                () -> cliente.baixarCapa("321"));
                servidor.verify();
        }

        @Test
        void deveTraduzirLimiteDoProvedorParaExcecaoControlada() {
                servidor.expect(requisicao -> assertEquals(
                                "/search.json",
                                requisicao.getURI().getPath()))
                                .andRespond(withTooManyRequests());

                assertThrows(
                                ExcecaoServicoExternoIndisponivel.class,
                                () -> cliente.pesquisarObras("Clarice Lispector", 0, 8));
                servidor.verify();
        }

        @Test
        void deveAceitarSomenteEndpointsHttps() {
                PropriedadesOpenLibrary propriedades = new PropriedadesOpenLibrary();

                assertThrows(
                                IllegalArgumentException.class,
                                () -> propriedades.setUrlBase(
                                                URI.create("http://openlibrary.org")));
                assertThrows(
                                IllegalArgumentException.class,
                                () -> propriedades.setUrlCapas(
                                                URI.create("http://covers.openlibrary.org")));
        }

        @Test
        void pesquisaEscapaSintaxeSemPermitirQueTermoAltereLimiteOuPagina() {
                servidor.expect(requisicao -> {
                        String consulta = requisicao.getURI().getRawQuery();
                        String q = java.util.Arrays.stream(consulta.split("&"))
                                        .filter(parte -> parte.startsWith("q=")).findFirst().orElseThrow().substring(2);
                        assertEquals("nome\\&limit=100\\:\\[1900 TO 2000\\]",
                                        org.springframework.web.util.UriUtils.decode(q, java.nio.charset.StandardCharsets.UTF_8));
                        assertTrue(consulta.contains("limit=8"));
                        assertTrue(consulta.contains("offset=24"));
                }).andRespond(withSuccess("{\"numFound\":0,\"docs\":[]}", MediaType.APPLICATION_JSON));
                cliente.pesquisarObras("nome&limit=100:[1900 TO 2000]", 3, 8);
                servidor.verify();
        }

        @Test
        void obraInexistenteMantemExcecaoDeRecursoAusente() {
                servidor.expect(requisicao -> assertEquals("/works/OL1W.json", requisicao.getURI().getPath()))
                                .andRespond(withStatus(HttpStatus.NOT_FOUND));
                assertThrows(com.library.demo.compartilhado.excecao.ExcecaoRecursoNaoEncontrado.class,
                                () -> cliente.detalharObra("OL1W"));
                servidor.verify();
        }

        @Test
        void jsonMalformadoMantemFalhaControladaSemRepetirConsulta() {
                servidor.expect(requisicao -> assertEquals("/search.json", requisicao.getURI().getPath()))
                                .andRespond(withSuccess("{", MediaType.APPLICATION_JSON));
                assertThrows(ExcecaoServicoExternoIndisponivel.class,
                                () -> cliente.pesquisarObras("Obra", 0, 8));
                servidor.verify();
        }

        @Test
        void integracaoDesabilitadaNaoDisparaConsulta() {
                propriedades.setHabilitado(false);
                assertThrows(ExcecaoServicoExternoIndisponivel.class,
                                () -> cliente.pesquisarObras("Obra", 0, 8));
                servidor.verify();
        }

        @Test
        void interrupcaoDaJanelaPreservaSinalENaoDisparaOutraConsulta() {
                propriedades.setIntervaloMinimo(Duration.ofMinutes(1));
                servidor.expect(requisicao -> assertEquals("/search.json", requisicao.getURI().getPath()))
                                .andRespond(withSuccess("{\"numFound\":0,\"docs\":[]}", MediaType.APPLICATION_JSON));
                cliente.pesquisarObras("Obra", 0, 8);
                Thread.currentThread().interrupt();
                try {
                        assertThrows(ExcecaoServicoExternoIndisponivel.class,
                                        () -> cliente.pesquisarObras("Outra", 0, 8));
                        assertTrue(Thread.currentThread().isInterrupted());
                } finally {
                        Thread.interrupted();
                }
                servidor.verify();
        }

        private byte[] imagemJpeg() throws Exception {
                return imagem("jpg");
        }

        private byte[] imagem(String formato) throws Exception {
                BufferedImage imagem = new BufferedImage(
                                20,
                                30,
                                BufferedImage.TYPE_INT_RGB);
                ByteArrayOutputStream bytes = new ByteArrayOutputStream();
                ImageIO.write(imagem, formato, bytes);
                return bytes.toByteArray();
        }
}
