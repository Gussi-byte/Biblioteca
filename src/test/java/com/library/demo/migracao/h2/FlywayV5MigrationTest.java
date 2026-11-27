package com.library.demo.migracao.h2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.UUID;

import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.MigrationVersion;
import org.junit.jupiter.api.Test;

/** Confirma a reconciliação dos usuários criados depois da introdução da V2. */
class FlywayV5MigrationTest {

    @Test
    void deveCriarSomenteVinculosAusentesSemReativarOsExistentes()
            throws Exception {
        String url = "jdbc:h2:mem:flyway_v5_"
                + UUID.randomUUID()
                + ";MODE=PostgreSQL;DB_CLOSE_DELAY=-1";

        migrarAte(url, "4");

        try (Connection conexao = DriverManager.getConnection(url, "sa", "");
                Statement comando = conexao.createStatement()) {
            comando.executeUpdate("""
                    INSERT INTO usuarios (
                        id, nome_usuario, email, senha, perfil, ativo,
                        criado_em, atualizado_em
                    ) VALUES
                        (201, 'Bibliotecária V5', 'bibliotecaria-v5@example.com',
                         'senha', 'BIBLIOTECARIO', TRUE,
                         CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                        (202, 'Administradora V5', 'admin-v5@example.com',
                         'senha', 'ADMINISTRADOR', TRUE,
                         CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
                    """);
            comando.executeUpdate("""
                    INSERT INTO usuario_biblioteca (
                        usuario_id, biblioteca_id, perfil, ativo,
                        criado_em, atualizado_em
                    )
                    SELECT 202, id, 'LEITOR', FALSE,
                           CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
                    FROM bibliotecas
                    WHERE slug = 'biblioteca-municipal'
                    """);
        }

        migrarAte(url, "5");

        try (Connection conexao = DriverManager.getConnection(url, "sa", "");
                Statement consulta = conexao.createStatement()) {
            try (ResultSet resultado = consulta.executeQuery("""
                    SELECT perfil, ativo
                    FROM usuario_biblioteca
                    WHERE usuario_id = 201
                    """)) {
                assertTrue(resultado.next());
                assertEquals("BIBLIOTECARIO", resultado.getString("perfil"));
                assertTrue(resultado.getBoolean("ativo"));
            }

            try (ResultSet resultado = consulta.executeQuery("""
                    SELECT perfil, ativo
                    FROM usuario_biblioteca
                    WHERE usuario_id = 202
                    """)) {
                assertTrue(resultado.next());
                assertEquals("LEITOR", resultado.getString("perfil"));
                assertFalse(resultado.getBoolean("ativo"));
            }

            try (ResultSet resultado = consulta.executeQuery("""
                    SELECT COUNT(*) AS quantidade
                    FROM usuario_biblioteca
                    WHERE usuario_id IN (201, 202)
                    """)) {
                assertTrue(resultado.next());
                assertEquals(2, resultado.getInt("quantidade"));
            }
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
