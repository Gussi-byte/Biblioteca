package com.library.demo.engajamento.aplicacao;

import java.time.Instant;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicBoolean;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Counter;

/** Falha de telemetria não derruba a operação do usuário; registra a perda sem expor dados. */
@Component
public class EstadoColetaEngajamento {
    private static final Logger LOG = LoggerFactory.getLogger(EstadoColetaEngajamento.class);
    private final AtomicLong falhas = new AtomicLong();
    private final AtomicBoolean limpezaAtrasada = new AtomicBoolean();
    private final AtomicLong proximoAviso = new AtomicLong();
    private final AtomicLong retomarColetaEm = new AtomicLong();
    private final Counter contador;
    public EstadoColetaEngajamento(MeterRegistry metricas) {
        contador = metricas.counter("biblioteca.engajamento.falhas");
        metricas.gauge("biblioteca.engajamento.limpeza.atrasada", limpezaAtrasada, valor -> valor.get() ? 1 : 0);
    }
    public void falha(Instant agora) {
        falhas.incrementAndGet(); contador.increment();
        retomarColetaEm.accumulateAndGet(agora.plusSeconds(30).getEpochSecond(), Math::max);
        long instante = agora.getEpochSecond();
        long limite = proximoAviso.get();
        if (instante >= limite && proximoAviso.compareAndSet(limite, instante + 60)) {
            LOG.warn("Coleta de engajamento incompleta; consulte a saúde do banco e o contador de falhas.");
        }
    }
    public boolean coletaDisponivel(Instant agora) { return agora.getEpochSecond() >= retomarColetaEm.get(); }
    public void limpezaAtrasada(boolean valor) { limpezaAtrasada.set(valor); }
    public boolean limpezaAtrasada() { return limpezaAtrasada.get(); }
    public long falhas() { return falhas.get(); }
}
