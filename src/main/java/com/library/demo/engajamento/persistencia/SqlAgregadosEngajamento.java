package com.library.demo.engajamento.persistencia;

import java.sql.SQLException;
import java.time.Instant;
import java.sql.Timestamp;
import java.util.Arrays;
import javax.sql.DataSource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/** Upsert atômico; a diferença H2/PostgreSQL fica restrita a este adaptador. */
@Component
public class SqlAgregadosEngajamento {
    private final JdbcTemplate jdbc;
    private final boolean postgres;
    public SqlAgregadosEngajamento(DataSource fonte) throws SQLException {
        jdbc = new JdbcTemplate(fonte);
        jdbc.setQueryTimeout(3);
        try (var conexao = fonte.getConnection()) {
            postgres = conexao.getMetaData().getDatabaseProductName().equals("PostgreSQL");
        }
    }
    public boolean postgres() { return postgres; }
    public JdbcTemplate jdbc() { return jdbc; }
    public void pagina(Instant hora, String pagina) {
        acumular("engajamento_paginas_hora", new String[]{"hora", "pagina"},
                new Object[]{Timestamp.from(hora), pagina}, new String[]{"visualizacoes"}, new long[]{1}, false);
    }
    public void uso(Instant hora, long sessoes, long medidas, long segundos, long galeria,
            long biblioteca, long reserva, long entradas) {
        acumular("engajamento_uso_hora", new String[]{"hora"}, new Object[]{Timestamp.from(hora)},
                new String[]{"sessoes", "medidas", "segundos", "galeria", "biblioteca", "reserva", "entradas"},
                new long[]{sessoes, medidas, segundos, galeria, biblioteca, reserva, entradas}, false);
    }
    public void pico(Instant hora, long pico) {
        acumular("engajamento_picos_hora", new String[]{"hora"}, new Object[]{Timestamp.from(hora)},
                new String[]{"pico"}, new long[]{pico}, true);
    }
    private void acumular(String tabela, String[] chaves, Object[] valoresChave,
            String[] campos, long[] valores, boolean maximo) {
        // Todos os identificadores SQL são constantes internas, nunca entrada HTTP.
        String colunas = String.join(",", chaves) + "," + String.join(",", campos);
        String marcadores = String.join(",", java.util.Collections.nCopies(chaves.length + campos.length, "?"));
        String atribuicoes = String.join(",", Arrays.stream(campos).map(c -> c + "=" + (maximo
                ? "GREATEST(t." + c + ",s." + c + ")" : "t." + c + "+s." + c)).toList());
        Object[] parametros = new Object[valoresChave.length + valores.length];
        System.arraycopy(valoresChave, 0, parametros, 0, valoresChave.length);
        for (int i = 0; i < valores.length; i++) parametros[valoresChave.length + i] = valores[i];
        if (postgres) {
            String atualizacoes = atribuicoes.replace("s.", "EXCLUDED.");
            jdbc.update("INSERT INTO " + tabela + " AS t (" + colunas + ") VALUES (" + marcadores
                    + ") ON CONFLICT (" + String.join(",", chaves) + ") DO UPDATE SET " + atualizacoes, parametros);
        } else {
            String condicao = String.join(" AND ", Arrays.stream(chaves).map(k -> k + "=?").toList());
            String atualizacoes = String.join(",", Arrays.stream(campos).map(k -> k + "=" + (maximo
                    ? "GREATEST(" + k + ",?)" : k + "+?")).toList());
            Object[] atualizar = new Object[parametros.length];
            for (int i = 0; i < valores.length; i++) atualizar[i] = valores[i];
            System.arraycopy(valoresChave, 0, atualizar, valores.length, valoresChave.length);
            String comando = "UPDATE " + tabela + " SET " + atualizacoes + " WHERE " + condicao;
            if (jdbc.update(comando, atualizar) == 0) {
                try { jdbc.update("INSERT INTO " + tabela + " (" + colunas + ") VALUES (" + marcadores + ")", parametros); }
                catch (org.springframework.dao.DuplicateKeyException disputa) {
                    // Somente H2: a violação não aborta a transação. PostgreSQL usa ON CONFLICT acima.
                    jdbc.update(comando, atualizar);
                }
            }
        }
    }
}
