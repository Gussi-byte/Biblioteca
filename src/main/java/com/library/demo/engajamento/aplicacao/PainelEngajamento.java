package com.library.demo.engajamento.aplicacao;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/** Apenas totais: nenhum identificador de pessoa ou sessão sai na resposta administrativa. */
public record PainelEngajamento(LocalDate referencia, String fuso, Instant consultadoEm,
        boolean coletaHabilitada, boolean limpezaAtrasada, Instant inicioColeta, Instant ultimaAmostra, long falhasColeta,
        long cadastrosSemana, long contas, long retornos, long entradas,
        List<VisualizacoesDia> serie, List<UsoHora> uso, List<PicoDia> picosSimultaneos,
        List<Etapa> funil, List<PaginaTotal> paginas) {
    public record VisualizacoesDia(LocalDate data, long visualizacoes) {}
    public record UsoHora(LocalDate data, int hora, long sessoes, long segundos, long visitas) {}
    public record PicoDia(LocalDate data, List<Long> valores) {}
    public record Etapa(String nome, long quantidade) {}
    public record PaginaTotal(String codigo, long visualizacoes) {}
}
