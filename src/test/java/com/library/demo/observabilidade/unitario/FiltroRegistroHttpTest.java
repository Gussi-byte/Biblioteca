package com.library.demo.observabilidade.unitario;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Clock;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.servlet.HandlerMapping;

import com.library.demo.observabilidade.persistencia.DiarioOperacional;
import com.library.demo.observabilidade.web.FiltroRegistroHttp;

/** Confere o registro seguro de requisições usando requisições e respostas simuladas. */
class FiltroRegistroHttpTest {
    @Test
    void naoPersisteQueryHeadersCorpoOuCaminhoNaoMapeado() throws Exception {
        var diario = new DiarioOperacional("ignorado", false);
        try {
            var filtro = new FiltroRegistroHttp(diario, Clock.systemUTC());
            var requisicao = new MockHttpServletRequest("POST", "/segredo@example.com");
            requisicao.setQueryString("token=segredo-sintetico");
            requisicao.addHeader("Authorization", "Bearer segredo-sintetico");
            requisicao.addHeader("X-Request-Id", "id-forjado");
            requisicao.setContent("password=segredo-sintetico".getBytes(java.nio.charset.StandardCharsets.UTF_8));
            var resposta = new MockHttpServletResponse();
            filtro.doFilter(requisicao, resposta,
                    (req, res) -> ((jakarta.servlet.http.HttpServletResponse) res).setStatus(404));
            var evento = diario.consultarJanela().getFirst();
            assertEquals("/(não mapeada)", evento.rota());
            assertFalse(evento.toString().contains("segredo"));
            assertNotEquals("id-forjado", evento.id());
            assertEquals(evento.id(), resposta.getHeader("X-Request-Id"));
        } finally {
            diario.fechar();
        }
    }

    @Test
    void preservaPadraoDeRotaSemIdentificadoresDaPessoa() throws Exception {
        var diario = new DiarioOperacional("ignorado", false);
        try {
            var req = new MockHttpServletRequest("GET", "/api/usuarios/999");
            req.setAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE, "/api/usuarios/{id}");
            new FiltroRegistroHttp(diario, Clock.systemUTC()).doFilter(req, new MockHttpServletResponse(), (r, s) -> {
            });
            assertEquals("/api/usuarios/{id}", diario.consultarJanela().getFirst().rota());
        } finally {
            diario.fechar();
        }
    }

    @Test
    void identificaRecursoFixoDoNavegadorSemRegistrarQueryOuCaminhoArbitrario() throws Exception {
        var diario = new DiarioOperacional("ignorado", false);
        try {
            var filtro = new FiltroRegistroHttp(diario, Clock.systemUTC());
            var req = new MockHttpServletRequest("GET", "/.well-known/appspecific/com.chrome.devtools.json");
            req.setAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE, "/**");
            req.setAttribute(HandlerMapping.BEST_MATCHING_HANDLER_ATTRIBUTE,
                    new org.springframework.web.servlet.resource.ResourceHttpRequestHandler());
            req.setQueryString("token=segredo-sintetico");
            filtro.doFilter(req, new MockHttpServletResponse(),
                    (r, s) -> ((jakarta.servlet.http.HttpServletResponse) s).setStatus(404));
            var evento = diario.consultarJanela().getFirst();
            assertEquals("/.well-known/appspecific/com.chrome.devtools.json", evento.rota());
            assertEquals("org.springframework.web.servlet.resource.ResourceHttpRequestHandler", evento.origem());
            assertFalse(evento.toString().contains("segredo"));
            var privado = new MockHttpServletRequest("GET", "/segredo@example.com");
            privado.setAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE, "/**");
            filtro.doFilter(privado, new MockHttpServletResponse(),
                    (r, s) -> ((jakarta.servlet.http.HttpServletResponse) s).setStatus(404));
            assertEquals("/**", diario.consultarJanela().getLast().rota());
        } finally {
            diario.fechar();
        }
    }
    /** Uma descrição técnica é produzida pelo servidor, sem copiar a mensagem SQL. */
    @Test void conflitoPrivadoRegistraSomenteClassificacaoPermitida() throws Exception {
        var diario = new DiarioOperacional("ignorado", false);
        try {
            var req = new MockHttpServletRequest("POST", "/api/gestao/usuarios/123/notificacoes");
            req.setAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE, "/api/gestao/usuarios/{id}/notificacoes");
            new FiltroRegistroHttp(diario, Clock.systemUTC()).doFilter(req, new MockHttpServletResponse(), (r, res) -> {
                com.library.demo.compartilhado.web.ContextoErroHttp.classificar(req, "CONFLITO_DADOS",
                    new org.springframework.dao.DataIntegrityViolationException("password=segredo",
                        new java.sql.SQLException("SELECT segredo", "23505")));
                ((jakarta.servlet.http.HttpServletResponse) res).setStatus(409);
            });
            var evento = diario.consultarJanela().getFirst();
            assertTrue(evento.descricao().contains("SQLState 23505"));
            assertFalse(evento.toString().contains("segredo"));
            assertEquals("/api/gestao/usuarios/{id}/notificacoes", evento.rota());
            assertTrue(evento.pilha().size() <= 10);
        } finally { diario.fechar(); }
    }
}
