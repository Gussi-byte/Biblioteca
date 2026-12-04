package com.library.demo.engajamento.persistencia;

import java.sql.Timestamp;
import java.time.Instant;
import java.time.Duration;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Expiração por data real, com lotes pequenos; não depende de rotação de arquivos. */
@Repository
@Transactional(propagation = Propagation.REQUIRES_NEW, timeout = 4)
public class ManutencaoEngajamentoRepository {
    public static final int TAMANHO_LOTE = 1000;
    private final SqlAgregadosEngajamento sql;
    public ManutencaoEngajamentoRepository(SqlAgregadosEngajamento sql) { this.sql = sql; }
    public void inicializar(Instant agora) {
        // Também funciona com duas instâncias iniciando ao mesmo tempo, preservando o início original.
        sql.jdbc().update(sql.postgres()
                ? "INSERT INTO engajamento_controle(id,iniciado_em) VALUES (1,?) ON CONFLICT(id) DO NOTHING"
                : "MERGE INTO engajamento_controle t USING (VALUES (1,?)) s(id,iniciado_em) ON t.id=s.id WHEN NOT MATCHED THEN INSERT(id,iniciado_em) VALUES(s.id,s.iniciado_em)",
                Timestamp.from(agora));
    }
    public void amostrar(Instant agora) {
        Long ativos = sql.jdbc().queryForObject("SELECT COUNT(*) FROM engajamento_sessoes WHERE ultima_atividade > ? AND inicio > ?",
                Long.class, Timestamp.from(agora.minusSeconds(90)), Timestamp.from(agora.minus(Duration.ofHours(24))));
        sql.pico(ColetaEngajamentoRepository.hora(agora), ativos == null ? 0 : ativos);
        if (sql.jdbc().update("UPDATE engajamento_controle SET ultima_amostra=? WHERE id=1", Timestamp.from(agora)) == 0) {
            // Retoma após falha inicial, sem executar INSERT a cada amostra saudável.
            inicializar(agora);
            sql.jdbc().update("UPDATE engajamento_controle SET ultima_amostra=? WHERE id=1", Timestamp.from(agora));
        }
    }
    public boolean haExpirados(Instant agora) {
        Integer sessoes = sql.jdbc().queryForObject("SELECT CASE WHEN EXISTS(SELECT 1 FROM engajamento_sessoes WHERE inicio <= ?) THEN 1 ELSE 0 END",
                Integer.class, Timestamp.from(agora.minus(Duration.ofDays(30))));
        if (sessoes != null && sessoes == 1) return true;
        for (String tabela : new String[]{"engajamento_paginas_hora", "engajamento_uso_hora", "engajamento_picos_hora"}) {
            Integer antigos = sql.jdbc().queryForObject("SELECT CASE WHEN EXISTS(SELECT 1 FROM " + tabela + " WHERE hora <= ?) THEN 1 ELSE 0 END",
                    Integer.class, Timestamp.from(agora.minus(Duration.ofDays(90))));
            if (antigos != null && antigos == 1) return true;
        }
        return false;
    }
    /** No máximo quatro lotes por chamada; o agendamento retoma eventual atraso. */
    public int expirar(Instant agora) {
        int removidos = sql.jdbc().update("DELETE FROM engajamento_sessoes WHERE id IN (SELECT id FROM engajamento_sessoes WHERE inicio <= ? ORDER BY inicio LIMIT ?)",
                Timestamp.from(agora.minus(Duration.ofDays(30))), TAMANHO_LOTE);
        for (String tabela : new String[]{"engajamento_paginas_hora", "engajamento_uso_hora", "engajamento_picos_hora"}) {
            // Apaga por hora em vez de (hora,página): o limite de páginas por hora é o catálogo fechado.
            removidos += sql.jdbc().update("DELETE FROM " + tabela + " WHERE hora IN (SELECT DISTINCT hora FROM " + tabela + " WHERE hora <= ? ORDER BY hora LIMIT ?)",
                    Timestamp.from(agora.minus(Duration.ofDays(90))), TAMANHO_LOTE);
        }
        return removidos;
    }
}
