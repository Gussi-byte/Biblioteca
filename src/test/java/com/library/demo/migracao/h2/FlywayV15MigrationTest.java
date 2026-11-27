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

/** Confirma os dados públicos iniciais usados pelo card institucional. */
class FlywayV15MigrationTest {

        @Test
        void devePreencherDetalhesPublicosDaBibliotecaMunicipal() throws Exception {
                String url = "jdbc:h2:mem:flyway_v15_"
                                + UUID.randomUUID()
                                + ";MODE=PostgreSQL;DB_CLOSE_DELAY=-1";

                Flyway.configure()
                                .dataSource(url, "sa", "")
                                .locations("classpath:db/migration", "classpath:db/migration-h2")
                                .target(MigrationVersion.fromVersion("15"))
                                .load()
                                .migrate();

                try (Connection conexao = DriverManager.getConnection(url, "sa", "");
                                Statement consulta = conexao.createStatement();
                                ResultSet resultado = consulta.executeQuery("""
                                                SELECT descricao, localizacao, cidade, pais
                                                FROM bibliotecas
                                                WHERE slug = 'biblioteca-municipal'
                                                """)) {
                        resultado.next();
                        assertEquals(
                                        "Biblioteca pública dedicada ao acesso à leitura, cultura e informação.",
                                        resultado.getString("descricao"));
                        assertEquals("Unidade principal", resultado.getString("localizacao"));
                        assertEquals("Pires do Rio - GO", resultado.getString("cidade"));
                        assertEquals("Brasil", resultado.getString("pais"));
                }
        }
}
