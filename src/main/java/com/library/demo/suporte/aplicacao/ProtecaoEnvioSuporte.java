package com.library.demo.suporte.aplicacao;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import org.springframework.stereotype.Component;

/** Limite local e atômico: três tentativas por origem e 30 no total a cada 15 minutos. */
@Component
public class ProtecaoEnvioSuporte {
    private static final Duration JANELA = Duration.ofMinutes(15);
    private static final int MAX_ORIGENS = 1024;
    private final Clock relogio;
    private final Map<String, Janela> origens = new HashMap<>();
    private Janela global;

    public ProtecaoEnvioSuporte(Clock relogio) { this.relogio = relogio; }

    public synchronized void reservar(String origem) {
        Instant agora = relogio.instant();
        origens.entrySet().removeIf(entrada -> !entrada.getValue().fim().isAfter(agora));
        if (global == null || !global.fim().isAfter(agora)) {
            global = new Janela(agora.plus(JANELA), 0);
        }
        Janela atual = origens.get(origem);
        if (atual == null) atual = new Janela(agora.plus(JANELA), 0);
        if (atual.tentativas() >= 3 || global.tentativas() >= 30
                || (!origens.containsKey(origem) && origens.size() >= MAX_ORIGENS)) {
            Instant fim = atual.tentativas() >= 3 ? atual.fim() : global.fim();
            throw new LimiteEnvioSuporte(Math.max(1, Duration.between(agora, fim).toSeconds() + 1));
        }
        origens.put(origem, new Janela(atual.fim(), atual.tentativas() + 1));
        global = new Janela(global.fim(), global.tentativas() + 1);
    }

    private record Janela(Instant fim, int tentativas) { }
}
