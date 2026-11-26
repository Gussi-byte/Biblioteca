package com.library.demo.migracao.h2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.UUID;

import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.MigrationVersion;
import org.junit.jupiter.api.Test;

/** Confirma o isolamento institucional das preferências visuais existentes. */
class FlywayV6MigrationTest {

    @Test
    void deveVincularPreferenciasExistentesSemImpedirCodigosPorBiblioteca()
            throws Exception {
        String url = "jdbc:h2:mem:flyway_v6_"
                + UUID.randomUUID()
                + ";MODE=PostgreSQL;DB_CLOSE_DELAY=-1";

        migrarAte(url, "5");

        try (Connection conexao = DriverManager.getConnection(url, "sa", "");
                Statement comando = conexao.createStatement()) {
            comando.executeUpdate("""
                    INSERT INTO configuracao_visual (
                        id, tema, atualizado_em, versao
                    ) VALUES (1, 'VERDE', CURRENT_TIMESTAMP, 0)
                    """);
            comando.executeUpdate("""
                    INSERT INTO imagem_marca (
                        id, nome, url, efeito, formato_recorte, removivel,
                        atualizado_em
                    ) VALUES (
                        'marca-principal', 'Marca principal', '/img/logo.png',
                        'none', 'free', FALSE, CURRENT_TIMESTAMP
                    )
                    """);
        }

        migrarAte(url, "6");

        try (Connection conexao = DriverManager.getConnection(url, "sa", "");
                Statement comando = conexao.createStatement()) {
            Long municipalId = consultarIdBiblioteca(comando, "biblioteca-municipal");

            assertVinculoMunicipal(comando, municipalId);

            comando.executeUpdate("""
                    INSERT INTO bibliotecas (
                        nome, slug, ativa, criado_em, atualizado_em
                    ) VALUES (
                        'Biblioteca Bairro', 'biblioteca-bairro', TRUE,
                        CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
                    )
                    """);
            Long bairroId = consultarIdBiblioteca(comando, "biblioteca-bairro");

            comando.executeUpdate("""
                    INSERT INTO imagem_marca (
                        id, codigo, biblioteca_id, nome, url, efeito,
                        formato_recorte, removivel, atualizado_em
                    ) VALUES (
                        'outra-chave', 'marca-principal', %d,
                        'Marca do bairro', '/img/logo-bairro.png', 'none',
                        'free', FALSE, CURRENT_TIMESTAMP
                    )
                    """.formatted(bairroId));

            try (ResultSet resultado = comando.executeQuery("""
                    SELECT COUNT(*) AS quantidade
                    FROM imagem_marca
                    WHERE codigo = 'marca-principal'
                    """)) {
                assertTrue(resultado.next());
                assertEquals(2, resultado.getInt("quantidade"));
            }
        }
    }

    private void assertVinculoMunicipal(Statement consulta, Long municipalId)
            throws Exception {
        try (ResultSet resultado = consulta.executeQuery("""
                SELECT biblioteca_id
                FROM configuracao_visual
                WHERE id = 1
                """)) {
            assertTrue(resultado.next());
            assertEquals(municipalId, resultado.getLong("biblioteca_id"));
        }

        try (ResultSet resultado = consulta.executeQuery("""
                SELECT biblioteca_id, codigo
                FROM imagem_marca
                WHERE id = 'marca-principal'
                """)) {
            assertTrue(resultado.next());
            assertEquals(municipalId, resultado.getLong("biblioteca_id"));
            assertEquals("marca-principal", resultado.getString("codigo"));
        }
    }

    private Long consultarIdBiblioteca(Statement consulta, String slug)
            throws Exception {
        try (ResultSet resultado = consulta.executeQuery(
                "SELECT id FROM bibliotecas WHERE slug = '" + slug + "'")) {
            assertTrue(resultado.next());
            return resultado.getLong("id");
        }
    }

    private void migrarAte(String url, String versao) {
        Flyway.configure()
                .dataSource(url, "sa", "")
                .locations("classpath:db/migration")
                .target(MigrationVersion.fromVersion(versao))
                .load()
                .migrate();
    }
}
