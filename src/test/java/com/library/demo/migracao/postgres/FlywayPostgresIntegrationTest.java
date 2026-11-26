package com.library.demo.migracao.postgres;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/**
 * Confirma que as migrations e o mapeamento JPA são válidos no mesmo banco
 * usado nos ambientes reais. O teste só é habilitado quando o CI fornece o
 * PostgreSQL de integração.
 */
@EnabledIfEnvironmentVariable(named = "TEST_POSTGRES_URL", matches = "jdbc:postgresql:.+")
@SpringBootTest(properties = {
                "spring.jpa.hibernate.ddl-auto=validate",
                "spring.flyway.enabled=true",
                "spring.flyway.baseline-on-migrate=false",
                "spring.jpa.show-sql=false",
                "debug=false",
                "logging.level.root=WARN",
                "spring.main.banner-mode=off",
                "biblioteca.notificacao.verificacao-lembretes-ms=3600000",
                "biblioteca.reserva.verificacao-expiracao-ms=3600000",
                "spring.security.oauth2.client.registration.google.client-id=test-client-id",
                "spring.security.oauth2.client.registration.google.client-secret=test-client-secret"
})
class FlywayPostgresIntegrationTest {

        @Autowired
        private JdbcTemplate jdbc;

        @DynamicPropertySource
        static void configurarPostgres(DynamicPropertyRegistry propriedades) {
                propriedades.add(
                                "spring.datasource.url",
                                () -> System.getenv("TEST_POSTGRES_URL"));
                propriedades.add(
                                "spring.datasource.username",
                                () -> System.getenv("TEST_POSTGRES_USERNAME"));
                propriedades.add(
                                "spring.datasource.password",
                                () -> System.getenv("TEST_POSTGRES_PASSWORD"));
                propriedades.add(
                                "spring.datasource.driver-class-name",
                                () -> "org.postgresql.Driver");
        }

        @Test
        void deveAplicarSchemaInicialEValidarEntidadesNoPostgres() {
                String banco = jdbc.queryForObject("select current_database()", String.class);
                Integer migracoes = jdbc.queryForObject(
                                "select count(*) from flyway_schema_history "
                                                + "where version in ('1', '2', '3', '4', '5', '6', "
                                                + "'7', '8', '9', '10', '11', '12', '13', '14', '15', '16') "
                                                + "and success = true",
                                Integer.class);
                String tabelaObras = jdbc.queryForObject(
                                "select to_regclass('public.obras')::text",
                                String.class);

                assertNotNull(banco);
                String tabelaEdicoes = jdbc.queryForObject(
                                "select to_regclass('public.edicoes')::text",
                                String.class);
                String tabelaObrasBibliograficas = jdbc.queryForObject(
                                "select to_regclass('public.obras_bibliograficas')::text",
                                String.class);
                String tabelaRegistrosAcervo = jdbc.queryForObject(
                                "select to_regclass('public.registros_acervo')::text",
                                String.class);
                String tabelaExemplares = jdbc.queryForObject(
                                "select to_regclass('public.exemplares')::text",
                                String.class);
                String tabelaCategoriasBibliograficas = jdbc.queryForObject(
                                "select to_regclass('public.obra_bibliografica_categoria')::text",
                                String.class);
                String tabelaHistoricoGestaoUsuarios = jdbc.queryForObject(
                                "select to_regclass('public.historico_gestao_usuarios')::text",
                                String.class);
                String tabelaTokensPersistentes = jdbc.queryForObject(
                                "select to_regclass('public.persistent_logins')::text",
                                String.class);

                String colunaExemplarEmprestimo = jdbc.queryForObject(
                                "select column_name from information_schema.columns "
                                                + "where table_schema = 'public' and table_name = 'emprestimos' "
                                                + "and column_name = 'exemplar_id'",
                                String.class);
                String colunaRegistroEmprestimo = jdbc.queryForObject(
                                "select column_name from information_schema.columns "
                                                + "where table_schema = 'public' and table_name = 'emprestimos' "
                                                + "and column_name = 'registro_acervo_id'",
                                String.class);
                String colunaRegistroReserva = jdbc.queryForObject(
                                "select column_name from information_schema.columns "
                                                + "where table_schema = 'public' and table_name = 'reservas' "
                                                + "and column_name = 'registro_acervo_id'",
                                String.class);
                String colunaReservaEmprestimo = jdbc.queryForObject(
                                "select column_name from information_schema.columns "
                                                + "where table_schema = 'public' and table_name = 'emprestimos' "
                                                + "and column_name = 'reserva_id'",
                                String.class);
                Integer colunasPortalBibliotecas = jdbc.queryForObject(
                                "select count(*) from information_schema.columns "
                                                + "where table_schema = 'public' and table_name = 'bibliotecas' "
                                                + "and column_name in ('visibilidade', 'descricao', 'localizacao', "
                                                + "'cidade', 'pais')",
                                Integer.class);

                assertEquals(16, migracoes);
                assertEquals("preferencias_portal_usuario", jdbc.queryForObject(
                                "select to_regclass('public.preferencias_portal_usuario')::text", String.class));
                assertEquals("obras", tabelaObras);
                assertEquals("obras_bibliograficas", tabelaObrasBibliograficas);
                assertEquals("edicoes", tabelaEdicoes);
                assertEquals("registros_acervo", tabelaRegistrosAcervo);
                assertEquals("exemplares", tabelaExemplares);
                assertEquals("obra_bibliografica_categoria", tabelaCategoriasBibliograficas);
                assertEquals("historico_gestao_usuarios", tabelaHistoricoGestaoUsuarios);
                assertEquals("persistent_logins", tabelaTokensPersistentes);
                assertEquals("exemplar_id", colunaExemplarEmprestimo);
                assertEquals("registro_acervo_id", colunaRegistroEmprestimo);
                assertEquals("registro_acervo_id", colunaRegistroReserva);
                assertEquals("reserva_id", colunaReservaEmprestimo);
                assertEquals(5, colunasPortalBibliotecas);
        }
}
