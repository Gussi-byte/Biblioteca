package com.library.demo.observabilidade.unitario;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.library.demo.observabilidade.aplicacao.ResumoFalhasLogs;
import com.library.demo.observabilidade.dominio.EventoOperacional;
import com.library.demo.observabilidade.dominio.NivelLog;

/** Confere o agrupamento e a ordenação das falhas apresentadas no painel de logs. */
class ResumoFalhasLogsTest {
    private final Instant agora = Instant.parse("2026-11-13T15:00:00Z");

    private EventoOperacional evento(String id, NivelLog nivel, String origem, String rota, int atraso) {
        return new EventoOperacional(id, agora.minusSeconds(atraso), nivel,
                nivel == NivelLog.ERROR ? "HTTP_500" : "HTTP_404", "Descrição segura.", origem, "GET", rota,
                nivel == NivelLog.ERROR ? 500 : 404, 15, null, List.of());
    }

    @Test
    void agrupaMesmoTipoEClasseSemPerderAMaisRecenteOuMisturarRotas() {
        var antiga = evento("antiga", NivelLog.ERROR, "ServicoA", "/api/a", 50);
        var recente = evento("recente", NivelLog.ERROR, "ServicoA", "/api/a", 10);
        var grupos = ResumoFalhasLogs.resumir(List.of(antiga, recente,
                evento("outra-classe", NivelLog.ERROR, "ServicoB", "/api/a", 20),
                evento("outra-rota", NivelLog.ERROR, "ServicoA", "/api/b", 30)));
        assertEquals(3, grupos.size());
        assertEquals(2, grupos.getFirst().quantidade());
        assertEquals(antiga.instante(), grupos.getFirst().primeiraOcorrencia());
        assertEquals(recente, grupos.getFirst().ultimaOcorrencia());
    }

    @Test
    void priorizaErrosDepoisRecentesELimitaACincoGrupos() {
        var eventos = new ArrayList<EventoOperacional>();
        eventos.add(evento("erro-antigo", NivelLog.ERROR, "Servico", "/api/erro", 60));
        for (int indice = 0; indice < 8; indice++)
            eventos.add(evento("aviso-" + indice,
                    NivelLog.WARN, "Controlador", "/api/" + indice, indice));
        var grupos = ResumoFalhasLogs.resumir(eventos);
        assertEquals(5, grupos.size());
        assertEquals("erro-antigo", grupos.getFirst().ultimaOcorrencia().id());
        assertEquals("aviso-0", grupos.get(1).ultimaOcorrencia().id());
        assertEquals("aviso-3", grupos.getLast().ultimaOcorrencia().id());
    }

    @Test
    void incluiFalhaDeLoginCom302MasNaoRespostasBemSucedidas() {
        var login = new EventoOperacional("login", agora, NivelLog.WARN, "AUTH_FAILURE", "Requisição concluída.",
                "Seguranca", "POST", "/login", 302, 10, null, List.of());
        var leitura = new EventoOperacional("leitura", agora, NivelLog.DEBUG, "HTTP_200", "Concluída.",
                "Controlador", "GET", "/portal", 200, 10, null, List.of());
        assertEquals(List.of(), ResumoFalhasLogs.resumir(List.of(leitura)));
        assertEquals("login", ResumoFalhasLogs.resumir(List.of(login, leitura)).getFirst().ultimaOcorrencia().id());
    }
}
