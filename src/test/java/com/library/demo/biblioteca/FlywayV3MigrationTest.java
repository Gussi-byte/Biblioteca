package com.library.demo.biblioteca;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.UUID;

import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.MigrationVersion;
import org.junit.jupiter.api.Test;

import com.library.demo.biblioteca.model.Biblioteca;

/** Verifica a adoção da identidade municipal sem romper os vínculos da V2. */
class FlywayV3MigrationTest {

    @Test
    void deveRenomearBibliotecaPreservandoIdEVinculos() throws Exception {
        String url = "jdbc:h2:mem:flyway_v3_"
                + UUID.randomUUID()
                + ";MODE=PostgreSQL;DB_CLOSE_DELAY=-1";

        migrarAte(url, "1");

        try (Connection conexao = DriverManager.getConnection(url, "sa", "");
                Statement comando = conexao.createStatement()) {
            comando.executeUpdate("""
                    INSERT INTO usuarios (
                        nome_usuario,
                        email,
                        senha,
                        perfil,
                        ativo,
                        criado_em,
                        atualizado_em
                    ) VALUES (
                        'Leitora Municipal',
                        'leitora-municipal@biblioteca.test',
                        'senha-de-teste',
                        'LEITOR',
                        TRUE,
                        CURRENT_TIMESTAMP,
                        CURRENT_TIMESTAMP
                    )
                    """);
        }

        migrarAte(url, "2");

        Long bibliotecaIdAntes;
        try (Connection conexao = DriverManager.getConnection(url, "sa", "");
                Statement consulta = conexao.createStatement();
                ResultSet resultado = consulta.executeQuery("""
                        SELECT id
                        FROM bibliotecas
                        WHERE slug = 'biblioteca-padrao'
                        """)) {
            resultado.next();
            bibliotecaIdAntes = resultado.getLong("id");
        }

        Flyway.configure()
                .dataSource(url, "sa", "")
                .locations("classpath:db/migration")
                .load()
                .migrate();

        try (Connection conexao = DriverManager.getConnection(url, "sa", "");
                Statement consulta = conexao.createStatement();
                ResultSet resultado = consulta.executeQuery("""
                        SELECT
                            biblioteca.id,
                            biblioteca.nome,
                            biblioteca.slug,
                            COUNT(vinculo.id) AS total_vinculos
                        FROM bibliotecas biblioteca
                        LEFT JOIN usuario_biblioteca vinculo
                          ON vinculo.biblioteca_id = biblioteca.id
                        GROUP BY biblioteca.id, biblioteca.nome, biblioteca.slug
                        """)) {
            resultado.next();
            assertEquals(bibliotecaIdAntes, resultado.getLong("id"));
            assertEquals(Biblioteca.NOME_PADRAO, resultado.getString("nome"));
            assertEquals(Biblioteca.SLUG_PADRAO, resultado.getString("slug"));
            assertEquals(1, resultado.getInt("total_vinculos"));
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
