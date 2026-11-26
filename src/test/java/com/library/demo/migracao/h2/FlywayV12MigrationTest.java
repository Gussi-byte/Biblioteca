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
 * Confirma a estrutura auditável criada para a gestão institucional de
 * usuários.
 */
class FlywayV12MigrationTest {

    @Test
    void deveCriarHistoricoComIntegridadeDeTipoEReversao() throws Exception {
        String url = "jdbc:h2:mem:flyway_v12_"
                + UUID.randomUUID()
                + ";MODE=PostgreSQL;DB_CLOSE_DELAY=-1";

        Flyway.configure()
                .dataSource(url, "sa", "")
                .locations("classpath:db/migration")
                .target(MigrationVersion.fromVersion("12"))
                .load()
                .migrate();

        try (Connection conexao = DriverManager.getConnection(url, "sa", "");
                Statement consulta = conexao.createStatement()) {
            assertEquals(1, contar(consulta, """
                    SELECT COUNT(*)
                    FROM information_schema.tables
                    WHERE UPPER(table_name) = 'HISTORICO_GESTAO_USUARIOS'
                    """));
            assertEquals(1, contar(consulta, restricao("CK_HISTORICO_GESTAO_TIPO")));
            assertEquals(1, contar(consulta, restricao("CK_HISTORICO_GESTAO_REVERSAO")));
            assertEquals(1, contar(consulta, restricao("FK_HISTORICO_GESTAO_BIBLIOTECA")));
            assertEquals(1, contar(consulta, restricao("FK_HISTORICO_GESTAO_USUARIO")));
            assertEquals(1, contar(consulta, restricao("FK_HISTORICO_GESTAO_OPERADOR")));
            assertEquals(1, contar(consulta, restricao("FK_HISTORICO_GESTAO_REVERTIDO_POR")));
        }
    }

    private String restricao(String nome) {
        return """
                SELECT COUNT(*)
                FROM information_schema.table_constraints
                WHERE UPPER(table_name) = 'HISTORICO_GESTAO_USUARIOS'
                  AND UPPER(constraint_name) = '%s'
                """.formatted(nome);
    }

    private int contar(Statement consulta, String sql) throws Exception {
        try (ResultSet resultado = consulta.executeQuery(sql)) {
            resultado.next();
            return resultado.getInt(1);
        }
    }
}
