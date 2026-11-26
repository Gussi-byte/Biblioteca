package com.library.demo.migracao.h2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.UUID;

import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.MigrationVersion;
import org.junit.jupiter.api.Test;

/**
 * Confirma o cadastro do provedor e a idempotência das referências externas.
 */
class FlywayV10MigrationTest {

    @Test
    void deveRegistrarOpenLibraryEProtegerReferenciasDoCatalogo() throws Exception {
        String url = "jdbc:h2:mem:flyway_v10_"
                + UUID.randomUUID()
                + ";MODE=PostgreSQL;DB_CLOSE_DELAY=-1";

        migrarAte(url, "9");

        try (Connection conexao = DriverManager.getConnection(url, "sa", "");
                Statement comando = conexao.createStatement()) {
            comando.executeUpdate("""
                    INSERT INTO obras_bibliograficas (id, titulo, tipo)
                    VALUES (1001, 'Dom Casmurro', 'LIVRO')
                    """);
            comando.executeUpdate("""
                    INSERT INTO edicoes (id, obra_bibliografica_id, edicao)
                    VALUES (1002, 1001, '2ª edição')
                    """);
        }

        migrarAte(url, "10");

        try (Connection conexao = DriverManager.getConnection(url, "sa", "");
                Statement comando = conexao.createStatement()) {
            long integracaoId;
            try (ResultSet resultado = comando.executeQuery("""
                    SELECT id, tipo, ativo
                    FROM integracoes_externas
                    WHERE codigo = 'OPEN_LIBRARY'
                    """)) {
                assertTrue(resultado.next());
                integracaoId = resultado.getLong("id");
                assertEquals("CATALOGO", resultado.getString("tipo"));
                assertTrue(resultado.getBoolean("ativo"));
            }

            comando.executeUpdate("""
                    INSERT INTO referencias_catalogo_externo (
                        integracao_externa_id,
                        tipo_recurso,
                        identificador_externo,
                        obra_bibliografica_id,
                        criado_em
                    ) VALUES (%d, 'OBRA', 'OL123W', 1001, CURRENT_TIMESTAMP)
                    """.formatted(integracaoId));

            assertThrows(SQLException.class, () -> comando.executeUpdate("""
                    INSERT INTO referencias_catalogo_externo (
                        integracao_externa_id,
                        tipo_recurso,
                        identificador_externo,
                        obra_bibliografica_id,
                        criado_em
                    ) VALUES (%d, 'OBRA', 'OL123W', 1001, CURRENT_TIMESTAMP)
                    """.formatted(integracaoId)));

            assertThrows(SQLException.class, () -> comando.executeUpdate("""
                    INSERT INTO referencias_catalogo_externo (
                        integracao_externa_id,
                        tipo_recurso,
                        identificador_externo,
                        obra_bibliografica_id,
                        edicao_id,
                        criado_em
                    ) VALUES (
                        %d, 'EDICAO', 'OL456M', 1001, 1002, CURRENT_TIMESTAMP
                    )
                    """.formatted(integracaoId)));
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
