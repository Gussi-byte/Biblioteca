package com.library.demo.biblioteca.aplicacao.dto;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.stream.IntStream;
import com.library.demo.biblioteca.dominio.ResumoPortal;

/** Geometria SVG e percentuais calculados somente sobre dados agregados. */
public record GraficosRelatorioPortal(String pontos, List<Ponto> marcadores,
        long maximo, BigDecimal publicasPercentual, BigDecimal atrasosPercentual,
        BigDecimal contasAtivasPercentual) {
    public record Ponto(int x, int y, String mes, long quantidade) { }

    public static GraficosRelatorioPortal de(ResumoPortal relatorio) {
        var serie = relatorio.evolucaoCadastros();
        long maximo = Math.max(1L, serie.stream().mapToLong(
                item -> item.quantidade()).max().orElse(0L));
        var pontos = IntStream.range(0, serie.size()).mapToObj(i -> {
            var item = serie.get(i);
            return new Ponto(40 + i * 92,
                    190 - (int) Math.round(150.0 * item.quantidade() / maximo),
                    item.mes(), item.quantidade());
        }).toList();
        return new GraficosRelatorioPortal(pontos.stream()
                .map(p -> p.x() + "," + p.y()).collect(java.util.stream.Collectors.joining(" ")),
                pontos, maximo,
                percentual(relatorio.publicasAtivas(), relatorio.bibliotecasAtivas()),
                percentual(relatorio.emprestimosAtrasados(), relatorio.emprestimosAtivos()),
                percentual(relatorio.contasAtivas(), relatorio.contas()));
    }

    public static BigDecimal percentual(long parte, long total) {
        return total == 0 ? BigDecimal.ZERO.setScale(1)
                : BigDecimal.valueOf(parte).multiply(BigDecimal.valueOf(100))
                        .divide(BigDecimal.valueOf(total), 1, RoundingMode.HALF_UP);
    }
}
