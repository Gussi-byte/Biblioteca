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

/**
 * Verifica a atualização de um banco legado na V1 para a fundação
 * multibiblioteca.
 */
class FlywayV2MigrationTest {

    @Test
    void deveVincularUsuariosExistentesABibliotecaPadrao() throws Exception {
        String url = "jdbc:h2:mem:flyway_v2_"
                + UUID.randomUUID()
                + ";MODE=PostgreSQL;DB_CLOSE_DELAY=-1";

        Flyway.configure()
                .dataSource(url, "sa", "")
                .locations("classpath:db/migration")
                .target(MigrationVersion.fromVersion("1"))
                .load()
                .migrate();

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
                        'Leitora Legada',
                        'leitora-legada@biblioteca.test',
                        'senha-de-teste',
                        'LEITOR',
                        TRUE,
                        CURRENT_TIMESTAMP,
                        CURRENT_TIMESTAMP
                    )
                    """);
        }

        Flyway.configure()
                .dataSource(url, "sa", "")
                .locations("classpath:db/migration")
                .target(MigrationVersion.fromVersion("2"))
                .load()
                .migrate();

        try (Connection conexao = DriverManager.getConnection(url, "sa", "");
                Statement consulta = conexao.createStatement();
                ResultSet resultado = consulta.executeQuery("""
                        SELECT
                            biblioteca.slug,
                            vinculo.perfil,
                            vinculo.ativo
                        FROM usuario_biblioteca vinculo
                        JOIN bibliotecas biblioteca
                          ON biblioteca.id = vinculo.biblioteca_id
                        JOIN usuarios usuario
                          ON usuario.id = vinculo.usuario_id
                        WHERE usuario.email = 'leitora-legada@biblioteca.test'
                        """)) {
            resultado.next();
            assertEquals(BibliotecaPadrao.SLUG, resultado.getString("slug"));
            assertEquals("LEITOR", resultado.getString("perfil"));
            assertEquals(true, resultado.getBoolean("ativo"));
        }
    }

    private static final class BibliotecaPadrao {
        private static final String SLUG = "biblioteca-padrao";

        private BibliotecaPadrao() {
        }
    }
}
