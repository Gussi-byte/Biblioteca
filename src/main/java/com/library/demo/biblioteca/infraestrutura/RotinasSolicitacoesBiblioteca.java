package com.library.demo.biblioteca.infraestrutura;

import java.time.Clock;
import java.time.Duration;
import java.util.concurrent.*;
import jakarta.annotation.PreDestroy;
import com.library.demo.biblioteca.aplicacao.*;
import com.library.demo.biblioteca.persistencia.SolicitacaoCriacaoBibliotecaRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Sem fila de tarefas: avisos são lidos em lote do banco e SMTP usa um único trabalhador próprio. */
@Component
public class RotinasSolicitacoesBiblioteca {
    private static final Logger LOG = LoggerFactory.getLogger(RotinasSolicitacoesBiblioteca.class);
    private final RetencaoSolicitacoesBiblioteca retencao;
    private final ReservaAvisoBiblioteca reserva;
    private final SolicitacaoCriacaoBibliotecaRepository pedidos;
    private final EnvioAvisoBiblioteca email;
    private final Clock relogio;
    private final ThreadPoolExecutor trabalhador = new ThreadPoolExecutor(1, 1, 0, TimeUnit.SECONDS,
            new SynchronousQueue<>(), Thread.ofPlatform().daemon(true).name("avisos-bibliotecas").factory(),
            new ThreadPoolExecutor.DiscardPolicy());
    public RotinasSolicitacoesBiblioteca(RetencaoSolicitacoesBiblioteca retencao,
            ReservaAvisoBiblioteca reserva, SolicitacaoCriacaoBibliotecaRepository pedidos,
            EnvioAvisoBiblioteca email, Clock relogio) {
        this.retencao = retencao; this.reserva = reserva; this.pedidos = pedidos; this.email = email; this.relogio = relogio;
    }
    @Scheduled(fixedDelayString = "${biblioteca.criacao.intervalo-manutencao-ms:60000}",
            initialDelayString = "${biblioteca.criacao.intervalo-manutencao-ms:60000}")
    public void executar() {
        try { retencao.executar(); }
        catch (RuntimeException falha) { LOG.warn("RETENCAO_PEDIDOS_BIBLIOTECA_FALHOU"); }
        if (email.disponivel()) trabalhador.execute(this::avisar);
    }
    private void avisar() {
        try {
            for (var id : pedidos.avisos(relogio.instant().minus(Duration.ofDays(1)), PageRequest.of(0, 3))) {
                var aviso = reserva.reservar(id, email.enderecoSuporte());
                if (aviso == null) continue;
                try { email.enviar(aviso.destinatario(), aviso.assunto(), aviso.texto(), aviso.html()); }
                catch (RuntimeException falha) { LOG.warn("AVISO_BIBLIOTECA_NAO_CONFIRMADO pedido={}", id); }
            }
        } catch (RuntimeException falha) { LOG.warn("CONSULTA_AVISOS_BIBLIOTECA_FALHOU"); }
    }
    @PreDestroy public void encerrar() { trabalhador.shutdown(); }
}
