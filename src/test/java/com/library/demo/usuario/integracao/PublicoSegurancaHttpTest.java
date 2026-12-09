package com.library.demo.usuario.integracao;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import java.net.URI;
import java.net.http.*;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** Contratos públicos em H2 e HTTP local; não acessa produção nem envia e-mails. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
    "spring.config.import=",
    "spring.datasource.url=jdbc:h2:mem:publico_seguranca;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
    "spring.datasource.driver-class-name=org.h2.Driver", "spring.datasource.username=sa",
    "spring.datasource.password=", "spring.jpa.hibernate.ddl-auto=validate",
    "biblioteca.suporte.habilitado=false", "biblioteca.logs.persistir=false",
    "spring.security.oauth2.client.registration.google.client-id=test-client-id",
    "spring.security.oauth2.client.registration.google.client-secret=test-client-secret",
    "debug=false", "logging.level.root=WARN", "spring.main.banner-mode=off"
})
@AutoConfigureMockMvc
@DirtiesContext
class PublicoSegurancaHttpTest {
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired PasswordEncoder senhas;
    @LocalServerPort int porta;

    private MockHttpServletRequestBuilder cadastroComCsrf() throws Exception {
        var req = mvc.perform(get("/cadastro")).andExpect(status().isOk()).andReturn().getRequest();
        var csrf = (CsrfToken) req.getAttribute("_csrf");
        return post("/api/usuarios").session((MockHttpSession) req.getSession())
                .header(csrf.getHeaderName(), csrf.getToken()).contentType("application/json");
    }

    @Test
    void cadastroSemJavascriptNuncaUsaGetParaEnviarCredenciais() throws Exception {
        String html = mvc.perform(get("/cadastro")).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        var formulario = java.util.regex.Pattern.compile("<form[^>]*id=\"registerForm\"[^>]*>").matcher(html);
        assertTrue(formulario.find());
        assertTrue(formulario.group().contains("method=\"post\""));
        assertTrue(formulario.group().contains("action=\"/api/usuarios\""));
        long antes = contas();
        // A API não aceita o fallback de formulário; sem JS, falha sem criar conta.
        mvc.perform(cadastroComCsrf().contentType("application/x-www-form-urlencoded")
                .param("name", "Pessoa Sintetica").param("email", "sem-js@biblioteca.test")
                .param("password", "SenhaSintetica123"))
                .andExpect(status().isUnsupportedMediaType());
        assertEquals(antes, contas());
    }

    @Test
    void cadastroAnonimoSemCsrfNaoCriaConta() throws Exception {
        long antes = contas();
        mvc.perform(post("/api/usuarios").contentType("application/json").content("{}"))
                .andExpect(status().isForbidden());
        assertEquals(antes, contas());
    }

    @Test
    void cadastroNaoAceitaElevacaoDePapelNemDevolveSenhaOuCriaVinculo() throws Exception {
        long vinculos = jdbc.queryForObject("SELECT COUNT(*) FROM usuario_biblioteca", Long.class);
        mvc.perform(cadastroComCsrf().content("""
            {"nomeUsuario":"Pessoa Revisao","email":"revisao-publica@biblioteca.test",
             "senha":"SenhaSintetica123","perfil":"ADMINISTRADOR","ativo":false,"googleSubject":"indevido"}
            """)).andExpect(status().isCreated()).andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.perfil").value("LEITOR"))
                .andExpect(jsonPath("$.ativo").value(true))
                .andExpect(jsonPath("$.senha").doesNotExist());
        var conta = jdbc.queryForMap("SELECT perfil, senha, google_subject FROM usuarios WHERE email = ?",
                "revisao-publica@biblioteca.test");
        assertEquals("LEITOR", conta.get("PERFIL"));
        assertNull(conta.get("GOOGLE_SUBJECT"));
        assertTrue(senhas.matches("SenhaSintetica123", String.valueOf(conta.get("SENHA"))));
        assertEquals(vinculos, jdbc.queryForObject("SELECT COUNT(*) FROM usuario_biblioteca", Long.class));
    }

    @Test
    void jsonExcessivoNaoChegaAoCadastro() throws Exception {
        long antes = contas();
        var resposta = mvc.perform(cadastroComCsrf().content(
                "{\"nomeUsuario\":\"Excesso\",\"email\":\"excesso@biblioteca.test\",\"senha\":\""
                + "x".repeat(16_384) + "\"}"))
                .andExpect(status().isBadRequest()).andReturn();
        assertFalse(resposta.getResponse().getContentAsString().contains("xxxx"));
        assertEquals(antes, contas());
    }

    @Test
    void entradasInvalidasNaoVazamSenhaNemViraramFalhaInterna() throws Exception {
        long antes = contas();
        for (String corpo : List.of(
                "{\"nomeUsuario\":\"<img src=x onerror=alert(1)>\",\"email\":\"invalida@biblioteca.test\",\"senha\":\"SenhaSintetica123\"}",
                "{\"nomeUsuario\":\"Valido\",\"email\":\"invalida@biblioteca.test\",\"senha\":\"é" + "é".repeat(40) + "\"}",
                "{\"senha\":\"segredo-sintetico\"")) {
            var r = mvc.perform(cadastroComCsrf().content(corpo)).andExpect(status().isBadRequest()).andReturn();
            assertFalse(r.getResponse().getContentAsString().contains("SenhaSintetica123"));
            assertFalse(r.getResponse().getContentAsString().contains("segredo-sintetico"));
        }
        assertEquals(antes, contas());
    }

    @Test
    void rotasDeContaAdministracaoEEscritaNaoSaoLiberadasAoVisitante() throws Exception {
        for (String rota : List.of("/portal/administracao", "/api/usuarios/me", "/api/reservas/minhas",
                "/api/gestao/usuarios", "/repositorio")) {
            int status = mvc.perform(get(rota)).andReturn().getResponse().getStatus();
            assertTrue(status == 302 || status == 401 || status == 403, rota + " respondeu " + status);
        }
        mvc.perform(post("/api/reservas").contentType("application/json").content("{\"obraId\":1}"))
                .andExpect(status().isForbidden());
    }

    /** Ensaio de concorrência de leituras, não certificação da capacidade do servidor real. */
    @Test
    void cinquentaLeiturasPublicasConcorrentesEntregamHtmlCompleto() throws Exception {
        String base = "http://localhost:" + porta;
        var rotas = List.of("/portal", "/portal/bibliotecas", "/login", "/cadastro", "/portal/bibliotecas/criar");
        try (var cliente = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build()) {
            cliente.send(HttpRequest.newBuilder(URI.create(base + "/portal")).GET().build(),
                    HttpResponse.BodyHandlers.discarding());
            var tarefas = new ArrayList<CompletableFuture<Long>>();
            for (int i = 0; i < 50; i++) {
                String rota = rotas.get(i % rotas.size());
                long inicio = System.nanoTime();
                tarefas.add(cliente.sendAsync(HttpRequest.newBuilder(URI.create(base + rota))
                        .timeout(Duration.ofSeconds(30)).GET().build(), HttpResponse.BodyHandlers.ofString())
                        .thenApply(r -> {
                            assertEquals(200, r.statusCode(), rota);
                            assertTrue(r.body().contains("</html>"), rota);
                            assertTrue(r.headers().firstValue("Content-Security-Policy").orElse("").contains("script-src 'self'"));
                            return TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - inicio);
                        }));
            }
            CompletableFuture.allOf(tarefas.toArray(CompletableFuture[]::new)).get(45, TimeUnit.SECONDS);
            long[] tempos = tarefas.stream().mapToLong(tarefa -> Objects.requireNonNull(
                    tarefa.join(), "Duração da requisição não registrada").longValue()).sorted().toArray();
            System.out.printf("PUBLICO_50 requisicoes=%d p50Ms=%d p95Ms=%d maxMs=%d%n",
                    tempos.length, tempos[24], tempos[47], tempos[49]);
        }
    }

    private long contas() { return jdbc.queryForObject("SELECT COUNT(*) FROM usuarios", Long.class); }
}
