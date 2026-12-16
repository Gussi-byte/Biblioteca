package com.library.demo.biblioteca.integracao;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import com.library.demo.suporte.BancoPostgresTeste;

/** Upgrade e constraints reais; PostgreSQL é opt-in, local e exclusivo para testes. */
class SolicitacaoCriacaoBibliotecaMigrationTest {
    private record Banco(DriverManagerDataSource fonte, JdbcTemplate jdbc, String tipo, String esquema)
            implements AutoCloseable {
        Flyway migrar(String versao) {
            var flyway = Flyway.configure().dataSource(fonte).schemas(esquema)
                    .locations("classpath:db/migration", "classpath:db/migration-" + tipo)
                    .target(versao).load();
            flyway.migrate();
            return flyway;
        }
        @Override public void close() {
            if (tipo.equals("h2")) jdbc.execute("SHUTDOWN");
            else {
                if (!esquema.matches("solicitacao_teste_[a-f0-9]{32}")) throw new IllegalStateException("Schema inesperado.");
                jdbc.execute("DROP SCHEMA \"" + esquema + "\" CASCADE");
            }
        }
    }

    private Banco banco(String tipo, String versao) {
        boolean postgres = tipo.equals("postgresql");
        var pg = BancoPostgresTeste.conexaoSeInformada();
        assumeTrue(!postgres || pg.isPresent(), "PostgreSQL descartável não informado.");
        String esquema = postgres ? "solicitacao_teste_" + UUID.randomUUID().toString().replace("-", "") : "PUBLIC";
        var fonte = postgres
                ? new DriverManagerDataSource(pg.orElseThrow().url() + "?currentSchema=" + esquema,
                        pg.orElseThrow().usuario(), pg.orElseThrow().senha())
                : new DriverManagerDataSource("jdbc:h2:mem:pedido_" + UUID.randomUUID()
                        + ";MODE=PostgreSQL;DB_CLOSE_DELAY=-1", "sa", "");
        var jdbc = new JdbcTemplate(fonte);
        jdbc.setQueryTimeout(5);
        var banco = new Banco(fonte, jdbc, postgres ? "postgresql" : "h2", esquema);
        try { banco.migrar(versao); return banco; }
        catch (RuntimeException erro) {
            try { banco.close(); } catch (RuntimeException limpeza) { erro.addSuppressed(limpeza); }
            throw erro;
        }
    }
    private void conta(JdbcTemplate jdbc, long id) {
        jdbc.update("""
                INSERT INTO usuarios(id,nome_usuario,email,senha,perfil,ativo,criado_em,atualizado_em)
                VALUES (?, ?, ?, 'hash-sintetico', 'LEITOR', true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
                """, id, "Conta sintética " + id, "conta" + id + "@biblioteca.test");
    }
    private void pedido(JdbcTemplate jdbc, UUID id, long conta, String visibilidade) {
        jdbc.update("""
                INSERT INTO solicitacoes_criacao_biblioteca
                (id,solicitante_id,nome,visibilidade,pais,cidade,criado_em)
                VALUES (?, ?, 'Biblioteca sintética', ?, 'Brasil', 'Recife', CURRENT_TIMESTAMP)
                """, id, conta, visibilidade);
    }
    private void horario(JdbcTemplate jdbc, UUID pedido, int dia, String inicio, String fim) {
        jdbc.update("INSERT INTO solicitacao_biblioteca_horarios(solicitacao_id,dia,inicio,fim) VALUES (?,?,CAST(? AS TIME),CAST(? AS TIME))",
                pedido, dia, inicio, fim);
    }

    @ParameterizedTest @ValueSource(strings = {"h2", "postgresql"})
    void categoriaDeRecusaPreservaPedidosAnterioresERestringeNovasCategorias(String tipo) {
        try (var b = banco(tipo, "23")) {
            conta(b.jdbc, 930024);
            UUID anterior = UUID.randomUUID();
            b.jdbc.update("""
                    INSERT INTO solicitacoes_criacao_biblioteca
                    (id,chave_envio,solicitante_id,nome,visibilidade,pais,cidade,criado_em,estado,pendencia,decidido_em,motivo)
                    VALUES (?,?,930024,'Biblioteca sintética','PUBLICA','Brasil','Recife',CURRENT_TIMESTAMP,
                    'RECUSADA',null,CURRENT_TIMESTAMP,'Justificativa anterior')
                    """, anterior, anterior);
            assertEquals("24", b.migrar("24").info().current().getVersion().toString());
            assertEquals("Justificativa anterior", b.jdbc.queryForObject(
                    "SELECT motivo FROM solicitacoes_criacao_biblioteca WHERE id=?", String.class, anterior));
            assertNull(b.jdbc.queryForObject("SELECT categoria_recusa FROM solicitacoes_criacao_biblioteca WHERE id=?", String.class, anterior));
            b.jdbc.update("UPDATE solicitacoes_criacao_biblioteca SET categoria_recusa='DADOS_SENSIVEIS' WHERE id=?", anterior);
            assertThrows(DataIntegrityViolationException.class, () -> b.jdbc.update(
                    "UPDATE solicitacoes_criacao_biblioteca SET categoria_recusa='OUTRA' WHERE id=?", anterior));
            UUID pendente = UUID.randomUUID();
            b.jdbc.update("""
                    INSERT INTO solicitacoes_criacao_biblioteca
                    (id,chave_envio,solicitante_id,nome,visibilidade,pais,cidade,criado_em)
                    VALUES (?,?,930024,'Novo pedido','PUBLICA','Brasil','Recife',CURRENT_TIMESTAMP)
                    """, pendente, pendente);
            assertThrows(DataIntegrityViolationException.class, () -> b.jdbc.update(
                    "UPDATE solicitacoes_criacao_biblioteca SET categoria_recusa='DADOS_SENSIVEIS' WHERE id=?", pendente));
            assertEquals("25", b.migrar("25").info().current().getVersion().toString());
            assertEquals("DADOS_SENSIVEIS", b.jdbc.queryForObject(
                    "SELECT categoria_recusa FROM solicitacoes_criacao_biblioteca WHERE id=?", String.class, anterior));
            b.jdbc.update("UPDATE solicitacoes_criacao_biblioteca SET categoria_recusa='OUTRO' WHERE id=?", anterior);
            assertEquals("OUTRO", b.jdbc.queryForObject(
                    "SELECT categoria_recusa FROM solicitacoes_criacao_biblioteca WHERE id=?", String.class, anterior));
            assertThrows(DataIntegrityViolationException.class, () -> b.jdbc.update(
                    "UPDATE solicitacoes_criacao_biblioteca SET categoria_recusa='OUTRO' WHERE id=?", pendente));
            assertThrows(DataIntegrityViolationException.class, () -> b.jdbc.update(
                    "UPDATE solicitacoes_criacao_biblioteca SET categoria_recusa='INVALIDA' WHERE id=?", anterior));
        }
    }

    @ParameterizedTest @ValueSource(strings = {"h2", "postgresql"})
    void upgradePreservaDadosEChecksumsSemCriarPedidosOuBibliotecas(String tipo) {
        try (var b = banco(tipo, "18")) {
            conta(b.jdbc, 930001);
            long bibliotecasAntes = b.jdbc.queryForObject("SELECT COUNT(*) FROM bibliotecas", Long.class);
            var anterior = Flyway.configure().dataSource(b.fonte).schemas(b.esquema)
                    .locations("classpath:db/migration", "classpath:db/migration-" + b.tipo).target("18").load();
            var checksums = Arrays.stream(anterior.info().applied())
                    .filter(i -> i.getVersion() != null)
                    .map(i -> List.of(i.getVersion().toString(), String.valueOf(i.getChecksum()))).toList();
            var atual = b.migrar("19");
            assertEquals("19", atual.info().current().getVersion().toString());
            assertEquals(checksums, Arrays.stream(atual.info().applied())
                    .filter(i -> i.getVersion() != null
                            && i.getVersion().compareTo(org.flywaydb.core.api.MigrationVersion.fromVersion("19")) < 0)
                    .map(i -> List.of(i.getVersion().toString(), String.valueOf(i.getChecksum()))).toList());
            assertEquals(1L, b.jdbc.queryForObject("SELECT COUNT(*) FROM usuarios WHERE id=930001", Long.class));
            assertEquals(bibliotecasAntes, b.jdbc.queryForObject("SELECT COUNT(*) FROM bibliotecas", Long.class));
            assertEquals(0L, b.jdbc.queryForObject("SELECT COUNT(*) FROM solicitacoes_criacao_biblioteca", Long.class));
            assertEquals(0L, b.jdbc.queryForObject("SELECT COUNT(*) FROM solicitacao_biblioteca_horarios", Long.class));
        }
    }

    @ParameterizedTest @ValueSource(strings = {"h2", "postgresql"})
    void bancoImpedeDuplicacaoContaAusenteVisibilidadeEDiasInvalidos(String tipo) {
        try (var b = banco(tipo, "19")) {
            conta(b.jdbc, 930002);
            conta(b.jdbc, 930003);
            UUID id = UUID.randomUUID();
            pedido(b.jdbc, id, 930002, "PUBLICA");
            pedido(b.jdbc, UUID.randomUUID(), 930003, "PRIVADA");
            assertThrows(DataIntegrityViolationException.class, () -> pedido(b.jdbc, UUID.randomUUID(), 930002, "PRIVADA"));
            assertThrows(DataIntegrityViolationException.class, () -> pedido(b.jdbc, UUID.randomUUID(), 9999999, "PUBLICA"));
            assertThrows(DataIntegrityViolationException.class, () -> b.jdbc.update(
                    "UPDATE solicitacoes_criacao_biblioteca SET visibilidade=? WHERE id=?", "OUTRA", id));
            assertThrows(DataIntegrityViolationException.class, () -> b.jdbc.update(
                    "UPDATE solicitacoes_criacao_biblioteca SET nome=? WHERE id=?", " ", id));
            for (int dia = 0; dia <= 6; dia++) horario(b.jdbc, id, dia, "09:00", "18:00");
            assertThrows(DataIntegrityViolationException.class, () -> horario(b.jdbc, id, 7, "09:00", "18:00"));
            assertThrows(DataIntegrityViolationException.class, () -> horario(b.jdbc, id, -1, "09:00", "18:00"));
            assertThrows(DataIntegrityViolationException.class, () -> horario(b.jdbc, id, 0, "09:00", "18:00"));
            assertThrows(DataIntegrityViolationException.class, () -> b.jdbc.update(
                    "UPDATE solicitacao_biblioteca_horarios SET fim=CAST(? AS TIME) WHERE solicitacao_id=? AND dia=0", "09:00", id));
            assertThrows(DataIntegrityViolationException.class, () -> horario(b.jdbc, UUID.randomUUID(), 0, "09:00", "18:00"));
            assertEquals(7L, b.jdbc.queryForObject("SELECT COUNT(*) FROM solicitacao_biblioteca_horarios", Long.class));
        }
    }

    @ParameterizedTest @ValueSource(strings = {"h2", "postgresql"})
    void concorrenciaPermiteApenasUmPedidoPendenteDaMesmaConta(String tipo) throws Exception {
        try (var b = banco(tipo, "19"); var executor = Executors.newFixedThreadPool(2)) {
            conta(b.jdbc, 930004);
            var prontas = new CountDownLatch(2);
            var iniciar = new CountDownLatch(1);
            java.util.concurrent.Callable<Boolean> inserir = () -> {
                prontas.countDown();
                if (!iniciar.await(5, TimeUnit.SECONDS)) throw new IllegalStateException("Início do ensaio expirado.");
                try { pedido(b.jdbc, UUID.randomUUID(), 930004, "PRIVADA"); return true; }
                catch (DataIntegrityViolationException erro) {
                    assertInstanceOf(SQLException.class, erro.getMostSpecificCause());
                    assertEquals("23505", ((SQLException) erro.getMostSpecificCause()).getSQLState());
                    return false;
                }
            };
            var primeira = executor.submit(inserir);
            var segunda = executor.submit(inserir);
            try { assertTrue(prontas.await(5, TimeUnit.SECONDS)); } finally { iniciar.countDown(); }
            assertNotEquals(primeira.get(10, TimeUnit.SECONDS), segunda.get(10, TimeUnit.SECONDS));
            assertEquals(1L, b.jdbc.queryForObject("SELECT COUNT(*) FROM solicitacoes_criacao_biblioteca", Long.class));
        }
    }

    @ParameterizedTest @ValueSource(strings = {"h2", "postgresql"})
    void exclusaoDaContaRemovePedidoEHorariosSemApagarBibliotecas(String tipo) {
        try (var b = banco(tipo, "19")) {
            conta(b.jdbc, 930005);
            UUID id = UUID.randomUUID();
            pedido(b.jdbc, id, 930005, "PUBLICA");
            horario(b.jdbc, id, 0, "08:00", "12:00");
            long bibliotecas = b.jdbc.queryForObject("SELECT COUNT(*) FROM bibliotecas", Long.class);
            b.jdbc.update("DELETE FROM usuarios WHERE id=?", 930005);
            assertEquals(0L, b.jdbc.queryForObject("SELECT COUNT(*) FROM solicitacoes_criacao_biblioteca", Long.class));
            assertEquals(0L, b.jdbc.queryForObject("SELECT COUNT(*) FROM solicitacao_biblioteca_horarios", Long.class));
            assertEquals(bibliotecas, b.jdbc.queryForObject("SELECT COUNT(*) FROM bibliotecas", Long.class));
        }
    }
}
