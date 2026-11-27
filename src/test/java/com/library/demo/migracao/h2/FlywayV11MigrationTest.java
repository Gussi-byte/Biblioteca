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

/** Confirma o vínculo auditável e único entre empréstimo e reserva. */
class FlywayV11MigrationTest {

        @Test
        void deveVincularEmprestimoAUmaUnicaReserva() throws Exception {
                String url = "jdbc:h2:mem:flyway_v11_"
                                + UUID.randomUUID()
                                + ";MODE=PostgreSQL;DB_CLOSE_DELAY=-1";

                Flyway.configure()
                                .dataSource(url, "sa", "")
                                .locations("classpath:db/migration")
                                .target(MigrationVersion.fromVersion("11"))
                                .load()
                                .migrate();

                try (Connection conexao = DriverManager.getConnection(url, "sa", "");
                                Statement consulta = conexao.createStatement()) {
                        assertEquals(1, contar(consulta, """
                                        SELECT COUNT(*)
                                        FROM information_schema.columns
                                        WHERE UPPER(table_name) = 'EMPRESTIMOS'
                                          AND UPPER(column_name) = 'RESERVA_ID'
                                        """));
                        assertEquals(1, contar(consulta, """
                                        SELECT COUNT(*)
                                        FROM information_schema.table_constraints
                                        WHERE UPPER(table_name) = 'EMPRESTIMOS'
                                          AND UPPER(constraint_name) = 'FK_EMPRESTIMO_RESERVA'
                                        """));
                        assertEquals(1, contar(consulta, """
                                        SELECT COUNT(*)
                                        FROM information_schema.table_constraints
                                        WHERE UPPER(table_name) = 'EMPRESTIMOS'
                                          AND UPPER(constraint_name) = 'UK_EMPRESTIMO_RESERVA'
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
