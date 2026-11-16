package com.library.demo.observabilidade.aplicacao;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import com.library.demo.observabilidade.dominio.EventoOperacional;
import com.library.demo.observabilidade.dominio.NivelLog;
import com.library.demo.observabilidade.persistencia.DiarioOperacional;

@Service
public class PainelLogsService {
    private static final int TAMANHO_PAGINA = 20;
    private final DiarioOperacional diario;
    private final Clock relogio;

    public PainelLogsService(DiarioOperacional diario, Clock relogio) {
        this.diario = diario;
        this.relogio = relogio;
    }

    public Painel consultar(ConsultaLogs consulta) {
        Instant agora = relogio.instant();
        var janela = diario.consultarJanela();
        var periodo = janela.stream().filter(consulta::noPeriodo).toList();
        var filtrados = periodo.stream().filter(consulta::corresponde)
                .sorted(Comparator.comparing((EventoOperacional item) -> item.instante()).reversed()).toList();
        var niveis = new EnumMap<NivelLog, Long>(NivelLog.class);
        for (NivelLog nivel : NivelLog.values()) niveis.put(nivel, 0L);
        periodo.forEach(item -> niveis.merge(item.nivel(), 1L, (atual, adicional) -> atual + adicional));
        long erros = niveis.get(NivelLog.ERROR);
        long sucesso = periodo.stream().filter(item -> item.status() >= 200 && item.status() < 400).count();
        double[] duracoes = periodo.stream().mapToDouble(item -> item.duracaoMs()).sorted().toArray();
        double media = java.util.Arrays.stream(duracoes).average().orElse(0);
        double p95 = duracoes.length == 0 ? 0 : duracoes[(int) Math.ceil(duracoes.length * .95) - 1];
        long errosRecentes = janela.stream().filter(item -> item.nivel() == NivelLog.ERROR
                && !item.instante().isBefore(agora.minusSeconds(300))
                && !item.instante().isAfter(agora)).count();
        var codigos = ResumoFalhasLogs.resumir(periodo);
        var grupos4xx = periodo.stream().filter(item -> item.status() >= 400 && item.status() < 500)
                .collect(Collectors.groupingBy(item -> new ChaveRecusa(item.status(), item.codigo(),
                        item.metodo(), item.rota()), Collectors.counting()));
        var detalhes4xx = grupos4xx.entrySet().stream()
                .sorted(Map.Entry.<ChaveRecusa, Long>comparingByValue().reversed()
                        .thenComparingInt(item -> item.getKey().status())
                        .thenComparing(item -> item.getKey().rota())
                        .thenComparing(item -> item.getKey().metodo())
                        .thenComparing(item -> item.getKey().codigo()))
                .limit(20).map(item -> new RecusaHttp(item.getKey().status(), item.getKey().codigo(),
                        item.getKey().metodo(), item.getKey().rota(), item.getValue())).toList();
        int totalPaginas = Math.max(1, (filtrados.size() + TAMANHO_PAGINA - 1) / TAMANHO_PAGINA);
        int pagina = Math.min(consulta.pagina(), totalPaginas - 1);
        var itens = filtrados.stream().skip((long) pagina * TAMANHO_PAGINA).limit(TAMANHO_PAGINA).toList();
        return new Painel(agora, itens, filtrados.size(), pagina, totalPaginas, periodo.size(),
                erros, periodo.stream().filter(item -> item.status() >= 400 && item.status() < 500).count(),
                periodo.isEmpty() ? 0 : erros * 100.0 / periodo.size(),
                periodo.isEmpty() ? 0 : sucesso * 100.0 / periodo.size(), media, p95, niveis,
                serie(consulta, periodo), codigos, detalhes4xx, grupos4xx.size(), errosRecentes, errosRecentes > 10,
                janela.stream().map(item -> item.instante()).min((primeiro, segundo) -> primeiro.compareTo(segundo)).orElse(null),
                diario.estado());
    }

    /** Leitura linear para o gráfico, sem ordenar eventos/durações nem montar o diário. */
    public Serie consultarSerie(Instant de, Instant ate) {
        var consulta = new ConsultaLogs(de, ate, null, "", "", "", "", 0);
        var periodo = diario.consultarJanela().stream().filter(consulta::noPeriodo).toList();
        return new Serie(relogio.instant(), periodo.size(), serie(consulta, periodo));
    }

    private List<Ponto> serie(ConsultaLogs consulta, List<EventoOperacional> periodo) {
        long duracao = Math.max(1, java.time.Duration.between(consulta.de(), consulta.ate()).toMillis());
        int quantidade = (int) Math.min(24, Math.max(1, (duracao + 59_999) / 60_000));
        long intervalo = (duracao + quantidade - 1) / quantidade;
        var contagens = new LinkedHashMap<Long, long[]>();
        for (int indice = 0; indice < quantidade; indice++) contagens.put((long) indice, new long[2]);
        for (var evento : periodo) {
            long indice = Math.min(quantidade - 1, java.time.Duration.between(consulta.de(), evento.instante()).toMillis() / intervalo);
            contagens.get(indice)[0]++;
            if (evento.nivel() == NivelLog.ERROR) contagens.get(indice)[1]++;
        }
        var pontos = new ArrayList<Ponto>();
        contagens.forEach((indice, valores) -> pontos.add(new Ponto(
                consulta.de().plusMillis(indice * intervalo), valores[0], valores[1])));
        return pontos;
    }

    public record Ponto(Instant instante, long requisicoes, long erros) { }
    public record Serie(Instant consultadoEm, long requisicoes, List<Ponto> serie) { }
    private record ChaveRecusa(int status, String codigo, String metodo, String rota) { }
    public record RecusaHttp(int status, String codigo, String metodo, String rota, long quantidade) { }
    public record Painel(Instant consultadoEm, List<EventoOperacional> itens, long total,
            int pagina, int paginas, long requisicoes, long erros, long respostas4xx, double taxaErros,
            double sucessoHttp, double mediaMs, double p95Ms, Map<NivelLog, Long> niveis,
            List<Ponto> serie, List<ResumoFalhasLogs.Grupo> recorrencias, List<RecusaHttp> detalhes4xx,
            long grupos4xx, long errosUltimosCincoMinutos,
            boolean alerta, Instant primeiroDisponivel, DiarioOperacional.Estado armazenamento) { }
}
