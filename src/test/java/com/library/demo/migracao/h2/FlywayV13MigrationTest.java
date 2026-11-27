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

/** Confirma o schema estrito usado pelo repositorio JDBC do Remember-Me. */
class FlywayV13MigrationTest {

        @Test
        void deveCriarTabelaDeTokensPersistentesSemDadosSensiveis() throws Exception {
                String url = "jdbc:h2:mem:flyway_v13_"
                                + UUID.randomUUID()
                                + ";MODE=PostgreSQL;DB_CLOSE_DELAY=-1";

                Flyway.configure()
                                .dataSource(url, "sa", "")
                                .locations("classpath:db/migration")
                                .target(MigrationVersion.fromVersion("13"))
                                .load()
                                .migrate();

                try (Connection conexao = DriverManager.getConnection(url, "sa", "");
                                Statement consulta = conexao.createStatement()) {
                        assertEquals(1, contar(consulta, """
                                        SELECT COUNT(*)
                                        FROM information_schema.tables
                                        WHERE UPPER(table_name) = 'PERSISTENT_LOGINS'
                                        """));
                        assertEquals(4, contar(consulta, """
                                        SELECT COUNT(*)
                                        FROM information_schema.columns
                                        WHERE UPPER(table_name) = 'PERSISTENT_LOGINS'
                                        """));
                        assertEquals(0, contar(consulta, """
                                        SELECT COUNT(*)
                                        FROM persistent_logins
                                        """));
                }
        }

        private int contar(Statement consulta, String sql) throws Exception {
                try (ResultSet resultado = consulta.executeQuery(sql)) {
                        resultado.next();
                        return resultado.getInt(1);
                }
        }
}
