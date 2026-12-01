package com.library.demo.observabilidade.persistencia;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.library.demo.observabilidade.dominio.EventoOperacional;

import ch.qos.logback.classic.LoggerContext;
import ch.qos.logback.core.encoder.EncoderBase;
import ch.qos.logback.core.rolling.RollingFileAppender;
import ch.qos.logback.core.rolling.SizeAndTimeBasedRollingPolicy;
import ch.qos.logback.core.status.Status;
import ch.qos.logback.core.util.FileSize;
import jakarta.annotation.PreDestroy;
import tools.jackson.databind.json.JsonMapper;

/** Fila limitada e janela consultável; arquivos privados independentes do banco. */
@Component
public class DiarioOperacional {
    public static final int LIMITE_CONSULTA = 10_000;
    public static final Duration RETENCAO = Duration.ofDays(7);
    private final Clock relogio;
    private final RetencaoDiarioOperacional retencao;
    private Path diretorioArquivo;
    private final AtomicReference<Instant> proximaExpiracao = new AtomicReference<>(Instant.MAX);
    private Instant proximaManutencao = Instant.MIN;
    private final AtomicLong expiradosJanela = new AtomicLong();
    private final AtomicLong expiradosArquivo = new AtomicLong();
    private final AtomicLong falhasRetencao = new AtomicLong();
    private volatile boolean retencaoDisponivel = true;
    private final ArrayDeque<EventoOperacional> janela = new ArrayDeque<>();
    private final ArrayBlockingQueue<EventoOperacional> fila = new ArrayBlockingQueue<>(512);
    private final AtomicLong descartados = new AtomicLong();
    private final AtomicLong falhasEscrita = new AtomicLong();
    private final JsonMapper json = JsonMapper.builder().findAndAddModules().build();
    private final java.util.concurrent.ExecutorService escritor;
    private volatile RollingFileAppender<String> arquivo;
    private ch.qos.logback.core.status.StatusListener observador;
    private volatile boolean ativo = true;
    private volatile boolean persistenciaDisponivel;
    private volatile boolean falhaDoAppender;
    private long foraDaJanela;

    public DiarioOperacional(String diretorio, boolean persistir) {
        this(diretorio, persistir, "uploads");
    }

    public DiarioOperacional(String diretorio, boolean persistir, String uploads) {
        this(diretorio, persistir, uploads, Clock.systemUTC());
    }

    @Autowired
    public DiarioOperacional(@Value("${biblioteca.logs.diretorio:logs}") String diretorio,
            @Value("${biblioteca.logs.persistir:true}") boolean persistir,
            @Value("${biblioteca.upload.diretorio:uploads}") String uploads, Clock relogio) {
        this.relogio = relogio;
        this.retencao = new RetencaoDiarioOperacional(json);
        if (persistir) preparar(Path.of(diretorio).toAbsolutePath().normalize(), Path.of(uploads).toAbsolutePath().normalize());
        escritor = Executors.newSingleThreadExecutor(Thread.ofPlatform()
                .daemon(true).name("diario-operacional").factory());
        escritor.submit(this::consumir);
    }

    public void registrar(EventoOperacional evento) {
        if (evento.instante().isBefore(relogio.instant().minus(RETENCAO))) {
            expiradosJanela.incrementAndGet();
            return;
        }
        synchronized (janela) {
            if (janela.size() == LIMITE_CONSULTA) { janela.removeFirst(); foraDaJanela++; }
            janela.addLast(evento);
            agendarExpiracao(evento.instante().plus(RETENCAO));
        }
        if (!ativo || !fila.offer(evento)) descartados.incrementAndGet();
    }

    public List<EventoOperacional> consultarJanela() {
        synchronized (janela) { expirarJanela(); return List.copyOf(janela); }
    }

    public Estado estado() {
        synchronized (janela) {
            expirarJanela();
            return new Estado(persistenciaDisponivel && retencaoDisponivel, descartados.get(), falhasEscrita.get(),
                    fila.size(), foraDaJanela, LIMITE_CONSULTA, expiradosJanela.get(), expiradosArquivo.get(), falhasRetencao.get(), retencaoDisponivel);
        }
    }

    public record Estado(boolean persistenciaDisponivel, long descartadosPersistencia,
            long falhasEscrita, int pendentes, long foraDaJanela, int limiteConsulta,
            long expiradosJanela, long expiradosArquivo, long falhasRetencao, boolean retencaoDisponivel) { }

    private void preparar(Path diretorio, Path uploads) {
        try {
            validarDiretorioPrivado(diretorio, uploads);
            Files.createDirectories(diretorio);
            validarDiretorioPrivado(diretorio.toRealPath(), Files.exists(uploads) ? uploads.toRealPath() : uploads);
            if (Files.isSymbolicLink(diretorio.resolve("eventos.jsonl"))) throw new java.io.IOException("Arquivo inválido.");
            diretorioArquivo = diretorio;
            atualizarRetencao(retencao.expurgar(diretorio, relogio.instant()));
            carregar(diretorio);
            iniciarArquivo(diretorio);
        } catch (Exception erro) {
            falhasEscrita.incrementAndGet();
            if (diretorioArquivo != null) {
                retencaoDisponivel = false;
                falhasRetencao.incrementAndGet();
                proximaExpiracao.set(relogio.instant());
                proximaManutencao = proximaExpiracao.get().plusSeconds(60);
            }
            LoggerFactory.getLogger(DiarioOperacional.class).warn("DIARIO_INDISPONIVEL: somente janela em memória.");
        }
    }

    private void iniciarArquivo(Path diretorio) {
        if (observador != null) ((LoggerContext) LoggerFactory.getILoggerFactory()).getStatusManager().remove(observador);
        var contexto = (LoggerContext) LoggerFactory.getILoggerFactory();
        arquivo = new RollingFileAppender<>();
        arquivo.setContext(contexto);
        arquivo.setName("DIARIO_OPERACIONAL");
        observador = status -> {
            if (falhaPertenceAoDiario(status)) {
                falhaDoAppender = true;
                persistenciaDisponivel = false;
                falhasEscrita.incrementAndGet();
            }
        };
        contexto.getStatusManager().add(observador);
        arquivo.setFile(diretorio.resolve("eventos.jsonl").toString());
        var politica = new SizeAndTimeBasedRollingPolicy<String>();
        politica.setContext(contexto);
        politica.setParent(arquivo);
        politica.setFileNamePattern(diretorio.resolve("eventos.%d{yyyy-MM-dd}.%i.jsonl").toString());
        politica.setMaxFileSize(FileSize.valueOf("5MB"));
        politica.setMaxHistory(7);
        politica.setTotalSizeCap(FileSize.valueOf("25MB"));
        politica.setCleanHistoryOnStart(true);
        politica.start();
        var encoder = new EncoderBase<String>() {
            @Override public byte[] headerBytes() { return null; }
            @Override public byte[] footerBytes() { return null; }
            @Override public byte[] encode(String evento) {
                return (evento + "\n").getBytes(StandardCharsets.UTF_8);
            }
        };
        encoder.setContext(contexto);
        encoder.start();
        arquivo.setEncoder(encoder);
        arquivo.setRollingPolicy(politica);
        arquivo.start();
        persistenciaDisponivel = arquivo.isStarted() && !falhaDoAppender;
    }

    private boolean falhaPertenceAoDiario(Status status) {
        Object origem = status.getOrigin();
        if (status.getLevel() >= Status.ERROR && origem != null && (origem == arquivo || origem == arquivo.getOutputStream()
                || origem == arquivo.getRollingPolicy() || origem == arquivo.getEncoder())) return true;
        for (var filhos = status.iterator(); filhos.hasNext();) {
            if (falhaPertenceAoDiario(filhos.next())) return true;
        }
        return false;
    }

    private void validarDiretorioPrivado(Path diretorio, Path uploads) throws java.io.IOException {
        if (diretorio.startsWith(uploads) || Files.isSymbolicLink(diretorio)
                || List.of("src/main/resources/static", "src/main/resources/public", "static", "public")
                        .stream().map(item -> Path.of(item).toAbsolutePath().normalize())
                        .anyMatch(diretorio::startsWith)) {
            throw new java.io.IOException("O diário exige diretório privado.");
        }
    }

    private void carregar(Path diretorio) throws java.io.IOException {
        try (var arquivos = Files.list(diretorio)) {
            var candidatos = arquivos.filter(item -> item.getFileName().toString()
                            .matches("eventos(?:\\.\\d{4}-\\d{2}-\\d{2}\\.\\d+)?\\.jsonl"))
                    .filter(item -> Files.isRegularFile(item, LinkOption.NOFOLLOW_LINKS))
                    .sorted(Comparator.comparingLong(this::modificado).reversed()).limit(64).toList();
            var selecionados = new java.util.ArrayList<java.nio.file.Path>();
            long bytes = 0;
            for (Path item : candidatos) {
                long tamanho = Files.size(item);
                if (tamanho > 6_000_000 || bytes + tamanho > 30_000_000) continue;
                bytes += tamanho;
                selecionados.add(item);
            }
            java.util.Collections.reverse(selecionados);
            for (Path item : selecionados) {
                try (var linhas = Files.newBufferedReader(item, StandardCharsets.UTF_8)) {
                    String linha;
                    while ((linha = linhas.readLine()) != null) {
                        if (linha.length() > 8192) { falhasEscrita.incrementAndGet(); continue; }
                        try {
                            var evento = json.readValue(linha, EventoOperacional.class);
                            if (!RetencaoDiarioOperacional.recuperavel(evento)) { falhasEscrita.incrementAndGet(); continue; }
                            if (evento.instante().isBefore(relogio.instant().minus(RETENCAO))) continue;
                            if (janela.size() == LIMITE_CONSULTA) { janela.removeFirst(); foraDaJanela++; }
                            janela.addLast(evento);
                            agendarExpiracao(evento.instante().plus(RETENCAO));
                        } catch (RuntimeException erro) { falhasEscrita.incrementAndGet(); }
                    }
                }
            }
        }
    }

    private long modificado(Path caminho) {
        try { return Files.getLastModifiedTime(caminho, LinkOption.NOFOLLOW_LINKS).toMillis(); }
        catch (java.io.IOException erro) { return 0; }
    }

    private void agendarExpiracao(Instant instante) {
        proximaExpiracao.updateAndGet(atual -> instante.isBefore(atual) ? instante : atual);
    }

    private void expirarJanela() {
        Instant corte = relogio.instant().minus(RETENCAO);
        int antes = janela.size();
        janela.removeIf(evento -> evento.instante().isBefore(corte));
        expiradosJanela.addAndGet(antes - janela.size());
    }

    private void atualizarRetencao(RetencaoDiarioOperacional.Resultado resultado) {
        proximaExpiracao.set(resultado.proximaExpiracao());
        expiradosArquivo.addAndGet(resultado.expirados());
        falhasEscrita.addAndGet(resultado.invalidosRemovidos());
        retencaoDisponivel = true;
    }

    /** Executada pelo único escritor; requisições não aguardam leitura/regravação de disco. */
    private void manterRetencao() {
        Instant agora = relogio.instant();
        if (agora.isBefore(proximaManutencao) || agora.isBefore(proximaExpiracao.get())) return;
        proximaManutencao = agora.plusSeconds(60);
        synchronized (janela) { expirarJanela(); }
        if (diretorioArquivo != null) {
            persistenciaDisponivel = false;
            if (arquivo != null) arquivo.stop();
            try {
                atualizarRetencao(retencao.expurgar(diretorioArquivo, agora));
                iniciarArquivo(diretorioArquivo);
            } catch (Exception erro) {
                retencaoDisponivel = false;
                falhasRetencao.incrementAndGet();
                proximaExpiracao.set(agora);
            }
        } else proximaExpiracao.set(Instant.MAX);
        synchronized (janela) {
            for (var evento : janela) {
                Instant expira = evento.instante().plus(RETENCAO);
                agendarExpiracao(expira);
            }
        }
    }

    private void consumir() {
        try {
            while (ativo || !fila.isEmpty()) {
                try {
                    var evento = fila.poll(200, TimeUnit.MILLISECONDS);
                    manterRetencao();
                    if (evento == null) continue;
                    if (evento.instante().isBefore(relogio.instant().minus(RETENCAO))) continue;
                    Instant expira = evento.instante().plus(RETENCAO);
                    agendarExpiracao(expira);
                    if (arquivo == null || !arquivo.isStarted()) continue;
                    arquivo.doAppend(json.writeValueAsString(evento));
                    // Logback pode interromper o appender após falha de I/O.
                    if (!arquivo.isStarted()) { persistenciaDisponivel = false; falhasEscrita.incrementAndGet(); }
                } catch (InterruptedException erro) { Thread.currentThread().interrupt(); break; }
                catch (RuntimeException erro) { persistenciaDisponivel = false; falhasEscrita.incrementAndGet(); }
            }
        } finally {
            if (arquivo != null) arquivo.stop();
            if (observador != null) ((LoggerContext) LoggerFactory.getILoggerFactory()).getStatusManager().remove(observador);
        }
    }

    @PreDestroy
    public void fechar() {
        ativo = false;
        escritor.shutdown();
        try { if (!escritor.awaitTermination(3, TimeUnit.SECONDS)) escritor.shutdownNow(); }
        catch (InterruptedException erro) { Thread.currentThread().interrupt(); escritor.shutdownNow(); }
    }
}
