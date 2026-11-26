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

/** Confirma que categorias legadas passam a acompanhar a obra compartilhada. */
class FlywayV9MigrationTest {

    @Test
    void devePreservarCategoriasNoCatalogoBibliografico() throws Exception {
        String url = "jdbc:h2:mem:flyway_v9_"
                + UUID.randomUUID()
                + ";MODE=PostgreSQL;DB_CLOSE_DELAY=-1";

        migrarAte(url, "8");

        try (Connection conexao = DriverManager.getConnection(url, "sa", "");
                Statement comando = conexao.createStatement()) {
            Long bibliotecaId = consultarIdBiblioteca(comando, "biblioteca-municipal");
            comando.executeUpdate("""
                    INSERT INTO categorias (id, nome)
                    VALUES (901, 'Literatura brasileira')
                    """);
            comando.executeUpdate("""
                    INSERT INTO obras (id, titulo, status, tipo, biblioteca_id)
                    VALUES (902, 'Obra categorizada', 'DISPONIVEL', 'LIVRO', %d)
                    """.formatted(bibliotecaId));
            comando.executeUpdate("""
                    INSERT INTO obra_categoria (obra_id, categoria_id)
                    VALUES (902, 901)
                    """);
            comando.executeUpdate("""
                    INSERT INTO obras_bibliograficas (
                        id, obra_legada_id, titulo, tipo
                    ) VALUES (903, 902, 'Obra categorizada', 'LIVRO')
                    """);
        }

        migrarAte(url, "9");

        try (Connection conexao = DriverManager.getConnection(url, "sa", "");
                Statement comando = conexao.createStatement()) {
            try (ResultSet resultado = comando.executeQuery("""
                    SELECT categoria.nome
                    FROM obra_bibliografica_categoria relacao
                    JOIN categorias categoria ON categoria.id = relacao.categoria_id
                    WHERE relacao.obra_bibliografica_id = 903
                    """)) {
                assertTrue(resultado.next());
                assertEquals("Literatura brasileira", resultado.getString("nome"));
            }

            assertThrows(SQLException.class, () -> comando.executeUpdate("""
                    INSERT INTO obra_bibliografica_categoria (
                        obra_bibliografica_id, categoria_id
                    ) VALUES (903, 901)
                    """));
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
