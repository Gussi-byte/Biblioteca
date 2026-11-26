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

/** Confirma o backfill, o compartilhamento e as fronteiras institucionais. */
class FlywayV7MigrationTest {

    @Test
    void deveSepararCatalogoCompartilhadoDoAcervoInstitucional() throws Exception {
        String url = "jdbc:h2:mem:flyway_v7_"
                + UUID.randomUUID()
                + ";MODE=PostgreSQL;DB_CLOSE_DELAY=-1";

        migrarAte(url, "6");

        try (Connection conexao = DriverManager.getConnection(url, "sa", "");
                Statement comando = conexao.createStatement()) {
            Long municipalId = consultarIdBiblioteca(comando, "biblioteca-municipal");
            comando.executeUpdate("""
                    INSERT INTO obras (
                        id, titulo, status, tipo, ano_publicacao, isbn,
                        edicao, volume, idioma, quantidade_paginas,
                        nome_arquivo_capa, biblioteca_id
                    ) VALUES (
                        701, 'Obra da V6', 'DISPONIVEL', 'LIVRO', 2020,
                        '978-85-12345-67-8', '2ª', '1', 'Português', 320,
                        'capa.jpg', %d
                    )
                    """.formatted(municipalId));
        }

        migrarAte(url, "7");

        try (Connection conexao = DriverManager.getConnection(url, "sa", "");
                Statement comando = conexao.createStatement()) {
            Long municipalId = consultarIdBiblioteca(comando, "biblioteca-municipal");
            Long edicaoId = assertBackfill(comando, municipalId);
            assertEdicaoPodeSerCompartilhada(comando, municipalId, edicaoId);
        }
    }

    private Long assertBackfill(Statement consulta, Long municipalId) throws Exception {
        try (ResultSet resultado = consulta.executeQuery("""
                SELECT bibliografica.titulo,
                       edicao.id AS edicao_id,
                       edicao.isbn,
                       edicao.isbn_normalizado,
                       edicao.edicao,
                       edicao.volume_legado,
                       registro.codigo_cdu,
                       registro.situacao,
                       exemplar.codigo_tombo,
                       exemplar.status,
                       exemplar.condicao
                FROM obras_bibliograficas bibliografica
                JOIN edicoes edicao
                  ON edicao.obra_bibliografica_id = bibliografica.id
                JOIN registros_acervo registro
                  ON registro.edicao_id = edicao.id
                JOIN exemplares exemplar
                  ON exemplar.registro_acervo_id = registro.id
                 AND exemplar.biblioteca_id = registro.biblioteca_id
                WHERE registro.obra_legada_id = 701
                  AND registro.biblioteca_id = %d
                """.formatted(municipalId))) {
            assertTrue(resultado.next());
            assertEquals("Obra da V6", resultado.getString("titulo"));
            assertEquals("978-85-12345-67-8", resultado.getString("isbn"));
            assertEquals("9788512345678", resultado.getString("isbn_normalizado"));
            assertEquals("2ª", resultado.getString("edicao"));
            assertEquals("1", resultado.getString("volume_legado"));
            assertEquals("ATIVO", resultado.getString("situacao"));
            assertEquals("LEGADO-701", resultado.getString("codigo_tombo"));
            assertEquals("DISPONIVEL", resultado.getString("status"));
            assertEquals("BOM", resultado.getString("condicao"));
            return resultado.getLong("edicao_id");
        }
    }

    private void assertEdicaoPodeSerCompartilhada(
            Statement comando,
            Long municipalId,
            Long edicaoId) throws Exception {
        comando.executeUpdate("""
                INSERT INTO bibliotecas (
                    nome, slug, ativa, criado_em, atualizado_em
                ) VALUES (
                    'Biblioteca Bairro', 'biblioteca-bairro', TRUE,
                    CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
                )
                """);
        Long bairroId = consultarIdBiblioteca(comando, "biblioteca-bairro");
        comando.executeUpdate("""
                INSERT INTO registros_acervo (
                    biblioteca_id, edicao_id
                ) VALUES (%d, %d)
                """.formatted(bairroId, edicaoId));

        try (ResultSet resultado = comando.executeQuery("""
                SELECT situacao FROM registros_acervo
                WHERE biblioteca_id = %d AND edicao_id = %d
                """.formatted(bairroId, edicaoId))) {
            assertTrue(resultado.next());
            assertEquals("RASCUNHO", resultado.getString("situacao"));
        }

        Long registroMunicipalId = consultarRegistro(comando, municipalId, edicaoId);
        Long registroBairroId = consultarRegistro(comando, bairroId, edicaoId);
        comando.executeUpdate("""
                INSERT INTO exemplares (
                    biblioteca_id, registro_acervo_id, codigo_tombo, status, condicao
                ) VALUES (%d, %d, 'BAIRRO-1', 'DISPONIVEL', 'BOM')
                """.formatted(bairroId, registroBairroId));

        assertThrows(SQLException.class, () -> comando.executeUpdate("""
                INSERT INTO exemplares (
                    biblioteca_id, registro_acervo_id, codigo_tombo, status, condicao
                ) VALUES (%d, %d, 'CRUZADO-1', 'DISPONIVEL', 'BOM')
                """.formatted(bairroId, registroMunicipalId)));
    }

    private Long consultarRegistro(
            Statement consulta,
            Long bibliotecaId,
            Long edicaoId) throws Exception {
        try (ResultSet resultado = consulta.executeQuery("""
                SELECT id FROM registros_acervo
                WHERE biblioteca_id = %d AND edicao_id = %d
                """.formatted(bibliotecaId, edicaoId))) {
            assertTrue(resultado.next());
            return resultado.getLong("id");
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
