package com.library.demo.compartilhado.web;

import java.sql.SQLException;
import java.util.ArrayDeque;
import java.util.Collections;
import java.util.IdentityHashMap;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.dao.PessimisticLockingFailureException;

/** Classifica falhas técnicas com textos fixos, sem ler mensagens, SQL ou nomes de restrições. */
public enum DiagnosticoConflitoDados {
    CHAVE_UNICA("23505", "chave única duplicada"),
    REFERENCIA("23503", "restrição de referência"),
    CAMPO_OBRIGATORIO("23502", "campo obrigatório ausente"),
    VERIFICACAO("23514", "restrição de verificação"),
    VERIFICACAO_H2("23513", "restrição de verificação"),
    TAMANHO("22001", "limite de tamanho"),
    INTERVALO("22003", "valor numérico fora do intervalo"),
    FORMATO("22P02", "formato de valor inválido"),
    SERIALIZACAO("40001", "concorrência entre transações"),
    DEADLOCK("40P01", "impasse entre transações"),
    BLOQUEIO("55P03", "recurso bloqueado"),
    OTIMISTA(null, "concorrência otimista"),
    PESSIMISTA(null, "concorrência pessimista"),
    NAO_CLASSIFICADO(null, "causa técnica não classificada");

    private final String estadoSql;
    private final String categoria;

    DiagnosticoConflitoDados(String estadoSql, String categoria) {
        this.estadoSql = estadoSql;
        this.categoria = categoria;
    }

    public String descricao() {
        return "Conflito de dados: " + categoria
                + (estadoSql == null ? "." : " (SQLState " + estadoSql + ").");
    }

    /** Percurso limitado e protegido contra ciclos; códigos desconhecidos não são copiados. */
    public static DiagnosticoConflitoDados classificar(Throwable erro) {
        if (erro == null) return NAO_CLASSIFICADO;
        var fila = new ArrayDeque<Throwable>();
        var vistos = Collections.newSetFromMap(new IdentityHashMap<Throwable, Boolean>());
        var alternativa = NAO_CLASSIFICADO;
        fila.add(erro);
        while (!fila.isEmpty() && vistos.size() < 16) {
            var atual = fila.removeFirst();
            if (!vistos.add(atual)) continue;
            if (atual instanceof SQLException sql) {
                for (var diagnostico : values()) {
                    if (diagnostico.estadoSql != null && diagnostico.estadoSql.equals(sql.getSQLState())) {
                        return diagnostico;
                    }
                }
                if (sql.getNextException() != null) fila.addLast(sql.getNextException());
            }
            if (atual instanceof OptimisticLockingFailureException) alternativa = OTIMISTA;
            else if (atual instanceof PessimisticLockingFailureException) alternativa = PESSIMISTA;
            if (atual.getCause() != null) fila.addLast(atual.getCause());
        }
        return alternativa;
    }
}
