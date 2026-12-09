package com.library.demo.smoke;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * Exercita o container real: MockMvc não reproduz o commit parcial da resposta.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
                "server.address=127.0.0.1",
                "spring.datasource.url=jdbc:h2:mem:portal_http_test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
                "spring.datasource.driver-class-name=org.h2.Driver",
                "spring.datasource.username=sa",
                "spring.datasource.password=",
                "spring.jpa.hibernate.ddl-auto=validate",
                "spring.jpa.show-sql=false",
                "logging.level.root=WARN",
                "spring.main.banner-mode=off",
                "spring.security.oauth2.client.registration.google.client-id=test-client-id",
                "spring.security.oauth2.client.registration.google.client-secret=test-client-secret"
})
class PortalRenderingHttpTest {

        @Value("${local.server.port}")
        private int port;

        @Test
        void primeiraVisitaSemCookiesDeveReceberGaleriaCompletaComCsrf() throws Exception {
                HttpResponse<String> resposta = carregarGaleria(novoCliente());
                assertEquals(200, resposta.statusCode());
                assertTrue(resposta.body().contains("</html>"));
                assertTrue(resposta.body().contains("data-gallery-search"));
                assertTrue(resposta.body().contains("directory-card__access"));
                assertTrue(resposta.body().contains("name=\"_csrf\""));
                assertTrue(resposta.body().contains("/js/portal/galeria.js"));
                assertTrue(resposta.body().contains("portal-footer__version"));
                assertTrue(resposta.body().contains("<html data-portal"));
                assertTrue(resposta.body().contains("data-portal-theme-toggle"));
                assertTrue(resposta.body().contains("/js/portal/tema-inicial.js"));
                assertTrue(resposta.body().indexOf("/js/portal/tema-inicial.js") < resposta.body()
                                .indexOf("/css/bundles/galeria.min.css"));
                assertTrue(resposta.headers().allValues("set-cookie").stream()
                                .anyMatch(cookie -> cookie.startsWith("JSESSIONID=")));
        }

        @Test
        void acessoCentralDeveOferecerTemaSemCarregarWhiteLabelInstitucional() throws Exception {
                for (String caminho : new String[] { "/portal", "/login", "/cadastro" }) {
                        var resposta = novoCliente().send(HttpRequest.newBuilder(URI.create(baseUrl() + caminho))
                                        .timeout(Duration.ofSeconds(10)).GET().build(),
                                        HttpResponse.BodyHandlers.ofString());
                        assertEquals(200, resposta.statusCode());
                        assertTrue(resposta.body().contains("<html data-portal"));
                        assertTrue(resposta.body().contains("/js/portal/tema-inicial.js"));
                        assertTrue(resposta.body().contains("data-portal-theme-toggle"));
                        assertTrue(!resposta.body().contains("/css/components/theme.css"));
                }
        }

        @Test
        void paginasPublicasDevemEntregarCspAplicadaNaRespostaHttpReal() throws Exception {
                for (String caminho : new String[] { "/portal", "/portal/bibliotecas", "/login", "/cadastro" }) {
                        var resposta = novoCliente().send(HttpRequest.newBuilder(URI.create(baseUrl() + caminho))
                                        .timeout(Duration.ofSeconds(10)).GET().build(),
                                        HttpResponse.BodyHandlers.ofString());
                        assertEquals(200, resposta.statusCode());
                        var politicas = resposta.headers().allValues("Content-Security-Policy");
                        assertEquals(1, politicas.size(), "Evitar políticas conflitantes na mesma resposta.");
                        String aplicada = politicas.getFirst();
                        assertTrue(aplicada.contains("script-src 'self' https://static.cloudflareinsights.com/beacon.min.js https://static.cloudflareinsights.com/beacon.min.js/;"));
                        assertTrue(!aplicada.contains("*.cloudflare"));
                        String observada = resposta.headers().firstValue("Content-Security-Policy-Report-Only").orElse("");
                        assertTrue(observada.contains("script-src 'self' https://static.cloudflareinsights.com/beacon.min.js https://static.cloudflareinsights.com/beacon.min.js/;"));
                        assertTrue(observada.contains("connect-src 'self'"));
                        assertTrue(aplicada.contains("script-src-attr 'none';"));
                        assertTrue(aplicada.contains("form-action 'self' https://accounts.google.com"));
                        assertTrue(!aplicada.contains("'unsafe-inline'"));
                        assertTrue(!aplicada.contains("'unsafe-eval'"));
                        assertTrue(resposta.body().contains("</html>"));
                }
        }

        @Test
        void tokenDaGaleriaDevePermitirSelecaoSemDesativarProtecaoCsrf() throws Exception {
                HttpClient cliente = novoCliente();
                String html = carregarGaleria(cliente).body();
                var token = Pattern.compile("name=\"_csrf\"[^>]*value=\"([^\"]+)\"")
                                .matcher(html);
                assertTrue(token.find(), "O formulário precisa conter o token CSRF.");
                URI entrada = URI.create(baseUrl() + "/bibliotecas/biblioteca-municipal/acessar");
                var semToken = cliente.send(HttpRequest.newBuilder(entrada)
                                .timeout(Duration.ofSeconds(10))
                                .POST(HttpRequest.BodyPublishers.noBody()).build(),
                                HttpResponse.BodyHandlers.ofString());
                // O container pode encaminhar o 403 a /error e o Security redirecionar ao
                // login.
                if (semToken.statusCode() == 302) {
                        assertEquals("/login", URI.create(semToken.headers()
                                        .firstValue("location").orElseThrow()).getPath());
                } else {
                        assertEquals(403, semToken.statusCode());
                }
                var portalSemSelecao = cliente.send(HttpRequest.newBuilder(URI.create(baseUrl() + "/portal"))
                                .timeout(Duration.ofSeconds(10)).GET().build(), HttpResponse.BodyHandlers.ofString());
                assertTrue(portalSemSelecao.body().contains("Sua próxima biblioteca aparecerá aqui"));
                var comToken = cliente.send(HttpRequest.newBuilder(entrada)
                                .timeout(Duration.ofSeconds(10))
                                .header("Content-Type", "application/x-www-form-urlencoded")
                                .POST(HttpRequest.BodyPublishers.ofString("_csrf="
                                                + URLEncoder.encode(token.group(1), StandardCharsets.UTF_8)))
                                .build(), HttpResponse.BodyHandlers.ofString());
                assertEquals(302, comToken.statusCode());
                URI destino = URI.create(comToken.headers().firstValue("location").orElseThrow());
                assertEquals("/cadastro", destino.getPath());
                assertEquals("biblioteca=biblioteca-municipal&origem=portal", destino.getRawQuery());
        }

        /** A minuta deve ser pública, completa e consultável sem exigir manifestação de aceite. */
        @Test
        void cadastroEFaqDevemPermitirLeituraDaMinutaSemExigirAceite() throws Exception {
                for (String caminho : new String[] { "/cadastro", "/portal" }) {
                        var resposta = novoCliente().send(HttpRequest.newBuilder(URI.create(baseUrl() + caminho))
                                        .timeout(Duration.ofSeconds(10)).GET().build(),
                                        HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
                        assertEquals(200, resposta.statusCode());
                        String html = resposta.body();
                        assertTrue(html.contains("</html>"), "Não truncar páginas com sessão/CSRF.");
                        assertTrue(html.contains("id=\"portal-termos\""));
                        assertTrue(html.contains("id=\"portal-terms-version\""));
                        assertTrue(html.contains("class=\"portal-terms__footer\""));
                        assertTrue(html.contains("20. Referências normativas e de transparência"));
                        assertTrue(!html.contains("{{"), "Não exibir marcadores de preenchimento na minuta.");
                        assertTrue(html.contains("termos-clausula-1-1"));
                        assertTrue(html.contains("termos-clausula-20-1"));
                        assertTrue(html.contains("não constituem assinatura nem registro de aceite contratual"));
                        assertEquals(20, html.split("class=\"portal-terms__section\"", -1).length - 1);
                        assertTrue(html.contains("/js/portal/componentes/termos-uso.js"));
                        assertTrue(html.contains("data-terms-open"));
                }
        }

        /** O controle visual fica no lugar planejado, sem enviar ou cobrar aceite ainda. */
        @Test
        void checkboxDemonstrativoDeveComecarDesmarcadoEAbaixoDaConfirmacaoDaSenha() throws Exception {
                String html = novoCliente().send(HttpRequest.newBuilder(URI.create(baseUrl() + "/cadastro"))
                                .timeout(Duration.ofSeconds(10)).GET().build(),
                                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)).body();
                var checkbox = Pattern.compile("<input[^>]*id=\"termsPreview\"[^>]*>").matcher(html);
                assertTrue(checkbox.find());
                assertTrue(!Pattern.compile("\\b(?:checked|required|name)\\s*(?:=|/?>)").matcher(checkbox.group()).find());
                int posicao = html.indexOf("id=\"termsPreview\"");
                assertTrue(html.indexOf("id=\"confirmPassword\"") < posicao);
                assertTrue(posicao < html.indexOf("class=\"submit-button\""));
        }

        /** A prévia é pública e completa, sem depender de banco real ou iniciar uma solicitação. */
        @Test
        void formularioDeBibliotecaDeveSerPublicoComPreviaELinksDeEntrada() throws Exception {
                var resposta = novoCliente().send(HttpRequest.newBuilder(URI.create(baseUrl() + "/portal/bibliotecas/criar"))
                                .timeout(Duration.ofSeconds(10)).GET().build(),
                                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
                assertEquals(200, resposta.statusCode());
                String html = resposta.body();
                assertTrue(html.contains("</html>"));
                assertTrue(html.contains("data-library-create"));
                assertTrue(html.contains("data-create-form"));
                assertTrue(html.contains("data-preview-name"));
                assertTrue(html.contains("/css/bundles/criar-biblioteca.min.css"));
                assertTrue(html.contains("/js/portal/criar-biblioteca.js"));
                assertTrue(html.contains("data-portal"));
                assertTrue(html.contains("name=\"_csrf\""));
                assertTrue(html.contains("Revisão local: nenhuma biblioteca ou solicitação foi criada."));
                for (String rota : new String[] { "/portal", "/portal/bibliotecas" }) {
                        String origem = novoCliente().send(HttpRequest.newBuilder(URI.create(baseUrl() + rota))
                                        .timeout(Duration.ofSeconds(10)).GET().build(),
                                        HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)).body();
                        assertTrue(origem.contains("href=\"/portal/bibliotecas/criar\""));
                }
        }

        private HttpClient novoCliente() {
                return HttpClient.newBuilder()
                                .cookieHandler(new CookieManager(null, CookiePolicy.ACCEPT_ALL))
                                .connectTimeout(Duration.ofSeconds(5))
                                .followRedirects(HttpClient.Redirect.NEVER).build();
        }

        private HttpResponse<String> carregarGaleria(HttpClient cliente) throws Exception {
                return cliente.send(HttpRequest.newBuilder(URI.create(baseUrl() + "/portal/bibliotecas"))
                                .timeout(Duration.ofSeconds(10)).GET().build(),
                                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        }

        private String baseUrl() {
                return "http://127.0.0.1:" + port;
        }
}
