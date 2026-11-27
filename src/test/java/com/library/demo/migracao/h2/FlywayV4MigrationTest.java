package com.library.demo.migracao.h2;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.UUID;

import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.MigrationVersion;
import org.junit.jupiter.api.Test;

/** Confirma que o catálogo legado passa a pertencer à Biblioteca Municipal. */
class FlywayV4MigrationTest {

    @Test
    void deveVincularTodasAsObrasExistentesSemAlterarSeusIds() throws Exception {
        String url = "jdbc:h2:mem:flyway_v4_"
                + UUID.randomUUID()
                + ";MODE=PostgreSQL;DB_CLOSE_DELAY=-1";

        migrarAte(url, "3");

        try (Connection conexao = DriverManager.getConnection(url, "sa", "");
                Statement comando = conexao.createStatement()) {
            comando.executeUpdate("""
                    INSERT INTO obras (id, titulo, status, tipo)
                    VALUES (101, 'Obra anterior à V4', 'DISPONIVEL', 'LIVRO')
                    """);
        }

        migrarAte(url, "4");

        try (Connection conexao = DriverManager.getConnection(url, "sa", "");
                Statement consulta = conexao.createStatement();
                ResultSet resultado = consulta.executeQuery("""
                        SELECT obra.id, biblioteca.slug
                        FROM obras obra
                        JOIN bibliotecas biblioteca
                          ON biblioteca.id = obra.biblioteca_id
                        WHERE obra.id = 101
                        """)) {
            resultado.next();
            assertEquals(101L, resultado.getLong("id"));
            assertEquals("biblioteca-municipal", resultado.getString("slug"));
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
