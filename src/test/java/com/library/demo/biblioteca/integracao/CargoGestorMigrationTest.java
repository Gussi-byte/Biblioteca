package com.library.demo.biblioteca.integracao;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import com.library.demo.suporte.BancoPostgresTeste;

/** Instalação vazia, promoção do criador e atualização do cargo antigo para Gestor. */
class CargoGestorMigrationTest {
    private record Banco(DriverManagerDataSource fonte, JdbcTemplate jdbc, String tipo, String schema)
            implements AutoCloseable {
        Flyway migrar(String versao) {
            var flyway = Flyway.configure().dataSource(fonte).schemas(schema).defaultSchema(schema)
                    .locations("classpath:db/migration", "classpath:db/migration-" + tipo).target(versao).load();
            flyway.migrate(); return flyway;
        }

        @Override public void close() {
            if (tipo.equals("h2")) jdbc.execute("SHUTDOWN");
            else {
                if (!schema.matches("cargo_dono_[a-f0-9]{32}")) throw new IllegalStateException("Schema inesperado.");
                jdbc.execute("DROP SCHEMA " + schema + " CASCADE");
            }
        }
    }

    private Banco banco(String tipo) {
        var pg = BancoPostgresTeste.conexaoSeInformada();
        assumeTrue(!tipo.equals("postgresql") || pg.isPresent(), "PostgreSQL descartável não informado.");
        String schema = "cargo_dono_" + UUID.randomUUID().toString().replace("-", "");
        if (tipo.equals("h2")) schema = schema.toUpperCase(java.util.Locale.ROOT);
        var fonte = tipo.equals("postgresql")
                ? new DriverManagerDataSource(pg.orElseThrow().url() + "?currentSchema=" + schema,
                        pg.orElseThrow().usuario(), pg.orElseThrow().senha())
                : new DriverManagerDataSource("jdbc:h2:mem:" + schema + ";MODE=PostgreSQL;DB_CLOSE_DELAY=-1", "sa", "");
        if (tipo.equals("h2")) {
            new JdbcTemplate(fonte).execute("CREATE SCHEMA " + schema);
            fonte.setUrl(fonte.getUrl() + ";SCHEMA=" + schema);
        }
        return new Banco(fonte, new JdbcTemplate(fonte), tipo, schema);
    }

    @ParameterizedTest @ValueSource(strings = { "h2", "postgresql" })
    void instalaEmBancoVazioSemInventarGestorParaBibliotecaLegada(String tipo) {
        try (var b = banco(tipo)) {
            assertEquals("23", b.migrar("23").info().current().getVersion().toString());
            assertEquals(0L, b.jdbc.queryForObject("select count(*) from usuario_biblioteca where perfil in ('DONO','GESTOR')", Long.class));
        }
    }

    @ParameterizedTest @ValueSource(strings = { "h2", "postgresql" })
    void promoveSomenteCriadorSemAlterarContaGlobalOutrosCargosOuEstadoDoVinculo(String tipo) {
        try (var b = banco(tipo)) {
            b.migrar("21");
            b.jdbc.update("""
                    insert into usuarios(id,nome_usuario,email,senha,perfil,ativo,criado_em,atualizado_em)
                    values (964001,'Criador','criador@biblioteca.test','hash','LEITOR',true,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP),
                           (964002,'Administrador','admin@biblioteca.test','hash','LEITOR',true,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP)
                    """);
            b.jdbc.update("""
                    insert into bibliotecas(id,nome,slug,ativa,visibilidade,proprietario_id,criado_em,atualizado_em)
                    values (964001,'Criada','criada',true,'PUBLICA',964001,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP),
                           (964002,'Legada','legada',true,'PUBLICA',null,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP)
                    """);
            b.jdbc.update("""
                    insert into usuario_biblioteca(usuario_id,biblioteca_id,perfil,ativo,criado_em,atualizado_em)
                    values (964001,964001,'ADMINISTRADOR',false,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP),
                           (964002,964001,'ADMINISTRADOR',true,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP),
                           (964001,964002,'LEITOR',true,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP),
                           (964002,964002,'ADMINISTRADOR',true,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP)
                    """);
            b.migrar("22");
            assertEquals("DONO", perfil(b, 964001, 964001));
            b.jdbc.update("""
                    insert into historico_gestao_usuarios(biblioteca_id,usuario_id,operador_id,tipo,valor_anterior,valor_novo,criado_em)
                    values (964001,964001,964002,'PERFIL','DONO','ADMINISTRADOR',CURRENT_TIMESTAMP),
                           (964001,964002,964001,'PERFIL','LEITOR','DONO',CURRENT_TIMESTAMP)
                    """);
            b.jdbc.update("update usuarios set perfil='DONO' where id=964002");
            b.migrar("23");
            assertEquals("GESTOR", perfil(b, 964001, 964001));
            assertEquals("GESTOR", b.jdbc.queryForObject("select perfil from usuarios where id=964002", String.class));
            assertEquals("GESTOR", b.jdbc.queryForObject("select valor_anterior from historico_gestao_usuarios where usuario_id=964001", String.class));
            assertEquals("GESTOR", b.jdbc.queryForObject("select valor_novo from historico_gestao_usuarios where usuario_id=964002", String.class));
            assertFalse(b.jdbc.queryForObject("select ativo from usuario_biblioteca where usuario_id=964001 and biblioteca_id=964001", Boolean.class));
            assertEquals("ADMINISTRADOR", perfil(b, 964002, 964001));
            assertEquals("LEITOR", perfil(b, 964001, 964002));
            assertEquals("ADMINISTRADOR", perfil(b, 964002, 964002));
            assertEquals("LEITOR", b.jdbc.queryForObject("select perfil from usuarios where id=964001", String.class));
        }
    }

    private String perfil(Banco b, long usuario, long biblioteca) {
        return b.jdbc.queryForObject("select perfil from usuario_biblioteca where usuario_id=? and biblioteca_id=?",
                String.class, usuario, biblioteca);
    }
}
