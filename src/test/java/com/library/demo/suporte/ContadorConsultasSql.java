package com.library.demo.suporte;

import java.util.ArrayList;
import java.util.List;

import org.hibernate.resource.jdbc.spi.StatementInspector;

/** SQL preparado da thread de teste, sem capturar valores dos parâmetros. */
public class ContadorConsultasSql implements StatementInspector {
    private static final ThreadLocal<List<String>> CONSULTAS = new ThreadLocal<>();

    @Override
    public String inspect(String sql) {
        var consultas = CONSULTAS.get();
        if (consultas != null)
            consultas.add(sql);
        return sql;
    }

    public static Captura iniciar() {
        if (CONSULTAS.get() != null)
            throw new IllegalStateException("Captura já iniciada.");
        var consultas = new ArrayList<String>();
        CONSULTAS.set(consultas);
        return new Captura(consultas);
    }

    public record Captura(List<String> consultas) implements AutoCloseable {
        @Override
        public void close() {
            CONSULTAS.remove();
        }
    }
}
