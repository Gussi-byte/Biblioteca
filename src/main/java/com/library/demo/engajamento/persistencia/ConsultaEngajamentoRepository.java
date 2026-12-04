package com.library.demo.engajamento.persistencia;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

/** Leitura limitada a sete dias; agrupamentos executados no banco, sem carregar eventos individuais. */
@Repository
public class ConsultaEngajamentoRepository {
    private final SqlAgregadosEngajamento sql;
    public ConsultaEngajamentoRepository(SqlAgregadosEngajamento sql) { this.sql = sql; }
    public record PaginaHora(Instant hora, String codigo, long quantidade) {}
    public record Uso(Instant hora, long medidas, long segundos, long sessoes, long galeria,
            long biblioteca, long reserva, long entradas) {}
    public record Pico(Instant hora, long quantidade) {}
    public record Consulta(Instant inicioColeta, Instant ultimaAmostra, long cadastros, long contas,
            long retornos, List<PaginaHora> paginas, List<Uso> uso, List<Pico> picos) {}

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ, timeout = 5)
    public Consulta consultar(Instant inicio, Instant fim, java.time.LocalDateTime semanaInicio,
            java.time.LocalDateTime semanaFim) {
        var jdbc = sql.jdbc();
        var controle = jdbc.query("SELECT iniciado_em,ultima_amostra FROM engajamento_controle WHERE id=1",
                (r, n) -> new Instant[]{r.getTimestamp(1).toInstant(),
                    r.getTimestamp(2) == null ? null : r.getTimestamp(2).toInstant()});
        var cadastros = jdbc.queryForObject("SELECT COUNT(*) FROM usuarios WHERE criado_em>=? AND criado_em<?",
                Long.class, Timestamp.valueOf(semanaInicio), Timestamp.valueOf(semanaFim));
        var contas = jdbc.query("SELECT COUNT(*) AS contas, COALESCE(SUM(CASE WHEN visitas>1 THEN 1 ELSE 0 END),0) AS retornos FROM (SELECT usuario_id,COUNT(*) AS visitas FROM engajamento_sessoes WHERE inicio>=? AND inicio<=? GROUP BY usuario_id) t",
                (r, n) -> new long[]{r.getLong(1), r.getLong(2)}, Timestamp.from(inicio), Timestamp.from(fim));
        var paginas = jdbc.query("SELECT hora,pagina,visualizacoes FROM engajamento_paginas_hora WHERE hora>=? AND hora<=? ORDER BY hora,pagina",
                (r, n) -> new PaginaHora(r.getTimestamp(1).toInstant(), r.getString(2), r.getLong(3)), Timestamp.from(inicio), Timestamp.from(fim));
        var uso = jdbc.query("SELECT hora,medidas,segundos,sessoes,galeria,biblioteca,reserva,entradas FROM engajamento_uso_hora WHERE hora>=? AND hora<=? ORDER BY hora",
                (r, n) -> new Uso(r.getTimestamp("hora").toInstant(), r.getLong("medidas"), r.getLong("segundos"),
                    r.getLong("sessoes"), r.getLong("galeria"), r.getLong("biblioteca"), r.getLong("reserva"), r.getLong("entradas")),
                Timestamp.from(inicio), Timestamp.from(fim));
        var picos = jdbc.query("SELECT hora,pico FROM engajamento_picos_hora WHERE hora>=? AND hora<=? ORDER BY hora",
                (r, n) -> new Pico(r.getTimestamp(1).toInstant(), r.getLong(2)), Timestamp.from(inicio), Timestamp.from(fim));
        return new Consulta(controle.isEmpty() ? null : controle.getFirst()[0], controle.isEmpty() ? null : controle.getFirst()[1],
                cadastros == null ? 0 : cadastros, contas.getFirst()[0], contas.getFirst()[1], paginas, uso, picos);
    }
}
