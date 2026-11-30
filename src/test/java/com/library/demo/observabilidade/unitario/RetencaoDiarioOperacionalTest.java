package com.library.demo.observabilidade.unitario;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.test.util.ReflectionTestUtils;

import com.library.demo.observabilidade.dominio.EventoOperacional;
import com.library.demo.observabilidade.dominio.NivelLog;
import com.library.demo.observabilidade.persistencia.DiarioOperacional;

import ch.qos.logback.core.rolling.RollingFileAppender;
import tools.jackson.databind.json.JsonMapper;

/** Usa só arquivos temporários e relógio controlado para conferir prazo, rotação e falhas. */
class RetencaoDiarioOperacionalTest {
    @TempDir Path diretorio;
    private final RelogioControlado relogio = new RelogioControlado(Instant.now());
    private final JsonMapper json = JsonMapper.builder().findAndAddModules().build();

    @Test
    void limpaArquivoAtivoAntesDoReplayMasPreservaLimiteEEventoRecente() throws Exception {
        var antigo = evento(relogio.instant().minus(Duration.ofDays(12)));
        var limite = evento(relogio.instant().minus(DiarioOperacional.RETENCAO));
        var recente = evento(relogio.instant().minusSeconds(60));
        Files.writeString(diretorio.resolve("eventos.jsonl"), linha(antigo) + linha(limite) + linha(recente));
        var diario = abrir();
        try {
            assertEquals(List.of(limite, recente), diario.consultarJanela());
            assertEquals(1, diario.estado().expiradosArquivo());
            assertFalse(contem("eventos.jsonl", antigo.id()));
            assertTrue(contem("eventos.jsonl", limite.id()));
            assertTrue(diario.estado().retencaoDisponivel());
        } finally { diario.fechar(); }
    }

    @Test
    void expiraArquivoEMemoriaMesmoSemNovasRequisicoes() throws Exception {
        var evento = evento(relogio.instant());
        var diario = abrir();
        try {
            diario.registrar(evento);
            aguardar(() -> contem("eventos.jsonl", evento.id()));
            relogio.avancar(DiarioOperacional.RETENCAO.plusSeconds(1));
            assertTrue(diario.consultarJanela().isEmpty());
            aguardar(() -> !contem("eventos.jsonl", evento.id()));
            aguardar(() -> diario.estado().persistenciaDisponivel());
            assertEquals(1, diario.estado().expiradosJanela());
            assertEquals(1, diario.estado().expiradosArquivo());
        } finally { diario.fechar(); }
    }

    @Test
    void eventoJaExpiradoNaoEntraNaFilaNemNoArquivo() throws Exception {
        var antigo = evento(relogio.instant().minus(Duration.ofDays(8)));
        var diario = abrir();
        try {
            diario.registrar(antigo);
            assertTrue(diario.consultarJanela().isEmpty());
            assertEquals(0, diario.estado().pendentes());
            assertEquals(1, diario.estado().expiradosJanela());
        } finally { diario.fechar(); }
        assertFalse(contem("eventos.jsonl", antigo.id()));
    }

    @Test
    void limpaRotacionadosSemExcluirArquivosAlheiosOuPercorrerSubpastas() throws Exception {
        var antigo = evento(relogio.instant().minus(Duration.ofDays(12)));
        String data = DateTimeFormatter.ofPattern("yyyy-MM-dd").withZone(ZoneId.systemDefault()).format(Instant.now());
        Path arquivo = diretorio.resolve("eventos." + data + ".0.jsonl");
        Files.writeString(arquivo, linha(antigo));
        Files.writeString(diretorio.resolve("outro-sistema.jsonl"), linha(antigo));
        Files.createDirectory(diretorio.resolve("subpasta"));
        Files.writeString(diretorio.resolve("subpasta/eventos.jsonl"), linha(antigo));
        var diario = abrir();
        diario.fechar();
        assertFalse(Files.exists(arquivo));
        assertEquals(linha(antigo), Files.readString(diretorio.resolve("outro-sistema.jsonl")));
        assertEquals(linha(antigo), Files.readString(diretorio.resolve("subpasta/eventos.jsonl")));
    }

    @Test
    void linhaIlegivelAntigaExpiraPelaIdadeDoArquivo() throws Exception {
        Path ativo = diretorio.resolve("eventos.jsonl");
        Files.writeString(ativo, "linha incompleta\n");
        Files.setLastModifiedTime(ativo, FileTime.from(relogio.instant().minus(Duration.ofDays(8))));
        var diario = abrir();
        try {
            assertFalse(contem("eventos.jsonl", "incompleta"));
            assertEquals(1, diario.estado().falhasEscrita());
            assertTrue(diario.estado().retencaoDisponivel());
        } finally { diario.fechar(); }
    }

    @Test
    void excessoDeTamanhoSinalizaFalhaSemTruncarERevalidaAposCorrecao() throws Exception {
        Path ativo = diretorio.resolve("eventos.jsonl");
        Files.writeString(ativo, " ".repeat(6_000_001));
        var diario = abrir();
        try {
            assertFalse(diario.estado().retencaoDisponivel());
            assertFalse(diario.estado().persistenciaDisponivel());
            assertEquals(6_000_001, Files.size(ativo));
            assertTrue(diario.estado().falhasRetencao() > 0);
            // Simula correção operacional só no diretório fictício do teste.
            Files.writeString(ativo, "");
            relogio.avancar(Duration.ofSeconds(61));
            aguardar(() -> diario.estado().retencaoDisponivel() && diario.estado().persistenciaDisponivel());
            var recente = evento(relogio.instant());
            diario.registrar(recente);
            aguardar(() -> contem("eventos.jsonl", recente.id()));
        } finally { diario.fechar(); }
    }

    @Test
    void naoSegueLinkDeArquivoRotacionado() throws Exception {
        Path logs = Files.createDirectory(diretorio.resolve("logs"));
        Path alvo = diretorio.resolve("alvo-privado.jsonl");
        String conteudo = linha(evento(relogio.instant().minus(Duration.ofDays(12))));
        Files.writeString(alvo, conteudo);
        try { Files.createSymbolicLink(logs.resolve("eventos.2026-11-01.0.jsonl"), alvo); }
        catch (UnsupportedOperationException | java.io.IOException erro) {
            assumeTrue(false, "Sistema não permite criar symlink nesta execução.");
        }
        var diario = new DiarioOperacional(logs.toString(), true, "uploads", relogio);
        diario.fechar();
        assertEquals(conteudo, Files.readString(alvo));
    }

    @Test
    void filaCheiaNaoBloqueiaRegistroEContabilizaDescartes() throws Exception {
        var diario = new DiarioOperacional("ignorado", false, "uploads", relogio);
        var entrou = new CountDownLatch(1);
        var liberar = new CountDownLatch(1);
        @SuppressWarnings("unchecked") var appender = (RollingFileAppender<String>) mock(RollingFileAppender.class);
        when(appender.isStarted()).thenReturn(true);
        doAnswer(chamada -> { entrou.countDown(); liberar.await(5, TimeUnit.SECONDS); return null; })
                .when(appender).doAppend(anyString());
        ReflectionTestUtils.setField(diario, "arquivo", appender);
        try {
            diario.registrar(evento(relogio.instant()));
            assertTrue(entrou.await(3, TimeUnit.SECONDS));
            assertTimeout(Duration.ofSeconds(2), () -> {
                for (int i = 0; i < 600; i++) diario.registrar(evento(relogio.instant()));
            });
            assertTrue(diario.estado().descartadosPersistencia() >= 88);
            assertEquals(512, diario.estado().pendentes());
            // Eventos que venceram na fila também não podem ser escritos depois.
            relogio.avancar(DiarioOperacional.RETENCAO.plusSeconds(1));
            assertTrue(diario.consultarJanela().isEmpty());
        } finally { liberar.countDown(); diario.fechar(); }
        verify(appender, times(1)).doAppend(anyString());
    }

    @Test
    void rotacionaAoUltrapassarCincoMiBSemPerderOArquivoAtivo() throws Exception {
        var diario = abrir();
        try {
            @SuppressWarnings("unchecked") var appender = (RollingFileAppender<String>) ReflectionTestUtils.getField(diario, "arquivo");
            assertNotNull(appender);
            String registro = "{}" + " ".repeat(5000);
            for (int i = 0; i < 1500; i++) appender.doAppend(registro);
        } finally { diario.fechar(); }
        try (var arquivos = Files.list(diretorio)) {
            assertTrue(arquivos.anyMatch(item -> item.getFileName().toString().matches("eventos\\.\\d{4}-\\d{2}-\\d{2}\\.\\d+\\.jsonl")));
        }
        assertTrue(Files.size(diretorio.resolve("eventos.jsonl")) < 5L * 1024 * 1024);
    }

    @Test
    void limitaVolumeDosArquivosRotacionados() throws Exception {
        var diario = abrir();
        try {
            @SuppressWarnings("unchecked") var appender = (RollingFileAppender<String>) ReflectionTestUtils.getField(diario, "arquivo");
            assertNotNull(appender);
            String registro = "{}" + " ".repeat(4096);
            for (int i = 0; i < 10_000; i++) appender.doAppend(registro);
            aguardar(() -> tamanhoRotacionados() <= 25L * 1024 * 1024);
        } finally { diario.fechar(); }
        assertTrue(tamanhoRotacionados() <= 25L * 1024 * 1024);
    }

    @Test
    void inventarioExcessivoSinalizaFalhaSemExcluirArquivos() throws Exception {
        String antigo = linha(evento(relogio.instant().minus(Duration.ofDays(8))));
        for (int i = 0; i < 65; i++) Files.writeString(diretorio.resolve("eventos.2026-11-30." + i + ".jsonl"), antigo);
        var diario = abrir();
        try {
            assertFalse(diario.estado().retencaoDisponivel());
            assertFalse(diario.estado().persistenciaDisponivel());
            try (var arquivos = Files.list(diretorio)) { assertEquals(65, arquivos.count()); }
        } finally { diario.fechar(); }
    }
    @Test
    void removeTemporarioDeLimpezaInterrompidaSemApagarArquivoAlheio() throws Exception {
        Path temporario = Files.createTempFile(diretorio, ".retencao-eventos-", ".tmp");
        Files.writeString(temporario, linha(evento(relogio.instant())));
        Path alheio = diretorio.resolve(".retencao-outro.tmp");
        Files.writeString(alheio, "preservar");
        var diario = abrir();
        diario.fechar();
        assertFalse(Files.exists(temporario));
        assertEquals("preservar", Files.readString(alheio));
    }
    private long tamanhoRotacionados() throws Exception {
        try (var arquivos = Files.list(diretorio)) {
            long total = 0;
            for (Path item : arquivos.filter(item -> item.getFileName().toString().startsWith("eventos.")
                    && !item.getFileName().toString().equals("eventos.jsonl")).toList()) {
                try { total += Files.size(item); }
                catch (java.nio.file.NoSuchFileException removidoPelaRotacao) { /* Limpeza assíncrona já removeu este arquivo. */ }
            }
            return total;
        }
    }

    private DiarioOperacional abrir() { return new DiarioOperacional(diretorio.toString(), true, "uploads", relogio); }
    private EventoOperacional evento(Instant instante) {
        return new EventoOperacional(UUID.randomUUID().toString(), instante, NivelLog.INFO,
                "HTTP_200", "Registro fictício.", "Teste", "GET", "/ensaio", 200, 1, null, List.of());
    }
    private String linha(EventoOperacional evento) { return json.writeValueAsString(evento) + "\n"; }
    private boolean contem(String nome, String texto) throws Exception {
        try { return Files.readString(diretorio.resolve(nome)).contains(texto); }
        catch (java.nio.file.NoSuchFileException ausente) { return false; }
    }
    private void aguardar(Verificacao condicao) throws Exception {
        long limite = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (!condicao.valida() && System.nanoTime() < limite) Thread.sleep(20);
        assertTrue(condicao.valida(), "Condição assíncrona não confirmada.");
    }
    @FunctionalInterface private interface Verificacao { boolean valida() throws Exception; }
    private static final class RelogioControlado extends Clock {
        private final AtomicReference<Instant> instante;
        RelogioControlado(Instant inicial) { instante = new AtomicReference<>(inicial); }
        void avancar(Duration duracao) { instante.updateAndGet(atual -> atual.plus(duracao)); }
        @Override public ZoneId getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(ZoneId zona) { return this; }
        @Override public Instant instant() { return instante.get(); }
    }
}
