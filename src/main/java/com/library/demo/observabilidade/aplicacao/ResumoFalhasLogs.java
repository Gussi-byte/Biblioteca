package com.library.demo.observabilidade.aplicacao;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

import com.library.demo.observabilidade.dominio.EventoOperacional;
import com.library.demo.observabilidade.dominio.NivelLog;

/** Até cinco grupos, sem misturar componentes, rotas, métodos ou status distintos. */
public final class ResumoFalhasLogs {
    private ResumoFalhasLogs() { }

    public static List<Grupo> resumir(List<EventoOperacional> eventos) {
        var ordemEvento = Comparator.comparing((EventoOperacional item) -> item.instante()).thenComparing(item -> item.id());
        var grupos = eventos.stream()
                .filter(item -> item.nivel() == NivelLog.ERROR || item.nivel() == NivelLog.WARN)
                .collect(Collectors.groupingBy(item -> new Chave(item.nivel(), item.codigo(), item.origem(),
                        item.metodo(), item.rota(), item.status())));
        return grupos.entrySet().stream().map(entrada -> {
            var chave = entrada.getKey();
            var itens = entrada.getValue();
            var primeira = itens.stream().min(ordemEvento).orElseThrow();
            var ultima = itens.stream().max(ordemEvento).orElseThrow();
            return new Grupo(chave.codigo(), chave.origem(), chave.nivel(), itens.size(), primeira.instante(), ultima);
        }).sorted(Comparator.comparingInt((Grupo grupo) -> grupo.nivel() == NivelLog.ERROR ? 0 : 1)
                .thenComparing(grupo -> grupo.ultimaOcorrencia().instante(), Comparator.reverseOrder())
                .thenComparing(grupo -> grupo.quantidade(), Comparator.reverseOrder())
                .thenComparing(grupo -> grupo.codigo()).thenComparing(grupo -> grupo.origem())
                .thenComparing(grupo -> grupo.ultimaOcorrencia().rota())
                .thenComparing(grupo -> grupo.ultimaOcorrencia().metodo())
                .thenComparingInt(grupo -> grupo.ultimaOcorrencia().status()))
                .limit(5).toList();
    }

    private record Chave(NivelLog nivel, String codigo, String origem, String metodo, String rota, int status) { }
    public record Grupo(String codigo, String origem, NivelLog nivel, long quantidade,
            Instant primeiraOcorrencia, EventoOperacional ultimaOcorrencia) { }
}
