package com.library.demo.engajamento.dominio;

import java.time.Duration;
import java.time.Instant;

/** Uma visita autenticada, compartilhada pelas abas da mesma sessão HTTP. */
public record SessaoEngajamento(String id, long usuario, Instant inicio, Instant ultimoSinal,
        Instant ultimaAtividade, long segundos, int etapa, boolean entrouBiblioteca) {
    public boolean expirada(Instant agora) {
        return !agora.isBefore(ultimoSinal.plus(Duration.ofMinutes(30)))
                || !agora.isBefore(inicio.plus(Duration.ofHours(24)));
    }
    public int etapaApos(PaginaEngajamento pagina) {
        if (etapa == 1 && pagina == PaginaEngajamento.PORTAL_GALERIA) return 2;
        if (etapa == 2 && pagina.biblioteca()) return 3;
        return etapa;
    }
    /** Não aceita duração do cliente; atraso grande quebra a continuidade da medição. */
    public long credito(Instant agora) {
        long intervalo = Duration.between(ultimaAtividade == null ? ultimoSinal : ultimaAtividade, agora).getSeconds();
        return intervalo >= 25 && intervalo <= 90 ? Math.min(30, intervalo) : 0;
    }
}
