package com.library.demo.usuario.integracao;

import static org.junit.jupiter.api.Assertions.*;

import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.library.demo.usuario.dominio.Usuario;
import com.library.demo.usuario.persistencia.UsuarioRepository;
import com.library.demo.usuario.seguranca.RegistroSessoesConta;

/**
 * Cookies e eventos de sessão reais, com servidor/banco descartáveis e sem
 * Google externo.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "server.address=127.0.0.1", "spring.datasource.url=jdbc:h2:mem:sessoes_http;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver", "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=validate", "biblioteca.logs.persistir=false", "logging.level.root=WARN",
        "spring.main.banner-mode=off", "debug=false", "SESSION_COOKIE_SECURE=false", "REMEMBER_ME_SECURE_COOKIE=false",
        "biblioteca.seguranca.sessoes.maximo-por-conta=3",
        "REMEMBER_ME_KEY=chave-sintetica-estavel-apenas-para-este-teste",
        "spring.security.oauth2.client.registration.google.client-id=test-client-id",
        "spring.security.oauth2.client.registration.google.client-secret=test-client-secret"
})
class SessoesSimultaneasHttpTest {
    @Value("${local.server.port}")
    private int porta;
    @Autowired
    private UsuarioRepository usuarios;
    @Autowired
    private PasswordEncoder senhas;
    @Autowired
    private RegistroSessoesConta registro;
    private final List<HttpClient> clientes = new ArrayList<>();

    @AfterEach
    void fechar() {
        for (var cliente : clientes)
            cliente.close();
        // O contexto H2 é exclusivo; liberar também sessões que não foram usadas
        // novamente.
        for (var principal : registro.getAllPrincipals()) {
            for (var sessao : registro.getAllSessions(principal, true))
                registro.removeSessionInformation(sessao.getSessionId());
        }
    }

    @Test
    void quartoLoginEncerraMenosRecenteEPreservaTresAcessosEOutraConta() throws Exception {
        var conta = conta();
        var antigo = navegador();
        var computador = navegador();
        var celular = navegador();
        var novo = navegador();
        login(antigo, conta, false);
        login(computador, conta, false);
        login(celular, conta, false);
        // Marca explicitamente o navegador antigo, sem depender da ordem da coleção.
        String idAntigo = antigo.cookies().getCookieStore().getCookies().stream()
                .filter(cookie -> cookie.getName().equals("JSESSIONID")).findFirst().orElseThrow().getValue();
        for (var sessao : registro.getAllSessions(conta.getId(), false)) {
            sessao.getLastRequest().setTime(sessao.getSessionId().equals(idAntigo) ? 0 : System.currentTimeMillis());
        }
        var outra = conta();
        var outroNavegador = navegador();
        login(outroNavegador, outra, false);
        login(novo, conta, false);
        assertEquals(3, registro.getAllSessions(conta.getId(), false).size());
        var expirou = enviar(antigo, "/api/usuarios/me/tema-portal", "GET", null, null);
        assertEquals(401, expirou.statusCode());
        assertTrue(expirou.body().contains("AUTH_SESSION_LIMIT"), () -> expirou.body() + " " + expirou.headers().map());
        assertTrue(expirou.headers().allValues("Set-Cookie").stream()
                .flatMap(cookie -> java.net.HttpCookie.parse(cookie).stream())
                .anyMatch(cookie -> cookie.getName().equals("BIBLIOTECA_LEMBRAR") && cookie.getMaxAge() == 0));
        for (var navegador : List.of(computador, celular, novo, outroNavegador)) {
            assertEquals(200, enviar(navegador, "/api/usuarios/me/tema-portal", "GET", null, null).statusCode());
        }
    }

    @Test
    void lembrarMeParticipaDoMesmoLimiteESessaoNaoSeRecuperaSozinha() throws Exception {
        var conta = conta();
        var lembrado = navegador();
        login(lembrado, conta, true);
        var segundo = navegador();
        var terceiro = navegador();
        login(segundo, conta, false);
        login(terceiro, conta, false);
        lembrado.cookies().getCookieStore().getCookies().stream().filter(c -> c.getName().equals("JSESSIONID"))
                .toList().forEach(c -> lembrado.cookies().getCookieStore().remove(base(), c));
        assertEquals(200, enviar(lembrado, "/api/usuarios/me/tema-portal", "GET", null, null).statusCode());
        assertEquals(3, registro.getAllSessions(conta.getId(), false).size());
        String idLembrado = lembrado.cookies().getCookieStore().getCookies().stream()
                .filter(c -> c.getName().equals("JSESSIONID")).findFirst().orElseThrow().getValue();
        for (var sessao : registro.getAllSessions(conta.getId(), false)) {
            sessao.getLastRequest().setTime(sessao.getSessionId().equals(idLembrado) ? 0 : System.currentTimeMillis());
        }
        var quarto = navegador();
        login(quarto, conta, false);
        assertTrue(registro.getAllSessions(conta.getId(), false).size() <= 3);
        assertEquals(401, enviar(lembrado, "/api/usuarios/me/tema-portal", "GET", null, null).statusCode());
        assertEquals(302, enviar(lembrado, "/api/usuarios/me/tema-portal", "GET", null, null).statusCode());
    }

    @Test
    void abasCompartilhamUmaSessaoEAcaoAntigaNaoMudaOutraBiblioteca() throws Exception {
        var conta = conta();
        var navegador = navegador();
        login(navegador, conta, false);
        String html = enviar(navegador, "/portal", "GET", null, null).body();
        String antigo = meta(html, "_contexto_navegacao");
        var entrada = enviar(navegador, "/bibliotecas/biblioteca-municipal/acessar", "POST", "",
                meta(html, "_csrf"));
        assertEquals(302, entrada.statusCode());
        html = enviar(navegador, "/portal", "GET", null, null).body();
        String atual = meta(html, "_contexto_navegacao");
        assertNotEquals(antigo, atual);
        var pedido = HttpRequest.newBuilder(base().resolve("/api/usuarios/me/tema-portal"))
                .header("X-CSRF-TOKEN", meta(html, "_csrf")).header("X-Portal-Conta", conta.getId().toString())
                .header("X-Contexto-Navegacao", antigo).header("Content-Type", "application/json")
                .PUT(HttpRequest.BodyPublishers.ofString("{\"tema\":\"dark\"}")).build();
        var resposta = navegador.cliente().send(pedido, HttpResponse.BodyHandlers.ofString());
        assertEquals(409, resposta.statusCode());
        assertTrue(resposta.body().contains("NAVIGATION_CONTEXT_CHANGED"));
        assertEquals(1, registro.getAllSessions(conta.getId(), false).size());
        var repetido = HttpRequest.newBuilder(pedido.uri()).headers("X-CSRF-TOKEN", meta(html, "_csrf"),
                "X-Portal-Conta", conta.getId().toString(), "X-Contexto-Navegacao", atual,
                "Content-Type", "application/json").PUT(HttpRequest.BodyPublishers.ofString("{\"tema\":\"dark\"}"))
                .build();
        assertEquals(200, navegador.cliente().send(repetido, HttpResponse.BodyHandlers.ofString()).statusCode());
    }

    @Test
    void logoutLiberaRegistroSemEncerrarOutroDispositivoELoginTrocaId() throws Exception {
        var conta = conta();
        var a = navegador();
        var b = navegador();
        var anonimo = enviar(a, "/login", "GET", null, null);
        String anterior = a.cookies().getCookieStore().getCookies().stream()
                .filter(c -> c.getName().equals("JSESSIONID"))
                .findFirst().orElseThrow().getValue();
        assertEquals(302, enviar(a, "/login", "POST", "username=" + codificar(conta.getEmail())
                + "&password=" + codificar("Senha-sintetica-2026"), meta(anonimo.body(), "_csrf")).statusCode());
        assertFalse(a.cookies().getCookieStore().getCookies().stream()
                .anyMatch(c -> c.getName().equals("JSESSIONID") && c.getValue().equals(anterior)));
        login(b, conta, false);
        String html = enviar(a, "/portal", "GET", null, null).body();
        assertEquals(302, enviar(a, "/logout", "POST", "", meta(html, "_csrf")).statusCode());
        assertEquals(1, registro.getAllSessions(conta.getId(), false).size());
        assertEquals(200, enviar(b, "/api/usuarios/me/tema-portal", "GET", null, null).statusCode());
    }

    private Usuario conta() {
        var conta = new Usuario();
        conta.setNomeUsuario("Teste " + UUID.randomUUID());
        conta.setEmail(UUID.randomUUID() + "@biblioteca.test");
        conta.setSenha(senhas.encode("Senha-sintetica-2026"));
        return usuarios.saveAndFlush(conta);
    }

    private Navegador navegador() {
        var cookies = new CookieManager(null, CookiePolicy.ACCEPT_ALL);
        var cliente = HttpClient.newBuilder().cookieHandler(cookies).connectTimeout(Duration.ofSeconds(5)).build();
        clientes.add(cliente);
        return new Navegador(cliente, cookies);
    }

    private void login(Navegador navegador, Usuario conta, boolean lembrar) throws Exception {
        String html = enviar(navegador, "/login", "GET", null, null).body();
        var resposta = enviar(navegador, "/login", "POST", "username=" + codificar(conta.getEmail())
                + "&password=" + codificar("Senha-sintetica-2026") + (lembrar ? "&remember-me=true" : ""),
                meta(html, "_csrf"));
        assertEquals(302, resposta.statusCode(), resposta.body());
        assertEquals(base().resolve("/portal"),
                base().resolve(resposta.headers().firstValue("Location").orElseThrow()));
    }

    private HttpResponse<String> enviar(Navegador navegador, String rota, String metodo, String corpo, String csrf)
            throws Exception {
        var requisicao = HttpRequest.newBuilder(base().resolve(rota)).timeout(Duration.ofSeconds(15));
        if (csrf != null)
            requisicao.header("X-CSRF-TOKEN", csrf);
        if (metodo.equals("GET"))
            requisicao.GET();
        else
            requisicao.header("Content-Type", "application/x-www-form-urlencoded")
                    .method(metodo, HttpRequest.BodyPublishers.ofString(corpo));
        return navegador.cliente().send(requisicao.build(), HttpResponse.BodyHandlers.ofString());
    }

    private String meta(String html, String nome) {
        var resultado = Pattern.compile("<meta\\s+name=\"" + nome + "\"[^>]*content=\"([^\"]+)\"").matcher(html);
        assertTrue(resultado.find(), "Meta ausente: " + nome);
        return resultado.group(1);
    }

    private URI base() {
        return URI.create("http://127.0.0.1:" + porta);
    }

    private String codificar(String valor) {
        return URLEncoder.encode(valor, StandardCharsets.UTF_8);
    }

    private record Navegador(HttpClient cliente, CookieManager cookies) {
    }
}
