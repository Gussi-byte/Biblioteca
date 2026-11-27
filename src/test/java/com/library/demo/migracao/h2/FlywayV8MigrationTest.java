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

/** Confirma o backfill e as fronteiras institucionais da circulação. */
class FlywayV8MigrationTest {

    @Test
    void deveVincularCirculacaoLegadaAoAcervoDaBiblioteca() throws Exception {
        String url = "jdbc:h2:mem:flyway_v8_"
                + UUID.randomUUID()
                + ";MODE=PostgreSQL;DB_CLOSE_DELAY=-1";

        migrarAte(url, "6");

        try (Connection conexao = DriverManager.getConnection(url, "sa", "");
                Statement comando = conexao.createStatement()) {
            Long bibliotecaId = consultarIdBiblioteca(comando, "biblioteca-municipal");
            inserirDadosLegados(comando, bibliotecaId);
        }

        migrarAte(url, "8");

        try (Connection conexao = DriverManager.getConnection(url, "sa", "");
                Statement comando = conexao.createStatement()) {
            Long bibliotecaId = consultarIdBiblioteca(comando, "biblioteca-municipal");
            assertBackfillEmprestimo(comando, bibliotecaId);
            assertBackfillReserva(comando, bibliotecaId);
            inserirSegundoRegistroNaBiblioteca(comando, bibliotecaId);
            assertEncadeamentoDoMesmoAcervoEhObrigatorio(comando);
            assertVinculosCruzadosSaoRecusados(comando, bibliotecaId);
        }
    }

    private void inserirDadosLegados(Statement comando, Long bibliotecaId)
            throws Exception {
        comando.executeUpdate("""
                INSERT INTO usuarios (
                    id, nome_usuario, email, senha, perfil, ativo,
                    criado_em, atualizado_em
                ) VALUES (
                    801, 'leitor-v8', 'leitor-v8@example.com', 'senha',
                    'LEITOR', TRUE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
                )
                """);
        comando.executeUpdate("""
                INSERT INTO obras (
                    id, titulo, status, tipo, biblioteca_id
                ) VALUES (
                    802, 'Obra da V8', 'RESERVADO', 'LIVRO', %d
                )
                """.formatted(bibliotecaId));
        comando.executeUpdate("""
                INSERT INTO emprestimos (
                    id, obra_id, usuario_id, data_emprestimo,
                    data_devolucao_prevista, status, criado_em
                ) VALUES (
                    803, 802, 801, DATE '2026-10-01', DATE '2026-10-20',
                    'DEVOLVIDO', CURRENT_TIMESTAMP
                )
                """);
        comando.executeUpdate("""
                INSERT INTO reservas (
                    id, version, obra_id, usuario_id, status, criado_em
                ) VALUES (
                    804, 0, 802, 801, 'PENDENTE', CURRENT_TIMESTAMP
                )
                """);
    }

    private void assertBackfillEmprestimo(Statement consulta, Long bibliotecaId)
            throws Exception {
        try (ResultSet resultado = consulta.executeQuery("""
                SELECT emprestimo.biblioteca_id,
                       emprestimo.registro_acervo_id AS registro_emprestimo_id,
                       emprestimo.exemplar_id,
                       exemplar.registro_acervo_id AS registro_exemplar_id
                FROM emprestimos emprestimo
                JOIN exemplares exemplar
                  ON exemplar.id = emprestimo.exemplar_id
                 AND exemplar.biblioteca_id = emprestimo.biblioteca_id
                WHERE emprestimo.id = 803
                """)) {
            assertTrue(resultado.next());
            assertEquals(bibliotecaId, resultado.getLong("biblioteca_id"));
            assertTrue(resultado.getLong("registro_emprestimo_id") > 0);
            assertTrue(resultado.getLong("exemplar_id") > 0);
            assertEquals(
                    resultado.getLong("registro_emprestimo_id"),
                    resultado.getLong("registro_exemplar_id"));
        }
    }

    private void inserirSegundoRegistroNaBiblioteca(
            Statement comando,
            Long bibliotecaId) throws Exception {
        comando.executeUpdate("""
                INSERT INTO obras (
                    id, titulo, status, tipo, biblioteca_id
                ) VALUES (
                    805, 'Outra obra da V8', 'DISPONIVEL', 'LIVRO', %d
                )
                """.formatted(bibliotecaId));
        comando.executeUpdate("""
                INSERT INTO obras_bibliograficas (
                    id, obra_legada_id, titulo, tipo
                ) VALUES (
                    806, 805, 'Outra obra da V8', 'LIVRO'
                )
                """);
        comando.executeUpdate("""
                INSERT INTO edicoes (
                    id, obra_bibliografica_id
                ) VALUES (
                    807, 806
                )
                """);
        comando.executeUpdate("""
                INSERT INTO registros_acervo (
                    id, biblioteca_id, edicao_id, obra_legada_id, situacao
                ) VALUES (
                    808, %d, 807, 805, 'ATIVO'
                )
                """.formatted(bibliotecaId));
        comando.executeUpdate("""
                INSERT INTO exemplares (
                    id, biblioteca_id, registro_acervo_id,
                    codigo_tombo, status, condicao
                ) VALUES (
                    809, %d, 808, 'V8-OUTRA-OBRA', 'DISPONIVEL', 'BOM'
                )
                """.formatted(bibliotecaId));
    }

    private void assertEncadeamentoDoMesmoAcervoEhObrigatorio(
            Statement comando) {
        assertThrows(SQLException.class, () -> comando.executeUpdate("""
                UPDATE emprestimos
                SET exemplar_id = 809
                WHERE id = 803
                """));

        assertThrows(SQLException.class, () -> comando.executeUpdate("""
                UPDATE emprestimos
                SET registro_acervo_id = 808, exemplar_id = 809
                WHERE id = 803
                """));

        assertThrows(SQLException.class, () -> comando.executeUpdate("""
                UPDATE reservas
                SET registro_acervo_id = 808
                WHERE id = 804
                """));
    }

    private void assertBackfillReserva(Statement consulta, Long bibliotecaId)
            throws Exception {
        try (ResultSet resultado = consulta.executeQuery("""
                SELECT reserva.biblioteca_id,
                       reserva.registro_acervo_id,
                       registro.obra_legada_id
                FROM reservas reserva
                JOIN registros_acervo registro
                  ON registro.id = reserva.registro_acervo_id
                 AND registro.biblioteca_id = reserva.biblioteca_id
                WHERE reserva.id = 804
                """)) {
            assertTrue(resultado.next());
            assertEquals(bibliotecaId, resultado.getLong("biblioteca_id"));
            assertEquals(802L, resultado.getLong("obra_legada_id"));
        }
    }

    private void assertVinculosCruzadosSaoRecusados(
            Statement comando,
            Long municipalId) throws Exception {
        comando.executeUpdate("""
                INSERT INTO bibliotecas (
                    nome, slug, ativa, criado_em, atualizado_em
                ) VALUES (
                    'Biblioteca Bairro', 'biblioteca-bairro-v8', TRUE,
                    CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
                )
                """);
        Long bairroId = consultarIdBiblioteca(comando, "biblioteca-bairro-v8");

        assertThrows(SQLException.class, () -> comando.executeUpdate("""
                UPDATE emprestimos
                SET biblioteca_id = %d
                WHERE id = 803
                """.formatted(bairroId)));

        assertThrows(SQLException.class, () -> comando.executeUpdate("""
                UPDATE reservas
                SET biblioteca_id = %d
                WHERE id = 804
                """.formatted(bairroId)));

        try (ResultSet resultado = comando.executeQuery("""
                SELECT COUNT(*) AS quantidade
                FROM emprestimos
                WHERE id = 803 AND biblioteca_id = %d
                """.formatted(municipalId))) {
            assertTrue(resultado.next());
            assertEquals(1, resultado.getInt("quantidade"));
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
