package com.library.demo.smoke;

import static org.junit.jupiter.api.Assertions.*;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * Verifica Set-Cookie real com as flags de produção, sem conectar ao banco
 * real.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
                "server.address=127.0.0.1",
                "spring.datasource.url=jdbc:h2:mem:cookie_producao_test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
                "spring.datasource.driver-class-name=org.h2.Driver",
                "spring.datasource.username=sa",
                "spring.datasource.password=",
                "spring.jpa.hibernate.ddl-auto=validate",
                "spring.jpa.show-sql=false",
                "logging.level.root=WARN",
                "spring.main.banner-mode=off",
                "SESSION_COOKIE_SECURE=true",
                "REMEMBER_ME_SECURE_COOKIE=true",
                "spring.security.oauth2.client.registration.google.client-id=test-client-id",
                "spring.security.oauth2.client.registration.google.client-secret=test-client-secret"
})
class CookieSessaoProducaoHttpTest {
        @Value("${local.server.port}")
        private int porta;

        @Test
        void sessaoDeveSerHostOnlyHttpOnlySecureESameSiteLax() throws Exception {
                var cliente = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
                var resposta = cliente.send(HttpRequest.newBuilder(
                                URI.create("http://127.0.0.1:" + porta + "/login"))
                                .timeout(Duration.ofSeconds(15)).GET().build(), HttpResponse.BodyHandlers.discarding());

                assertEquals(200, resposta.statusCode());
                var cookie = resposta.headers().allValues("Set-Cookie").stream()
                                .filter(valor -> valor.startsWith("JSESSIONID=")).findFirst().orElseThrow();
                assertTrue(cookie.contains("; Secure"));
                assertTrue(cookie.contains("; HttpOnly"));
                assertTrue(cookie.contains("; SameSite=Lax"));
                assertTrue(cookie.contains("; Path=/"));
                assertFalse(cookie.toLowerCase(java.util.Locale.ROOT).contains("domain="));
                assertFalse(cookie.toLowerCase(java.util.Locale.ROOT).contains("max-age="));
        }
}
