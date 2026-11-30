package com.library.demo.observabilidade.unitario;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.library.demo.observabilidade.aplicacao.ConsultaLogs;
import com.library.demo.observabilidade.aplicacao.PainelLogsService;
import com.library.demo.observabilidade.dominio.EventoOperacional;
import com.library.demo.observabilidade.dominio.NivelLog;
import com.library.demo.observabilidade.persistencia.DiarioOperacional;

/** Confere filtros, paginação e métricas calculadas a partir dos eventos de teste. */
class PainelLogsServiceTest {
    private final Instant agora = Instant.parse("2026-11-13T12:00:00Z");

    private ConsultaLogs consulta(NivelLog nivel, int pagina) {
        return new ConsultaLogs(agora.minusSeconds(3600), agora, nivel, "", "", "", "", pagina);
    }

    @Test
    void calculaTaxasP95EAlertaSemConfundirFiltroDaListaComMetricas() {
        var diario = new DiarioOperacional("ignorado", false, "uploads", Clock.fixed(agora, ZoneOffset.UTC));
        try {
            for (int indice = 1; indice <= 20; indice++)
                diario.registrar(evento(indice <= 11, indice * 10));
            var painel = new PainelLogsService(diario, Clock.fixed(agora, ZoneOffset.UTC))
                    .consultar(consulta(NivelLog.ERROR, 0));
            assertEquals(20, painel.requisicoes());
            assertEquals(11, painel.total());
            assertEquals(55.0, painel.taxaErros());
            assertEquals(45.0, painel.sucessoHttp());
            assertEquals(190, painel.p95Ms());
            assertEquals(105, painel.mediaMs());
            assertTrue(painel.alerta());
            assertEquals(11, painel.errosUltimosCincoMinutos());
            assertEquals(20, painel.serie().stream().mapToLong(ponto -> ponto.requisicoes()).sum());
            assertEquals(11, painel.recorrencias().getFirst().quantidade());
        } finally {
            diario.fechar();
        }
    }

    @Test
    void paginaEJanelaVaziaNaoProduzemTaxasFicticias() {
        var diario = new DiarioOperacional("ignorado", false, "uploads", Clock.fixed(agora, ZoneOffset.UTC));
        try {
            var service = new PainelLogsService(diario, Clock.fixed(agora, ZoneOffset.UTC));
            var vazio = service.consultar(consulta(null, 0));
            assertEquals(0, vazio.requisicoes());
            assertFalse(vazio.alerta());
            assertEquals(0, vazio.p95Ms());
            for (int i = 0; i < 26; i++)
                diario.registrar(evento(false, 2));
            var primeira = service.consultar(consulta(null, 0));
            assertEquals(20, primeira.itens().size());
            var ultima = service.consultar(consulta(null, 999));
            assertEquals(2, ultima.paginas());
            assertEquals(1, ultima.pagina());
            assertEquals(6, ultima.itens().size());
            assertEquals(26, ultima.total());
            assertTrue(ultima.itens().stream().noneMatch(item -> primeira.itens().contains(item)));
        } finally {
            diario.fechar();
        }
    }

    @Test
    void rejeitaPeriodoMuitoLongoEOuFiltrosSemLimite() {
        assertThrows(IllegalArgumentException.class,
                () -> new ConsultaLogs(agora.minusSeconds(604801), agora, null, "", "", "", "", 0));
        assertThrows(IllegalArgumentException.class,
                () -> new ConsultaLogs(agora, agora.minusSeconds(1), null, "", "", "", "", 0));
        assertThrows(IllegalArgumentException.class,
                () -> new ConsultaLogs(agora, agora, null, "a".repeat(101), "", "", "", 0));
        assertFalse(new ConsultaLogs(agora.minusSeconds(60), agora, null, "", "", "", "<script>", 0)
                .corresponde(evento(false, 1)));
    }

    @Test
    void graficoIncluiTodosOsEventosDaHoraAteOLimiteFinalInclusive() {
        var diario = new DiarioOperacional("ignorado", false, "uploads", Clock.fixed(agora, ZoneOffset.UTC));
        try {
            var inicio = agora.minusSeconds(3600);
            for (var instante : List.of(inicio.minusNanos(1), inicio, inicio.plusSeconds(1800), agora,
                    agora.plusNanos(1))) {
                diario.registrar(new EventoOperacional(UUID.randomUUID().toString(), instante,
                        NivelLog.DEBUG, "HTTP_200", "Concluída.", "Controlador", "GET", "/portal", 200, 5, null,
                        List.of()));
            }
            var painel = new PainelLogsService(diario, Clock.fixed(agora, ZoneOffset.UTC)).consultar(consulta(null, 0));
            assertEquals(3, painel.requisicoes());
            assertEquals(3, painel.serie().stream().mapToLong(ponto -> ponto.requisicoes()).sum());
            assertEquals(1, painel.serie().getFirst().requisicoes());
            assertEquals(1, painel.serie().getLast().requisicoes());
            assertTrue(painel.itens().stream()
                    .allMatch(item -> !item.instante().isBefore(inicio) && !item.instante().isAfter(agora)));
            var serie = new PainelLogsService(diario, Clock.fixed(agora, ZoneOffset.UTC)).consultarSerie(inicio, agora);
            assertEquals(painel.requisicoes(), serie.requisicoes());
            assertEquals(painel.serie(), serie.serie());
        } finally {
            diario.fechar();
        }
    }

    @Test
    void serieLevePreservaContagensFalhasEIntervalosSemDados() {
        var diario = new DiarioOperacional("ignorado", false, "uploads", Clock.fixed(agora, ZoneOffset.UTC));
        try {
            var service = new PainelLogsService(diario, Clock.fixed(agora, ZoneOffset.UTC));
            var consulta = consulta(NivelLog.ERROR, 0);
            var vazia = service.consultarSerie(consulta.de(), consulta.ate());
            assertEquals(0, vazia.requisicoes());
            assertEquals(24, vazia.serie().size());
            assertTrue(vazia.serie().stream().allMatch(ponto -> ponto.requisicoes() == 0 && ponto.erros() == 0));
            diario.registrar(evento(true, 10));
            diario.registrar(evento(false, 50));
            var completa = service.consultar(consulta);
            var leve = service.consultarSerie(consulta.de(), consulta.ate());
            assertEquals(agora, leve.consultadoEm());
            assertEquals(completa.requisicoes(), leve.requisicoes());
            assertEquals(completa.serie(), leve.serie());
            assertEquals(1, leve.serie().stream().mapToLong(ponto -> ponto.erros()).sum());
            assertThrows(IllegalArgumentException.class,
                    () -> service.consultarSerie(agora.minusSeconds(604801), agora));
            assertThrows(IllegalArgumentException.class,
                    () -> service.consultarSerie(agora, agora.minusSeconds(1)));
        } finally {
            diario.fechar();
        }
    }

    @Test
    void contabiliza4xxPeloStatusSemConfundirComWarnDeLogin() {
        var diario = new DiarioOperacional("ignorado", false, "uploads", Clock.fixed(agora, ZoneOffset.UTC));
        try {
            for (int status : List.of(302, 403, 404, 503)) {
                diario.registrar(new EventoOperacional(UUID.randomUUID().toString(), agora.minusSeconds(1),
                        status == 503 ? NivelLog.ERROR : NivelLog.WARN, "HTTP_" + status,
                        "Descrição segura.", "Componente", "GET", "/login", status, 5, null, List.of()));
            }
            var painel = new PainelLogsService(diario, Clock.fixed(agora, ZoneOffset.UTC)).consultar(consulta(null, 0));
            assertEquals(2, painel.respostas4xx());
            assertEquals(3, painel.niveis().get(NivelLog.WARN));
            assertEquals(1, painel.erros());
        } finally {
            diario.fechar();
        }
    }

    private EventoOperacional evento(boolean erro, double duracao) {
        return new EventoOperacional(UUID.randomUUID().toString(), agora.minusSeconds(10),
                erro ? NivelLog.ERROR : NivelLog.DEBUG,
                erro ? "BANCO_INDISPONIVEL" : "HTTP_200", "Descrição segura.", "Componente", "GET", "/api/obras/{id}",
                erro ? 503 : 200, duracao, null, List.of());
    }

    @Test
    void metodoHttpTemCorrespondenciaExataEBuscaIncluiIdEOrigem() {
        var item = evento(false, 5);
        var get = new ConsultaLogs(agora.minusSeconds(60), agora, null, "", "", "", "", 0, "get");
        var post = new ConsultaLogs(agora.minusSeconds(60), agora, null, "", "", "", "", 0, "POST");
        assertTrue(get.corresponde(item));
        assertFalse(post.corresponde(item));
        assertTrue(new ConsultaLogs(agora.minusSeconds(60), agora, null, "", "", "", item.id(), 0).corresponde(item));
        assertTrue(
                new ConsultaLogs(agora.minusSeconds(60), agora, null, "", "", "", "componente", 0).corresponde(item));
        assertThrows(IllegalArgumentException.class, () -> new ConsultaLogs(agora.minusSeconds(60), agora,
                null, "", "", "", "", 0, "GET.*"));
    }

    @Test
    void detalha4xxSemMisturarStatusMetodosOuRotas() {
        var diario = new DiarioOperacional("ignorado", false, "uploads", Clock.fixed(agora, ZoneOffset.UTC));
        try {
            for (String metodo : List.of("GET", "GET", "POST")) {
                diario.registrar(new EventoOperacional(UUID.randomUUID().toString(), agora.minusSeconds(1),
                        NivelLog.WARN, "HTTP_401", "Acesso recusado.", "Componente", metodo,
                        "/login", 401, 10, null, List.of()));
            }
            for (int status : List.of(404, 429, 500)) {
                diario.registrar(new EventoOperacional(UUID.randomUUID().toString(), agora.minusSeconds(1),
                        status == 500 ? NivelLog.ERROR : NivelLog.WARN, "HTTP_" + status, "Falha segura.",
                        "Componente", "GET", "/api/obras/{id}", status, 10, null, List.of()));
            }
            var painel = new PainelLogsService(diario, Clock.fixed(agora, ZoneOffset.UTC)).consultar(consulta(null, 0));
            assertEquals(5, painel.respostas4xx());
            assertEquals(4, painel.grupos4xx());
            assertEquals(4, painel.detalhes4xx().size());
            assertEquals(401, painel.detalhes4xx().getFirst().status());
            assertEquals("GET", painel.detalhes4xx().getFirst().metodo());
            assertEquals(2, painel.detalhes4xx().getFirst().quantidade());
            assertTrue(painel.detalhes4xx().stream().anyMatch(item -> item.status() == 429));
            assertTrue(painel.detalhes4xx().stream().noneMatch(item -> item.status() >= 500));
        } finally {
            diario.fechar();
        }
    }
}
