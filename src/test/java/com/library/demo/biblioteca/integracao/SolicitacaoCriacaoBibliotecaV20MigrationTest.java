package com.library.demo.biblioteca.integracao;

import static org.junit.jupiter.api.Assertions.*;
import java.sql.*;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import com.library.demo.suporte.BancoPostgresTeste;

/** Upgrade real de V19, com dados anteriores, em schema descartável próprio. */
class SolicitacaoCriacaoBibliotecaV20MigrationTest {
    @Test void preservaFilaAnteriorELiberaNovaPendenciaSomenteAposEncerramento() throws Exception {
        String schema = "criacao_v20_" + UUID.randomUUID().toString().replace("-", "");
        var conexao = BancoPostgresTeste.conexaoSeInformada();
        var fonte = new DriverManagerDataSource();
        String tipo;
        if (conexao.isPresent()) {
            var c = conexao.get();
            fonte.setUrl(c.url()); fonte.setUsername(c.usuario()); fonte.setPassword(c.senha()); tipo = "postgresql";
        } else {
            fonte.setUrl("jdbc:h2:mem:" + schema + ";MODE=PostgreSQL;DB_CLOSE_DELAY=-1");
            fonte.setUsername("sa"); fonte.setPassword(""); tipo = "h2";
        }
        try {
            var anterior = Flyway.configure().dataSource(fonte).schemas(schema).defaultSchema(schema)
                    .locations("classpath:db/migration", "classpath:db/migration-" + tipo).target("19").load();
            anterior.migrate();
            UUID id = UUID.randomUUID();
            try (var c = fonte.getConnection()) {
                c.setSchema(schema);
                c.createStatement().executeUpdate("insert into usuarios(id,nome_usuario,email,senha,perfil,ativo,criado_em,atualizado_em) values (962001,'Upgrade sintético','upgrade@biblioteca.test','hash','LEITOR',true,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP)");
                try (var s = c.prepareStatement("insert into solicitacoes_criacao_biblioteca(id,solicitante_id,nome,visibilidade,pais,cidade,criado_em) values (?,962001,'Antes da V20','PRIVADA','Brasil','Recife',CURRENT_TIMESTAMP)")) {
                    s.setObject(1,id); s.executeUpdate();
                }
            }
            var atual = Flyway.configure().dataSource(fonte).schemas(schema).defaultSchema(schema)
                    .locations("classpath:db/migration", "classpath:db/migration-" + tipo).target("20").load();
            atual.migrate();
            assertEquals("20", atual.info().current().getVersion().toString());
            try (var c = fonte.getConnection()) {
                c.setSchema(schema);
                try (var r = c.createStatement().executeQuery("select estado,chave_envio,pendencia,nome from solicitacoes_criacao_biblioteca")) {
                    assertTrue(r.next()); assertEquals("PENDENTE",r.getString(1));
                    assertEquals(id.toString(),r.getObject(2).toString()); assertTrue(r.getBoolean(3));
                    assertEquals("Antes da V20",r.getString(4));
                }
                String inserir = "insert into solicitacoes_criacao_biblioteca(id,solicitante_id,chave_envio,nome,visibilidade,pais,cidade,criado_em) values (?,962001,?,'Depois da V20','PUBLICA','Brasil','Recife',CURRENT_TIMESTAMP)";
                try (var s = c.prepareStatement(inserir)) {
                    s.setObject(1,UUID.randomUUID()); s.setObject(2,UUID.randomUUID());
                    assertThrows(SQLException.class,s::executeUpdate);
                }
                c.createStatement().executeUpdate("update solicitacoes_criacao_biblioteca set estado='RECUSADA',pendencia=null,decidido_em=CURRENT_TIMESTAMP");
                try (var s = c.prepareStatement(inserir)) {
                    s.setObject(1,UUID.randomUUID()); s.setObject(2,UUID.randomUUID());
                    assertEquals(1,s.executeUpdate());
                }
                try (var r = c.createStatement().executeQuery("select count(*) from bibliotecas where proprietario_id is not null")) {
                    r.next(); assertEquals(0,r.getInt(1));
                }
            }
        } finally {
            assertTrue(schema.matches("criacao_v20_[a-f0-9]{32}"));
            try (var c = fonte.getConnection()) { c.createStatement().execute("drop schema if exists " + schema + " cascade"); }
        }
    }
}
