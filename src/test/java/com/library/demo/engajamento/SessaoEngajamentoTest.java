package com.library.demo.engajamento;

import static org.junit.jupiter.api.Assertions.*;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import com.library.demo.engajamento.dominio.*;

/** Confere limites de atividade, expiração e progressão sem depender de navegador ou banco. */
class SessaoEngajamentoTest {
    private final Instant inicio = Instant.parse("2026-12-03T15:00:00Z");
    private SessaoEngajamento sessao(int etapa) { return new SessaoEngajamento("id", 1, inicio, inicio, null, 0, etapa, false); }
    @Test void limitaCreditoPorSinalEDescartaAtrasoOuRelogioAnterior() {
        assertEquals(0, sessao(1).credito(inicio.minusSeconds(10)));
        assertEquals(0, sessao(1).credito(inicio.plusSeconds(24)));
        assertEquals(25, sessao(1).credito(inicio.plusSeconds(25)));
        assertEquals(30, sessao(1).credito(inicio.plusSeconds(80)));
        assertEquals(0, sessao(1).credito(inicio.plusSeconds(91)));
    }
    @Test void somenteEtapaSeguintePodeAvancar() {
        assertEquals(1, sessao(1).etapaApos(PaginaEngajamento.BIBLIOTECA_ACERVO));
        assertEquals(2, sessao(1).etapaApos(PaginaEngajamento.PORTAL_GALERIA));
        assertEquals(3, sessao(2).etapaApos(PaginaEngajamento.BIBLIOTECA_ACERVO));
        assertEquals(4, sessao(4).etapaApos(PaginaEngajamento.PORTAL_GALERIA));
    }
    @Test void visitaExpiraNoLimiteDeTrintaMinutos() {
        assertFalse(sessao(1).expirada(inicio.plusSeconds(1799)));
        assertTrue(sessao(1).expirada(inicio.plusSeconds(1800)));
    }
}
