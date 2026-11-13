package com.library.demo.observabilidade.aplicacao;

import java.time.Instant;
import java.util.Locale;

import com.library.demo.observabilidade.dominio.EventoOperacional;
import com.library.demo.observabilidade.dominio.NivelLog;

public record ConsultaLogs(Instant de, Instant ate, NivelLog nivel, String codigo,
        String evento, String origem, String busca, int pagina, String metodo) {
    public ConsultaLogs(Instant de, Instant ate, NivelLog nivel, String codigo,
            String evento, String origem, String busca, int pagina) {
        this(de, ate, nivel, codigo, evento, origem, busca, pagina, "");
    }

    public ConsultaLogs {
        if (de == null || ate == null || de.isAfter(ate)
                || java.time.Duration.between(de, ate).compareTo(java.time.Duration.ofDays(7)) > 0
                || pagina < 0 || pagina > 1000) {
            throw new IllegalArgumentException("Informe um período de até sete dias e uma página válida.");
        }
        codigo = limitar(codigo);
        evento = limitar(evento);
        origem = limitar(origem);
        busca = limitar(busca);
        metodo = metodo == null ? "" : metodo.strip().toUpperCase(Locale.ROOT);
        if (!java.util.Set.of("", "GET", "POST", "PUT", "PATCH", "DELETE", "HEAD", "OPTIONS", "OUTRO").contains(metodo)) {
            throw new IllegalArgumentException("Selecione um método HTTP válido.");
        }
    }

    private static String limitar(String texto) {
        if (texto == null) return "";
        if (texto.length() > 100) throw new IllegalArgumentException("O filtro deve ter até 100 caracteres.");
        return texto.strip().toLowerCase(Locale.ROOT);
    }

    public boolean noPeriodo(EventoOperacional item) {
        return !item.instante().isBefore(de) && !item.instante().isAfter(ate);
    }

    public boolean corresponde(EventoOperacional item) {
        return noPeriodo(item) && (nivel == null || nivel == item.nivel())
                && (metodo.isEmpty() || metodo.equals(item.metodo()))
                && contem(item.codigo(), codigo) && contem(item.id(), evento)
                && contem(item.origem(), origem)
                && contem(item.descricao() + " " + item.codigo() + " " + item.rota() + " " + item.metodo()
                        + " " + item.id() + " " + item.origem() + " " + item.status(), busca);
    }

    private boolean contem(String texto, String busca) {
        return texto != null && texto.toLowerCase(Locale.ROOT).contains(busca);
    }
}
