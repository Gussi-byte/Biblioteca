package com.library.demo.suporte;

import org.springframework.test.context.DynamicPropertyRegistry;

/**
 * Opt-in exclusivo para banco descartável de integração, nunca usa Auth.env.
 */
public final class BancoPostgresTeste {
    private BancoPostgresTeste() {
    }

    public static void configurarSeInformado(DynamicPropertyRegistry registro) {
        String url = System.getenv("TEST_POSTGRES_URL");
        if (url == null || url.isBlank())
            return;
        registro.add("spring.datasource.url", () -> url);
        registro.add("spring.datasource.driver-class-name", () -> "org.postgresql.Driver");
        registro.add("spring.datasource.username", () -> System.getenv("TEST_POSTGRES_USERNAME"));
        registro.add("spring.datasource.password", () -> System.getenv("TEST_POSTGRES_PASSWORD"));
    }
}
