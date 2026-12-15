package com.library.demo.suporte;

import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;

import org.springframework.test.context.DynamicPropertyRegistry;

/** Configuração exclusiva de PostgreSQL descartável; nunca consulta Auth.env. */
public final class BancoPostgresTeste {
    private static final Pattern URL_TESTE = Pattern.compile(
            "jdbc:postgresql://(?:localhost|127[.]0[.]0[.]1):([0-9]{1,5})/biblioteca_test");

    private BancoPostgresTeste() {
    }

    public record Conexao(String url, String usuario, String senha) {
        @Override
        public String toString() {
            return "ConexaoPostgresTeste[banco sintético]";
        }
    }

    public static Optional<Conexao> conexaoSeInformada() {
        return validar(System.getenv());
    }

    static Optional<Conexao> validar(Map<String, String> ambiente) {
        String url = ambiente.getOrDefault("TEST_POSTGRES_URL", "");
        String usuario = ambiente.getOrDefault("TEST_POSTGRES_USERNAME", "");
        String senha = ambiente.get("TEST_POSTGRES_PASSWORD");
        String obrigatorio = ambiente.getOrDefault("TEST_POSTGRES_REQUIRED", "false");
        if (!obrigatorio.equals("true") && !obrigatorio.equals("false")) {
            throw new IllegalArgumentException("TEST_POSTGRES_REQUIRED deve ser true ou false.");
        }
        boolean semConfiguracao = url.isBlank() && usuario.isBlank() && (senha == null || senha.isBlank());
        if (semConfiguracao && obrigatorio.equals("false")) {
            return Optional.empty();
        }

        var endereco = URL_TESTE.matcher(url);
        if (!endereco.matches() || Integer.parseInt(endereco.group(1)) < 1
                || Integer.parseInt(endereco.group(1)) > 65535
                || !usuario.equals("biblioteca_test") || senha == null) {
            throw new IllegalArgumentException(
                    "Informe TEST_POSTGRES_URL local, com porta explícita e banco biblioteca_test, "
                            + "TEST_POSTGRES_USERNAME=biblioteca_test e TEST_POSTGRES_PASSWORD "
                            + "(vazia somente quando o cluster sintético permitir).");
        }
        return Optional.of(new Conexao(url, usuario, senha));
    }

    public static void configurarSeInformado(DynamicPropertyRegistry registro) {
        conexaoSeInformada().ifPresent(conexao -> {
            registro.add("spring.datasource.url", conexao::url);
            registro.add("spring.datasource.driver-class-name", () -> "org.postgresql.Driver");
            registro.add("spring.datasource.username", conexao::usuario);
            registro.add("spring.datasource.password", conexao::senha);
        });
    }
}
