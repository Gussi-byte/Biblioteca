package com.library.demo.engajamento.configuracao;

import java.time.Clock;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.dao.DataAccessException;
import org.springframework.transaction.TransactionException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import com.library.demo.engajamento.aplicacao.EstadoColetaEngajamento;
import com.library.demo.engajamento.persistencia.ManutencaoEngajamentoRepository;

/** Amostra a simultaneidade sem fazer COUNT a cada heartbeat e limita o trabalho da limpeza. */
@Component
public class RotinaEngajamento {
    private final ManutencaoEngajamentoRepository repositorio;
    private final PropriedadesEngajamento propriedades;
    private final EstadoColetaEngajamento estado;
    private final Clock relogio;
    public RotinaEngajamento(ManutencaoEngajamentoRepository repositorio, PropriedadesEngajamento propriedades,
            EstadoColetaEngajamento estado, Clock relogio) {
        this.repositorio = repositorio; this.propriedades = propriedades; this.estado = estado; this.relogio = relogio;
    }
    @EventListener(ApplicationReadyEvent.class)
    public void iniciar() {
        if (propriedades.isHabilitado()) executar(() -> repositorio.inicializar(relogio.instant()));
        limpar();
    }
    @Scheduled(fixedDelay = 30000, initialDelay = 30000)
    public void amostrar() {
        if (propriedades.isHabilitado()) executar(() -> repositorio.amostrar(relogio.instant()));
    }
    @Scheduled(fixedDelay = 300000, initialDelay = 60000)
    public void limpar() {
        executar(() -> {
            repositorio.expirar(relogio.instant());
            estado.limpezaAtrasada(repositorio.haExpirados(relogio.instant()));
        });
    }
    private void executar(Runnable tarefa) {
        try { tarefa.run(); } catch (DataAccessException | TransactionException erro) { estado.falha(relogio.instant()); }
    }
}
