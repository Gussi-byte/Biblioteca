package com.library.demo.engajamento;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;
import java.sql.Timestamp;
import java.time.*;
import java.util.UUID;
import java.util.concurrent.*;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.transaction.support.TransactionTemplate;
import com.library.demo.engajamento.dominio.PaginaEngajamento;
import com.library.demo.suporte.BancoPostgresTeste;
import com.library.demo.engajamento.persistencia.*;

/** Exercita a migration, concorrência, contagem e expiração em bancos sintéticos isolados. */
class EngajamentoPersistenciaTest {
    private static final Instant AGORA = Instant.parse("2026-12-03T15:00:00Z");
    private static final long CONTA = 810001;
    private record Banco(JdbcTemplate jdbc, ColetaEngajamentoRepository coleta,
            ManutencaoEngajamentoRepository limpeza, ConsultaEngajamentoRepository consulta, TransactionTemplate tx) {
        <T> T executar(java.util.function.Supplier<T> acao) { return tx.execute(estado -> acao.get()); }
        long total(String expressao, String tabela) { return jdbc.queryForObject("SELECT " + expressao + " FROM " + tabela, Long.class); }
    }
    private Runnable descarte = () -> {};

    @AfterEach
    void descartarBancoSintetico() {
        descarte.run();
    }

    private Banco banco(String tipo) {
        boolean postgres = tipo.equals("postgres");
        var pg = BancoPostgresTeste.conexaoSeInformada();
        assumeTrue(!postgres || pg.isPresent(), "PostgreSQL sintético não solicitado nesta execução");
        String esquema = "engajamento_teste_" + UUID.randomUUID().toString().replace("-", "");
        var fonte = postgres
                ? new DriverManagerDataSource(pg.orElseThrow().url() + "?currentSchema=" + esquema,
                        pg.orElseThrow().usuario(), pg.orElseThrow().senha())
                : new DriverManagerDataSource("jdbc:h2:mem:" + esquema + ";MODE=PostgreSQL;DB_CLOSE_DELAY=-1", "sa", "");
        var jdbc = new JdbcTemplate(fonte);
        jdbc.setQueryTimeout(5);
        // Somente o schema gerado nesta execução; nunca PUBLIC ou schema fornecido por entrada.
        descarte = () -> {
            if (postgres) jdbc.execute("DROP SCHEMA IF EXISTS \"" + esquema + "\" CASCADE");
            else jdbc.execute("SHUTDOWN");
        };
        var configuracao = Flyway.configure().dataSource(fonte).schemas(tipo.equals("h2") ? "PUBLIC" : esquema)
                .locations("classpath:db/migration", tipo.equals("h2") ? "classpath:db/migration-h2" : "classpath:db/migration-postgresql");
        configuracao.target("16").load().migrate();
        jdbc.update("INSERT INTO usuarios(id,nome_usuario,email,senha,perfil,ativo,criado_em,atualizado_em) VALUES (?,?,'sintetico@biblioteca.test','hash-teste','LEITOR',true,?,?)",
                CONTA, "Conta sintética", Timestamp.from(AGORA), Timestamp.from(AGORA));
        // Upgrade preserva a conta anterior e não inventa sessões históricas.
        configuracao.target("18").load().migrate();
        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM usuarios WHERE id=?", Integer.class, CONTA));
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM engajamento_sessoes", Integer.class));
        try {
            var sql = new SqlAgregadosEngajamento(fonte);
            var banco = new Banco(jdbc, new ColetaEngajamentoRepository(sql), new ManutencaoEngajamentoRepository(sql), new ConsultaEngajamentoRepository(sql),
                    new TransactionTemplate(new DataSourceTransactionManager(fonte)));
            banco.executar(() -> { banco.limpeza.inicializar(AGORA); return null; });
            return banco;
        } catch (java.sql.SQLException erro) { throw new IllegalStateException(erro); }
    }

    @ParameterizedTest @ValueSource(strings = {"h2", "postgres"})
    void publicaContaRepeticoesSemCriarIdentidadeOuSessao(String tipo) {
        var b = banco(tipo);
        for (int i = 0; i < 3; i++) b.executar(() -> { b.coleta.paginaPublica(PaginaEngajamento.PORTAL_INICIO, AGORA); return null; });
        assertEquals(3, b.total("SUM(visualizacoes)", "engajamento_paginas_hora"));
        assertEquals(0, b.total("COUNT(*)", "engajamento_sessoes"));
    }

    @ParameterizedTest @ValueSource(strings = {"h2", "postgres"})
    void abasNaoDuplicamDuracaoENaoContamTempoAbandonado(String tipo) {
        var b = banco(tipo);
        String id = b.executar(() -> b.coleta.paginaAutenticada(PaginaEngajamento.PORTAL_INICIO, CONTA, "", AGORA));
        assertEquals(id, b.executar(() -> b.coleta.paginaAutenticada(PaginaEngajamento.PORTAL_INICIO, CONTA, id, AGORA)));
        b.executar(() -> b.coleta.atividade(CONTA, id, AGORA.plusSeconds(30)));
        b.executar(() -> b.coleta.atividade(CONTA, id, AGORA.plusSeconds(30)));
        b.executar(() -> b.coleta.atividade(CONTA, id, AGORA.plusSeconds(60)));
        assertEquals(60, b.total("SUM(segundos)", "engajamento_uso_hora"));
        assertEquals(1, b.total("SUM(medidas)", "engajamento_uso_hora"));
        b.executar(() -> b.coleta.atividade(CONTA, id, AGORA.plusSeconds(600)));
        assertEquals(60, b.total("SUM(segundos)", "engajamento_uso_hora"), "Dez minutos sem sinal não viram dez minutos de uso");
        String nova = b.executar(() -> b.coleta.atividade(CONTA, id, AGORA.plusSeconds(2500)));
        assertNotEquals(id, nova);
        assertEquals(2, b.total("COUNT(*)", "engajamento_sessoes"));
        assertEquals(2, b.total("COUNT(ultima_atividade)", "engajamento_sessoes"), "Primeiro sinal da nova visita registra presença, sem inventar duração");
    }

    @ParameterizedTest @ValueSource(strings = {"h2", "postgres"})
    void funilExigeOrdemENaoDuplicaReservasNaMesmaVisita(String tipo) {
        var b = banco(tipo);
        String id = b.executar(() -> b.coleta.paginaAutenticada(PaginaEngajamento.BIBLIOTECA_INICIO, CONTA, "", AGORA));
        b.executar(() -> { b.coleta.reserva(CONTA, id, AGORA); return null; });
        assertEquals(0, b.total("SUM(reserva)", "engajamento_uso_hora"));
        b.executar(() -> b.coleta.paginaAutenticada(PaginaEngajamento.PORTAL_GALERIA, CONTA, id, AGORA));
        b.executar(() -> b.coleta.paginaAutenticada(PaginaEngajamento.BIBLIOTECA_ACERVO, CONTA, id, AGORA));
        for (int i = 0; i < 2; i++) b.executar(() -> { b.coleta.reserva(CONTA, id, AGORA); return null; });
        assertEquals(1, b.total("SUM(sessoes)", "engajamento_uso_hora"));
        assertEquals(1, b.total("SUM(galeria)", "engajamento_uso_hora"));
        assertEquals(1, b.total("SUM(biblioteca)", "engajamento_uso_hora"));
        assertEquals(1, b.total("SUM(reserva)", "engajamento_uso_hora"));
        assertEquals(1, b.total("SUM(entradas)", "engajamento_uso_hora"));
    }

    @ParameterizedTest @ValueSource(strings = {"h2", "postgres"})
    void expiraDetalhesEm30DiasETotaisEm90SemApagarRecentes(String tipo) {
        var b = banco(tipo);
        b.executar(() -> b.coleta.paginaAutenticada(PaginaEngajamento.PORTAL_INICIO, CONTA, "", AGORA.minus(Duration.ofDays(30))));
        b.executar(() -> { b.coleta.paginaPublica(PaginaEngajamento.PORTAL_INICIO, AGORA.minus(Duration.ofDays(90))); return null; });
        b.executar(() -> b.coleta.paginaAutenticada(PaginaEngajamento.PORTAL_INICIO, CONTA, "", AGORA.minus(Duration.ofDays(29))));
        b.executar(() -> { b.limpeza.expirar(AGORA); return null; });
        assertEquals(1, b.total("COUNT(*)", "engajamento_sessoes"));
        assertEquals(2, b.total("SUM(visualizacoes)", "engajamento_paginas_hora"));
        assertEquals(2, b.total("SUM(sessoes)", "engajamento_uso_hora"), "Totais permanecem após expirar os detalhes");
        b.jdbc.update("DELETE FROM usuarios WHERE id=?", CONTA);
        assertEquals(0, b.total("COUNT(*)", "engajamento_sessoes"), "Exclusão global remove o vínculo identificável");
    }

    @ParameterizedTest @ValueSource(strings = {"h2", "postgres"})
    void picosUsamPresencaRecenteEMaximoNaoSoma(String tipo) {
        var b = banco(tipo);
        String id = b.executar(() -> b.coleta.paginaAutenticada(PaginaEngajamento.PORTAL_INICIO, CONTA, "", AGORA));
        b.executar(() -> b.coleta.atividade(CONTA, id, AGORA.plusSeconds(30)));
        b.executar(() -> { b.limpeza.amostrar(AGORA.plusSeconds(31)); return null; });
        b.executar(() -> { b.limpeza.amostrar(AGORA.plusSeconds(32)); return null; });
        b.executar(() -> { b.limpeza.amostrar(AGORA.plusSeconds(150)); return null; });
        assertEquals(1, b.total("SUM(pico)", "engajamento_picos_hora"));
    }

    @ParameterizedTest @ValueSource(strings = {"h2", "postgres"})
    void upsertConcorrenteNaoPerdeVisualizacoes(String tipo) throws Exception {
        var b = banco(tipo);
        try (var executor = Executors.newFixedThreadPool(4)) {
            var tarefas = new java.util.ArrayList<Callable<Void>>();
            for (int i = 0; i < 40; i++) tarefas.add(() -> b.executar(() -> {
                b.coleta.paginaPublica(PaginaEngajamento.PORTAL_INICIO, AGORA); return null;
            }));
            for (var resultado : executor.invokeAll(tarefas)) resultado.get();
        }
        assertEquals(40, b.total("SUM(visualizacoes)", "engajamento_paginas_hora"));
    }
    @ParameterizedTest @ValueSource(strings = {"h2", "postgres"})
    void limpezaTrabalhaEmLotesERetomaPendencias(String tipo) {
        var b = banco(tipo);
        var antigo = Timestamp.from(AGORA.minus(Duration.ofDays(31)));
        var registros = new java.util.ArrayList<Object[]>();
        for (int i = 0; i < 1002; i++) registros.add(new Object[]{UUID.randomUUID().toString(), CONTA, antigo, antigo});
        b.jdbc.batchUpdate("INSERT INTO engajamento_sessoes(id,usuario_id,inicio,ultimo_sinal) VALUES (?,?,?,?)", registros);
        b.executar(() -> { b.limpeza.expirar(AGORA); return null; });
        assertEquals(2, b.total("COUNT(*)", "engajamento_sessoes"));
        assertTrue(b.executar(() -> b.limpeza.haExpirados(AGORA)));
        b.executar(() -> { b.limpeza.expirar(AGORA); return null; });
        assertFalse(b.executar(() -> b.limpeza.haExpirados(AGORA)));
    }

    @ParameterizedTest @ValueSource(strings = {"h2", "postgres"})
    void semanaCivilNaoMudaQuandoUtcJaEntrouNoDomingo(String tipo) {
        var b = banco(tipo);
        // Em São Paulo ainda é sábado; no legado criado_em está no fuso UTC da JVM simulada.
        var instante = Instant.parse("2026-12-06T01:00:00Z");
        b.jdbc.update("UPDATE usuarios SET criado_em=? WHERE id=?", Timestamp.valueOf("2026-12-06 00:30:00"), CONTA);
        var propriedades = new com.library.demo.engajamento.configuracao.PropriedadesEngajamento();
        var metricas = new io.micrometer.core.instrument.simple.SimpleMeterRegistry();
        try {
            var servico = new com.library.demo.engajamento.aplicacao.PainelEngajamentoService(b.consulta, propriedades,
                    new com.library.demo.engajamento.aplicacao.EstadoColetaEngajamento(metricas), Clock.fixed(instante, ZoneOffset.UTC));
            var painel = servico.consultar();
            assertEquals(LocalDate.parse("2026-12-05"), painel.referencia());
            assertEquals(1, painel.cadastrosSemana());
            assertTrue(painel.picosSimultaneos().stream().allMatch(d -> d.valores().stream().allMatch(java.util.Objects::isNull)),
                    "Ausência de amostra não vira zero de simultaneidade");
            b.jdbc.update("UPDATE usuarios SET criado_em=? WHERE id=?", Timestamp.valueOf("2026-11-29 02:59:00"), CONTA);
            assertEquals(0, servico.consultar().cadastrosSemana(), "O sábado anterior em São Paulo não pertence à semana");
        } finally { metricas.close(); }
    }

    @ParameterizedTest @ValueSource(strings = {"h2", "postgres"})
    void amostragemRecuperaControleAusenteSemReescreverInicioExistente(String tipo) {
        var b = banco(tipo);
        b.jdbc.update("DELETE FROM engajamento_controle");
        b.executar(() -> { b.limpeza.amostrar(AGORA); return null; });
        b.executar(() -> { b.limpeza.amostrar(AGORA.plusSeconds(30)); return null; });
        assertEquals(AGORA, b.jdbc.queryForObject("SELECT iniciado_em FROM engajamento_controle", Timestamp.class).toInstant());
        assertEquals(AGORA.plusSeconds(30), b.jdbc.queryForObject("SELECT ultima_amostra FROM engajamento_controle", Timestamp.class).toInstant());
        assertEquals(0, b.total("SUM(pico)", "engajamento_picos_hora"));
    }

    @org.junit.jupiter.api.Test
    void falhaNoMeioDaGravacaoDesfazContadorSemAfetarLeituraAnterior() {
        var b = banco("h2");
        b.executar(() -> { b.coleta.paginaPublica(PaginaEngajamento.PORTAL_INICIO, AGORA); return null; });
        // A página é incrementada primeiro; a conta inexistente falha depois. Tudo precisa voltar ao estado anterior.
        assertThrows(org.springframework.dao.DataIntegrityViolationException.class,
                () -> b.executar(() -> b.coleta.paginaAutenticada(PaginaEngajamento.PORTAL_INICIO, CONTA + 10, "", AGORA)));
        assertEquals(1, b.total("SUM(visualizacoes)", "engajamento_paginas_hora"));
        assertEquals(0, b.total("COUNT(*)", "engajamento_sessoes"));
        assertEquals(0, b.total("COUNT(*)", "engajamento_uso_hora"));
    }

}
