package com.library.demo.suporte.integracao;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.http.MediaType;
import com.library.demo.suporte.aplicacao.*;

/** HTTP usa H2 e transporte substituído: nenhum dado real ou e-mail externo é utilizado. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
    "spring.datasource.url=jdbc:h2:mem:suporte_http;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
    "spring.datasource.driver-class-name=org.h2.Driver", "spring.datasource.username=sa",
    "spring.datasource.password=", "spring.jpa.hibernate.ddl-auto=validate",
    "debug=false", "logging.level.root=WARN", "spring.main.banner-mode=off",
    "biblioteca.logs.persistir=false"
})
@AutoConfigureMockMvc
class SuporteHttpTest {
    @Autowired MockMvc mvc;
    @LocalServerPort int porta;
    @MockitoBean EnvioEmailSuporte emails;
    private static final AtomicInteger ORIGENS = new AtomicInteger();

    private String corpo(String email) {
        return """
                {"nome":"Pessoa de teste","email":"%s","telefone":"","assunto":"DUVIDA",
                "mensagem":"Preciso de ajuda para encontrar uma biblioteca."}
                """.formatted(email);
    }


    private MockHttpServletRequestBuilder postComCsrf() throws Exception {
        var pagina = mvc.perform(get("/portal/suporte")).andExpect(status().isOk()).andReturn();
        var token = (CsrfToken) pagina.getRequest().getAttribute("_csrf");
        return post("/api/portal/suporte").session((MockHttpSession) pagina.getRequest().getSession())
                .header(token.getHeaderName(), token.getToken());
    }

    @BeforeEach
    void transporteDisponivel() { when(emails.disponivel()).thenReturn(true); }

    @Test
    void primeiraVisitaPublicaEntregaHtmlCompletoETokenAntesDoCorpo() throws Exception {
        var resposta = HttpClient.newHttpClient().send(HttpRequest.newBuilder(
                URI.create("http://localhost:" + porta + "/portal/suporte")).GET().build(),
                HttpResponse.BodyHandlers.ofString());
        assertEquals(200, resposta.statusCode());
        assertTrue(resposta.body().contains("name=\"_csrf\""));
        assertTrue(resposta.body().contains("/js/portal/suporte.js"));
        assertTrue(resposta.body().contains("portal-footer"));
        assertTrue(resposta.body().contains("</html>"));
    }

    @Test
    void postSemCsrfNaoEnviaEmail() throws Exception {
        mvc.perform(post("/api/portal/suporte").contentType(MediaType.APPLICATION_JSON)
                .content(corpo("pessoa@example.test"))).andExpect(status().isForbidden());
        verify(emails, never()).enviar(any(), anyString());
    }

    @Test
    void mensagemValidaRecebeProtocoloDepoisDaAceitacao() throws Exception {
        mvc.perform(postComCsrf().with(r -> {
            r.setRemoteAddr("envio-" + ORIGENS.incrementAndGet()); return r;
        }).contentType(MediaType.APPLICATION_JSON).content(corpo("pessoa@example.test")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.protocolo").isNotEmpty())
                .andExpect(header().string("Cache-Control", "no-store"));
        verify(emails).enviar(any(), anyString());
    }

    @Test
    void emailMalformadoEInjecaoDeCabecalhoSaoRecusados() throws Exception {
        for (String email : new String[]{"sem-email", "pessoa@example.test\\r\\nBcc: outro@example.test"}) {
            mvc.perform(postComCsrf().contentType(MediaType.APPLICATION_JSON)
                    .content(corpo(email))).andExpect(status().isBadRequest());
        }
        verify(emails, never()).enviar(any(), anyString());
    }


    @Test
    void corpoMuitoGrandeEAssuntoInvalidoNaoEnviam() throws Exception {
        String grande = corpo("pessoa@example.test").replace("Preciso de ajuda para encontrar uma biblioteca.", "a".repeat(40000));
        mvc.perform(postComCsrf().contentType(MediaType.APPLICATION_JSON).content(grande))
                .andExpect(status().isBadRequest());
        mvc.perform(postComCsrf().contentType(MediaType.APPLICATION_JSON)
                .content(corpo("pessoa@example.test").replace("DUVIDA", "DESTINO_ARBITRARIO")))
                .andExpect(status().isBadRequest());
        verify(emails, never()).enviar(any(), anyString());
    }

    @Test
    void canalIndisponivelRetorna503SemConfirmacaoFalsa() throws Exception {
        when(emails.disponivel()).thenReturn(false);
        mvc.perform(postComCsrf().contentType(MediaType.APPLICATION_JSON)
                .content(corpo("pessoa@example.test"))).andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.codigo").value("SUPORTE_INDISPONIVEL"))
                .andExpect(jsonPath("$.protocolo").doesNotExist());
        verify(emails, never()).enviar(any(), anyString());
    }

    @Test
    void quartaMensagemDaMesmaOrigemRetorna429ComPrazo() throws Exception {
        String origem = "limite-" + ORIGENS.incrementAndGet();
        for (int i = 0; i < 3; i++) {
            mvc.perform(postComCsrf().with(r -> {
                r.setRemoteAddr(origem); return r;
            }).contentType(MediaType.APPLICATION_JSON).content(corpo("pessoa@example.test")))
                    .andExpect(status().isOk());
        }
        mvc.perform(postComCsrf().with(r -> {
            r.setRemoteAddr(origem); r.addHeader("X-Forwarded-For", "outra-origem"); return r;
        }).contentType(MediaType.APPLICATION_JSON).content(corpo("pessoa@example.test")))
                .andExpect(status().isTooManyRequests()).andExpect(header().exists("Retry-After"));
        verify(emails, times(3)).enviar(any(), anyString());
    }

    // O mínimo vale também para clientes que ignoram a validação do navegador.
    @Test
    void mensagemCurtaOuComEspacosNasBordasNaoEnvia() throws Exception {
        for (String mensagem : new String[]{"a".repeat(39), "   " + "a".repeat(39) + "   "}) {
            mvc.perform(postComCsrf().contentType(MediaType.APPLICATION_JSON)
                    .content(corpo("pessoa@example.test").replace(
                            "Preciso de ajuda para encontrar uma biblioteca.", mensagem)))
                    .andExpect(status().isBadRequest());
        }
        verify(emails, never()).enviar(any(), anyString());
    }

    @Test
    void mensagemComQuarentaCaracteresPodeSerEnviada() throws Exception {
        mvc.perform(postComCsrf().with(r -> {
            r.setRemoteAddr("minimo-" + ORIGENS.incrementAndGet()); return r;
        }).contentType(MediaType.APPLICATION_JSON)
                .content(corpo("pessoa@example.test").replace(
                        "Preciso de ajuda para encontrar uma biblioteca.", "a".repeat(40))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.protocolo").isNotEmpty());
        verify(emails).enviar(any(), anyString());
    }
}
