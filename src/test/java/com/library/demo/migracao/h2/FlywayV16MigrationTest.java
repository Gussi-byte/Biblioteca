package com.library.demo.migracao.h2;

import static org.junit.jupiter.api.Assertions.*;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.MigrationVersion;
import org.junit.jupiter.api.Test;

/** Confere a migration V16 no H2: preferência de tema por conta. */
class FlywayV16MigrationTest {
    @Test
    void upgradeDeV15PreservaContaEValidaPreferenciaSemBackfillAutomatico() throws Exception {
        String url = "jdbc:h2:mem:tema_upgrade_" + UUID.randomUUID() + ";MODE=PostgreSQL;DB_CLOSE_DELAY=-1";
        Flyway.configure().dataSource(url, "sa", "")
                .locations("classpath:db/migration", "classpath:db/migration-h2")
                .target(MigrationVersion.fromVersion("15")).load().migrate();
        try (var conexao = DriverManager.getConnection(url, "sa", ""); var sql = conexao.createStatement()) {
            sql.executeUpdate("""
                    INSERT INTO usuarios (id, nome_usuario, email, senha, perfil, ativo, criado_em, atualizado_em)
                    VALUES (10001, 'Conta anterior', 'anterior@biblioteca.test', 'hash-anterior',
                            'ADMINISTRADOR', true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
                    """);
        }
        Flyway.configure().dataSource(url, "sa", "")
                .locations("classpath:db/migration", "classpath:db/migration-h2").load().migrate();
        try (var conexao = DriverManager.getConnection(url, "sa", ""); var sql = conexao.createStatement()) {
            try (var conta = sql.executeQuery("select senha, perfil from usuarios where id = 10001")) {
                assertTrue(conta.next());
                assertEquals("hash-anterior", conta.getString(1));
                assertEquals("ADMINISTRADOR", conta.getString(2));
            }
            try (var temas = sql.executeQuery("select count(*) from preferencias_portal_usuario")) {
                assertTrue(temas.next());
                assertEquals(0, temas.getInt(1));
            }
            assertThrows(SQLException.class,
                    () -> sql.executeUpdate("insert into preferencias_portal_usuario values (10001, 'INVALID')"));
            assertThrows(SQLException.class,
                    () -> sql.executeUpdate("insert into preferencias_portal_usuario values (99999, 'CLARO')"));
            assertEquals(1, sql.executeUpdate("insert into preferencias_portal_usuario values (10001, 'ESCURO')"));
            sql.executeUpdate("delete from usuarios where id = 10001");
            try (var temas = sql.executeQuery("select count(*) from preferencias_portal_usuario")) {
                assertTrue(temas.next());
                assertEquals(0, temas.getInt(1));
            }
        }
    }
}
