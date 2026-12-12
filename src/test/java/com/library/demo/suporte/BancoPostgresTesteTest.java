package com.library.demo.suporte;

import static org.junit.jupiter.api.Assertions.*;

import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class BancoPostgresTesteTest {

    @Test
    void semOptInLocalPermiteExecutarSomenteH2() {
        assertTrue(BancoPostgresTeste.validar(Map.of()).isEmpty());
    }

    @Test
    void ciObrigatorioRecusaConfiguracaoAusente() {
        assertThrows(IllegalArgumentException.class,
                () -> BancoPostgresTeste.validar(Map.of("TEST_POSTGRES_REQUIRED", "true")));
    }

    @ParameterizedTest
    @ValueSource(strings = {"jdbc:postgresql://localhost:5432/biblioteca_test",
            "jdbc:postgresql://127.0.0.1:65432/biblioteca_test"})
    void aceitaSomenteDestinoSinteticoComCredenciaisCompletas(String url) {
        var configuracao = configuracao(url);
        configuracao.put("TEST_POSTGRES_REQUIRED", "true");
        var conexao = BancoPostgresTeste.validar(configuracao).orElseThrow();
        assertEquals(url, conexao.url());
        assertEquals("biblioteca_test", conexao.usuario());
        assertEquals("senha-sintetica", conexao.senha());
        assertFalse(conexao.toString().contains(conexao.senha()));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "jdbc:postgresql://servidor-externo:5432/biblioteca_test",
            "jdbc:postgresql://localhost:5432/biblioteca",
            "jdbc:postgresql://localhost:5432/outra_test",
            "jdbc:postgresql://localhost/biblioteca_test",
            "jdbc:postgresql://localhost:0/biblioteca_test",
            "jdbc:postgresql://localhost:65536/biblioteca_test",
            "jdbc:postgresql://localhost:5432/biblioteca_test?currentSchema=public",
            "jdbc:postgresql://localhost:5432,servidor-externo:5432/biblioteca_test",
            "jdbc:h2:mem:biblioteca_test"
    })
    void recusaDestinoForaDoContratoAntesDeAbrirConexao(String url) {
        assertThrows(IllegalArgumentException.class, () -> BancoPostgresTeste.validar(configuracao(url)));
    }

    @ParameterizedTest
    @ValueSource(strings = {"TEST_POSTGRES_URL", "TEST_POSTGRES_USERNAME", "TEST_POSTGRES_PASSWORD"})
    void recusaConfiguracaoParcial(String ausente) {
        var configuracao = configuracao("jdbc:postgresql://localhost:5432/biblioteca_test");
        configuracao.remove(ausente);
        assertThrows(IllegalArgumentException.class, () -> BancoPostgresTeste.validar(configuracao));
    }

    @Test
    void recusaPapelOperacionalMesmoNoBancoDeTeste() {
        var configuracao = configuracao("jdbc:postgresql://localhost:5432/biblioteca_test");
        configuracao.put("TEST_POSTGRES_USERNAME", "postgres");
        assertThrows(IllegalArgumentException.class, () -> BancoPostgresTeste.validar(configuracao));
    }

    @Test
    void recusaFlagInvalidaEmVezDeDesativarValidacao() {
        assertThrows(IllegalArgumentException.class,
                () -> BancoPostgresTeste.validar(Map.of("TEST_POSTGRES_REQUIRED", "sim")));
    }

    @Test
    void senhaVaziaExigeConfiguracaoExplicitaDoClusterLocal() {
        var configuracao = configuracao("jdbc:postgresql://localhost:5432/biblioteca_test");
        configuracao.put("TEST_POSTGRES_PASSWORD", "");
        assertTrue(BancoPostgresTeste.validar(configuracao).isPresent());
    }

    private Map<String, String> configuracao(String url) {
        return new HashMap<>(Map.of("TEST_POSTGRES_URL", url,
                "TEST_POSTGRES_USERNAME", "biblioteca_test", "TEST_POSTGRES_PASSWORD", "senha-sintetica"));
    }
}
