package com.library.demo.smoke;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.hibernate.resource.jdbc.spi.StatementInspector;

/**
 * Instrumentação exclusiva de teste, por thread, sem parâmetros ou dados
 * pessoais.
 */
public class ContadorConsultasIdentidade implements StatementInspector {
    private static final ThreadLocal<List<String>> CONSULTAS = new ThreadLocal<>();

    @Override
    public String inspect(String sql) {
        var captura = CONSULTAS.get();
        if (captura != null && sql.toLowerCase(Locale.ROOT).replaceAll("\\s+", " ").contains(" from usuarios ")) {
            captura.add(sql);
        }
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
