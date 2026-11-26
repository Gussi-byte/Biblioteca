package com.library.demo.migracao.h2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.UUID;

import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.MigrationVersion;
import org.junit.jupiter.api.Test;

/** Garante descoberta pública explícita e privacidade segura por padrão. */
class FlywayV14MigrationTest {

        @Test
        void devePublicarSomenteAMunicipalEManterNovasBibliotecasPrivadas()
                        throws Exception {
                String url = "jdbc:h2:mem:flyway_v14_"
                                + UUID.randomUUID()
                                + ";MODE=PostgreSQL;DB_CLOSE_DELAY=-1";

                Flyway.configure()
                                .dataSource(url, "sa", "")
                                .locations("classpath:db/migration")
                                .target(MigrationVersion.fromVersion("14"))
                                .load()
                                .migrate();

                try (Connection conexao = DriverManager.getConnection(url, "sa", "");
                                Statement comando = conexao.createStatement()) {
                        assertEquals("PUBLICA", consultarTexto(comando, """
                                        SELECT visibilidade
                                        FROM bibliotecas
                                        WHERE slug = 'biblioteca-municipal'
                                        """));

                        comando.executeUpdate("""
                                        INSERT INTO bibliotecas (
                                            nome, slug, ativa, criado_em, atualizado_em
                                        ) VALUES (
                                            'Biblioteca Privada', 'biblioteca-privada', TRUE,
                                            CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
                                        )
                                        """);

                        assertEquals("PRIVADA", consultarTexto(comando, """
                                        SELECT visibilidade
                                        FROM bibliotecas
                                        WHERE slug = 'biblioteca-privada'
                                        """));
                        assertThrows(SQLException.class, () -> comando.executeUpdate("""
                                        UPDATE bibliotecas
                                        SET visibilidade = 'OCULTA'
                                        WHERE slug = 'biblioteca-privada'
                                        """));
                }
        }

        private String consultarTexto(Statement consulta, String sql)
                        throws Exception {
                try (ResultSet resultado = consulta.executeQuery(sql)) {
                        resultado.next();
                        return resultado.getString(1);
                }
        }
}
