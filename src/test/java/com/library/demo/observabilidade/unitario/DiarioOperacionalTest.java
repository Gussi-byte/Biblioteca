package com.library.demo.observabilidade.unitario;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.slf4j.LoggerFactory;
import org.springframework.test.util.ReflectionTestUtils;

import ch.qos.logback.classic.LoggerContext;
import ch.qos.logback.core.status.ErrorStatus;
import ch.qos.logback.core.status.InfoStatus;

import com.library.demo.observabilidade.dominio.EventoOperacional;
import com.library.demo.observabilidade.dominio.NivelLog;
import com.library.demo.observabilidade.persistencia.DiarioOperacional;

/** Confere persistência, recuperação e falhas do diário de logs em arquivos temporários. */
class DiarioOperacionalTest {
    @TempDir
    Path diretorio;

    @Test
    void persisteJsonEstruturadoERecuperaAposReinicio() throws Exception {
        var evento = evento();
        var diario = new DiarioOperacional(diretorio.toString(), true);
        diario.registrar(evento);
        diario.fechar();
        String json = Files.readString(diretorio.resolve("eventos.jsonl"));
        assertTrue(json.contains("RECURSO_NAO_ENCONTRADO"));
        assertTrue(json.contains(evento.id()));
        var reiniciado = new DiarioOperacional(diretorio.toString(), true);
        try {
            assertEquals(evento.id(), reiniciado.consultarJanela().getFirst().id());
        } finally {
            reiniciado.fechar();
        }
    }

    @Test
    void falhaDeDiscoNaoInterrompeAJanelaEmMemoria() throws Exception {
        var arquivo = diretorio.resolve("nao-e-diretorio");
        Files.writeString(arquivo, "teste");
        var diario = new DiarioOperacional(arquivo.toString(), true);
        try {
            assertDoesNotThrow(() -> diario.registrar(evento()));
            assertEquals(1, diario.consultarJanela().size());
            assertFalse(diario.estado().persistenciaDisponivel());
            assertTrue(diario.estado().falhasEscrita() > 0);
        } finally {
            diario.fechar();
        }
    }

    @Test
    void ignoraLinhasIncompletasOuInvalidasSemPerderEventosValidos() throws Exception {
        var evento = evento();
        var json = tools.jackson.databind.json.JsonMapper.builder().findAndAddModules().build();
        String valido = json.writeValueAsString(evento);
        var invalidos = new java.util.ArrayList<String>();
        invalidos.add("null");
        invalidos.add("{invalido}");
        invalidos.add("{\"id\":\"parcial\",\"instante\":\"2026-11-13T12:00:00Z\",\"nivel\":\"WARN\"}");
        for (String campo : List.of("id", "instante", "nivel", "codigo", "descricao", "origem", "metodo", "rota")) {
            var objeto = json.readTree(valido).deepCopy();
            ((tools.jackson.databind.node.ObjectNode) objeto).putNull(campo);
            invalidos.add(json.writeValueAsString(objeto));
        }
        invalidos.add(valido.replace("\"status\":404", "\"status\":99"));
        invalidos.add(valido.replace("\"duracaoMs\":2.0", "\"duracaoMs\":-1.0"));
        invalidos.add(valido.replace("\"traceId\":null", "\"traceId\":\"invalido\""));
        Files.writeString(diretorio.resolve("eventos.jsonl"),
                String.join("\n", invalidos) + "\n" + valido + "\n");

        var diario = new DiarioOperacional(diretorio.toString(), true);
        try {
            assertEquals(List.of(evento), diario.consultarJanela());
            assertEquals(invalidos.size(), diario.estado().falhasEscrita());
            assertTrue(diario.estado().persistenciaDisponivel());
        } finally {
            diario.fechar();
        }
    }

    @Test
    void limitaJanelaParaEvitarCrescimentoSemControle() {
        var diario = new DiarioOperacional("ignorado", false);
        try {
            for (int i = 0; i < 10_010; i++)
                diario.registrar(evento());
            assertEquals(10_000, diario.consultarJanela().size());
            assertEquals(10, diario.estado().foraDaJanela());
        } finally {
            diario.fechar();
        }
    }

    @Test
    void naoPermiteArmazenarDiarioEmUploadsPublicos() throws Exception {
        Path uploads = diretorio.resolve("uploads");
        var diario = new DiarioOperacional(uploads.resolve("logs").toString(), true, uploads.toString());
        try {
            assertFalse(diario.estado().persistenciaDisponivel());
            assertFalse(Files.exists(uploads.resolve("logs/eventos.jsonl")));
        } finally {
            diario.fechar();
        }
    }

    @Test
    void erroDeOutroComponenteLogbackNaoAlteraASaudeDoDiario() throws Exception {
        var diario = new DiarioOperacional(diretorio.toString(), true);
        var evento = evento();
        try {
            var contexto = (LoggerContext) LoggerFactory.getILoggerFactory();
            contexto.getStatusManager().add(new ErrorStatus("Falha sintética externa", new Object()));
            // Até status sem origem podem pertencer a outro componente.
            contexto.getStatusManager().add(new ErrorStatus("Falha sintética sem origem", null));
            diario.registrar(evento);
            assertTrue(diario.estado().persistenciaDisponivel());
            assertEquals(0, diario.estado().falhasEscrita());
        } finally {
            diario.fechar();
        }
        assertTrue(Files.readString(diretorio.resolve("eventos.jsonl")).contains(evento.id()));
    }

    @Test
    void erroDoProprioAppenderExigeReinicioParaRevalidarASaude() {
        var diario = new DiarioOperacional(diretorio.toString(), true);
        try {
            var contexto = (LoggerContext) LoggerFactory.getILoggerFactory();
            Object appender = ReflectionTestUtils.getField(diario, "arquivo");
            assertNotNull(appender);
            contexto.getStatusManager().add(new ErrorStatus("Falha sintética do diário", appender));
            assertFalse(diario.estado().persistenciaDisponivel());
            assertEquals(1, diario.estado().falhasEscrita());
            diario.registrar(evento());
        } finally {
            diario.fechar();
        }
        var reiniciado = new DiarioOperacional(diretorio.toString(), true);
        try {
            assertTrue(reiniciado.estado().persistenciaDisponivel());
        } finally {
            reiniciado.fechar();
        }
    }

    @Test
    void reconheceErroAninhadoDoFluxoDeSaidaDoDiario() {
        var diario = new DiarioOperacional(diretorio.toString(), true);
        try {
            var contexto = (LoggerContext) LoggerFactory.getILoggerFactory();
            var appender = (ch.qos.logback.core.rolling.RollingFileAppender<?>) ReflectionTestUtils.getField(diario,
                    "arquivo");
            assertNotNull(appender);
            var status = new ErrorStatus("Falha sintética agrupada", new Object());
            status.add(new ErrorStatus("Falha sintética de saída", appender.getOutputStream()));
            contexto.getStatusManager().add(status);
            assertFalse(diario.estado().persistenciaDisponivel());
            assertEquals(1, diario.estado().falhasEscrita());
        } finally {
            diario.fechar();
        }
    }

    @Test
    void informacaoDoDiarioEmErroDeOutroComponenteNaoIndicaFalhaDeEscrita() {
        var diario = new DiarioOperacional(diretorio.toString(), true);
        try {
            var contexto = (LoggerContext) LoggerFactory.getILoggerFactory();
            Object appender = ReflectionTestUtils.getField(diario, "arquivo");
            assertNotNull(appender);
            var status = new ErrorStatus("Falha sintética externa", new Object());
            status.add(new InfoStatus("Informação normal do diário", appender));
            contexto.getStatusManager().add(status);
            assertTrue(diario.estado().persistenciaDisponivel());
            assertEquals(0, diario.estado().falhasEscrita());
        } finally {
            diario.fechar();
        }
    }

    private EventoOperacional evento() {
        return new EventoOperacional(UUID.randomUUID().toString(), Instant.now(), NivelLog.WARN,
                "RECURSO_NAO_ENCONTRADO", "Recurso ausente.", "Componente", "GET", "/api/obras/{id}", 404, 2, null,
                List.of());
    }
}
