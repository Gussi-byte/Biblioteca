package com.library.demo.smoke;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Duration;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.web.ErrorProperties;
import org.springframework.boot.autoconfigure.web.WebProperties;
import org.springframework.boot.web.server.autoconfigure.ServerProperties;
import org.springframework.boot.web.server.servlet.Session.SessionTrackingMode;
import org.springframework.jdbc.core.JdbcTemplate;

import com.library.demo.suporte.ContextoAplicacaoHttp;

/** Confere schema, configuração e cabeçalhos de segurança da aplicação. */
class ApplicationContextTest extends ContextoAplicacaoHttp {

        @Autowired
        private JdbcTemplate jdbc;

        @Autowired
        private ServerProperties propriedadesServidor;

        @Autowired
        private WebProperties propriedadesWeb;

        @Test
        void flywayDeveAplicarTodasAsMigracoesAteV25() {
                Integer migracoesAplicadas = jdbc.queryForObject(
                                "select count(*) from \"flyway_schema_history\" "
                                                + "where \"success\" = true and \"version\" is not null",
                                Integer.class);
                String versaoAtual = jdbc.queryForObject(
                                "select \"version\" from \"flyway_schema_history\" "
                                                + "where \"success\" = true "
                                                + "order by \"installed_rank\" desc limit 1",
                                String.class);

                assertEquals(25, migracoesAplicadas);
                assertEquals("25", versaoAtual);
        }

        @Test
        void configuracaoBaseDeveRestringirCookieESessao() {
                var propriedadesErro = propriedadesWeb.getError();
                assertEquals(ErrorProperties.IncludeAttribute.NEVER, propriedadesErro.getIncludeMessage());
                assertEquals(ErrorProperties.IncludeAttribute.NEVER, propriedadesErro.getIncludeStacktrace());
                assertEquals(ErrorProperties.IncludeAttribute.NEVER, propriedadesErro.getIncludeBindingErrors());
                assertFalse(propriedadesErro.isIncludeException());
                var sessao = propriedadesServidor.getServlet().getSession();
                var cookie = sessao.getCookie();

                assertEquals(Duration.ofMinutes(30), sessao.getTimeout());
                assertEquals(Set.of(SessionTrackingMode.COOKIE), sessao.getTrackingModes());
                assertEquals(Boolean.TRUE, cookie.getHttpOnly());
                assertEquals(Boolean.FALSE, cookie.getSecure());
                assertEquals("Lax", cookie.getSameSite().attributeValue());
        }

        @Test
        void respostasDevemRestringirScriptsEFormulariosSemBloquearOAuth() throws Exception {
                mvc.perform(get("/"))
                                .andExpect(status().isOk())
                                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                                .andExpect(header().string("X-Frame-Options", "DENY"))
                                .andExpect(header().string(
                                                "Referrer-Policy",
                                                "strict-origin-when-cross-origin"))
                                .andExpect(header().string(
                                                "Permissions-Policy",
                                                "camera=(), microphone=(), geolocation=(), payment=(), usb=()"))
                                .andExpect(header().string(
                                                "Content-Security-Policy-Report-Only",
                                                org.hamcrest.Matchers.allOf(
                                                                org.hamcrest.Matchers.containsString(
                                                                                "default-src 'self'"),
                                                                org.hamcrest.Matchers.containsString(
                                                                                "object-src 'none'"),
                                                                org.hamcrest.Matchers.containsString(
                                                                                "frame-ancestors 'none'"),
                                                                org.hamcrest.Matchers.containsString(
                                                                                "img-src 'self' data: blob:"),
                                                                org.hamcrest.Matchers.containsString(
                                                                                "https://*.googleusercontent.com"))))
                                .andExpect(header().string("Content-Security-Policy",
                                                "base-uri 'self'; object-src 'none'; frame-ancestors 'none'; "
                                                                + "script-src 'self' https://static.cloudflareinsights.com/beacon.min.js https://static.cloudflareinsights.com/beacon.min.js/; script-src-attr 'none'; "
                                                                + "form-action 'self' https://accounts.google.com"))
                                .andExpect(header().doesNotExist("Strict-Transport-Security"));

                mvc.perform(get("/").secure(true))
                                .andExpect(status().isOk())
                                .andExpect(header().string(
                                                "Strict-Transport-Security",
                                                "max-age=31536000"));
        }
}
