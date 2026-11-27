package com.library.demo.suporte.unitario;

import static org.junit.jupiter.api.Assertions.*;
import java.time.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import com.library.demo.suporte.aplicacao.*;
import org.junit.jupiter.api.Test;

/** Exercita limites por origem, limite total e a disputa por tentativas simultâneas. */
class ProtecaoEnvioSuporteTest {
    @Test
    void quartaTentativaERecusadaEAJanelaExpiradaLibera() {
        var clock = new RelogioTeste();
        var protecao = new ProtecaoEnvioSuporte(clock);
        for (int i = 0; i < 3; i++) protecao.reservar("mesma-origem");
        var falha = assertThrows(LimiteEnvioSuporte.class, () -> protecao.reservar("mesma-origem"));
        assertTrue(falha.segundos() > 0);
        clock.agora = clock.agora.plusSeconds(901);
        assertDoesNotThrow(() -> protecao.reservar("mesma-origem"));
    }

    @Test
    void origensDiferentesNaoBurlamLimiteGlobal() {
        var protecao = new ProtecaoEnvioSuporte(Clock.systemUTC());
        for (int i = 0; i < 30; i++) protecao.reservar("origem-" + i);
        assertThrows(LimiteEnvioSuporte.class, () -> protecao.reservar("outra-origem"));
    }

    @Test
    void chamadasConcorrentesNaoUltrapassamTresEnvios() throws Exception {
        var protecao = new ProtecaoEnvioSuporte(Clock.systemUTC());
        var aceitas = new AtomicInteger();
        try (var executor = Executors.newFixedThreadPool(8)) {
            var tarefas = new java.util.ArrayList<Future<?>>();
            for (int i = 0; i < 20; i++) tarefas.add(executor.submit(() -> {
                try { protecao.reservar("origem-compartilhada"); aceitas.incrementAndGet(); }
                catch (LimiteEnvioSuporte esperado) { }
            }));
            for (var tarefa : tarefas) tarefa.get(5, TimeUnit.SECONDS);
        }
        assertEquals(3, aceitas.get());
    }

    private static class RelogioTeste extends Clock {
        Instant agora = Instant.parse("2026-11-27T10:00:00Z");
        public ZoneId getZone() { return ZoneOffset.UTC; }
        public Clock withZone(ZoneId zona) { return this; }
        public Instant instant() { return agora; }
    }
}
