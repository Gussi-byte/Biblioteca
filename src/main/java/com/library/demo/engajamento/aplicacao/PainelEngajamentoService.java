package com.library.demo.engajamento.aplicacao;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import com.library.demo.engajamento.configuracao.PropriedadesEngajamento;
import com.library.demo.engajamento.dominio.PaginaEngajamento;
import com.library.demo.engajamento.persistencia.ConsultaEngajamentoRepository;

/** Converte os totais para dias civis brasileiros e médias ponderadas por sessão medida. */
@Service
public class PainelEngajamentoService {
    private final ConsultaEngajamentoRepository consulta;
    private final PropriedadesEngajamento propriedades;
    private final EstadoColetaEngajamento estado;
    private final Clock relogio;
    public PainelEngajamentoService(ConsultaEngajamentoRepository consulta, PropriedadesEngajamento propriedades,
            EstadoColetaEngajamento estado, Clock relogio) {
        this.consulta = consulta; this.propriedades = propriedades; this.estado = estado; this.relogio = relogio;
    }
    public PainelEngajamento consultar() {
        var agora = relogio.instant();
        var fuso = propriedades.getFuso();
        LocalDate hoje = agora.atZone(fuso).toLocalDate();
        var domingo = hoje.with(TemporalAdjusters.previousOrSame(DayOfWeek.SUNDAY));
        var dados = consulta.consultar(hoje.minusDays(6).atStartOfDay(fuso).toInstant(), agora,
                domingo.atStartOfDay(fuso).withZoneSameInstant(relogio.getZone()).toLocalDateTime(),
                domingo.plusDays(7).atStartOfDay(fuso).withZoneSameInstant(relogio.getZone()).toLocalDateTime());
        Map<LocalDate, Long> dias = new LinkedHashMap<>();
        Map<String, Long> paginas = new LinkedHashMap<>();
        Map<LocalDate, List<Long>> picos = new LinkedHashMap<>();
        for (int i = 6; i >= 0; i--) {
            var dia = hoje.minusDays(i); dias.put(dia, 0L);
            picos.put(dia, new ArrayList<>(java.util.Collections.nCopies(6, null)));
        }
        for (var pagina : PaginaEngajamento.values()) paginas.put(pagina.codigo(), 0L);
        for (var registro : dados.paginas()) {
            var dia = registro.hora().atZone(fuso).toLocalDate();
            dias.computeIfPresent(dia, (chave, total) -> total + registro.quantidade());
            if (paginas.containsKey(registro.codigo())) paginas.merge(registro.codigo(), registro.quantidade(), Long::sum);
        }
        var uso = new ArrayList<PainelEngajamento.UsoHora>();
        long base = 0, galeria = 0, biblioteca = 0, reserva = 0, entradas = 0;
        for (var registro : dados.uso()) {
            var hora = registro.hora().atZone(fuso);
            uso.add(new PainelEngajamento.UsoHora(hora.toLocalDate(), hora.getHour(), registro.medidas(), registro.segundos(), registro.sessoes()));
            base += registro.sessoes(); galeria += registro.galeria(); biblioteca += registro.biblioteca();
            reserva += registro.reserva(); entradas += registro.entradas();
        }
        for (var registro : dados.picos()) {
            var hora = registro.hora().atZone(fuso);
            var valores = picos.get(hora.toLocalDate());
            if (valores == null) continue;
            int faixa = hora.getHour() / 4;
            var anterior = valores.get(faixa);
            valores.set(faixa, anterior == null ? registro.quantidade() : Math.max(anterior, registro.quantidade()));
        }
        return new PainelEngajamento(hoje, fuso.toString(), agora, propriedades.isHabilitado(), estado.limpezaAtrasada(), dados.inicioColeta(),
                dados.ultimaAmostra(), estado.falhas(), dados.cadastros(), dados.contas(), dados.retornos(), entradas,
                dias.entrySet().stream().map(e -> new PainelEngajamento.VisualizacoesDia(e.getKey(), e.getValue())).toList(),
                uso, picos.entrySet().stream().map(e -> new PainelEngajamento.PicoDia(e.getKey(), e.getValue())).toList(),
                List.of(new PainelEngajamento.Etapa("Iniciar visita autenticada", base), new PainelEngajamento.Etapa("Acessar a galeria", galeria),
                    new PainelEngajamento.Etapa("Entrar na biblioteca", biblioteca), new PainelEngajamento.Etapa("Solicitar uma reserva", reserva)),
                paginas.entrySet().stream().map(e -> new PainelEngajamento.PaginaTotal(e.getKey(), e.getValue())).toList());
    }
}
