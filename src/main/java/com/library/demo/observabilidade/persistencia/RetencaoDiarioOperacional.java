package com.library.demo.observabilidade.persistencia;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;

import com.library.demo.observabilidade.dominio.EventoOperacional;

import tools.jackson.databind.json.JsonMapper;

/** Expira somente arquivos reconhecidos do diário, preservando eventos recentes e arquivos alheios. */
final class RetencaoDiarioOperacional {
    private static final long LIMITE_ARQUIVO = 6_000_000;
    private static final long LIMITE_TOTAL = 36L * 1024 * 1024;
    private static final int LIMITE_ARQUIVOS = 64;
    private final JsonMapper json;

    RetencaoDiarioOperacional(JsonMapper json) {
        this.json = json;
    }

    record Resultado(Instant proximaExpiracao, long expirados, long invalidosRemovidos) { }

    Resultado expurgar(Path diretorio, Instant agora) throws IOException {
        Instant corte = agora.minus(DiarioOperacional.RETENCAO);
        Path[] arquivos;
        try (var itens = Files.list(diretorio)) {
            arquivos = itens.filter(item -> nomeReconhecido(item))
                    .filter(item -> Files.isRegularFile(item, LinkOption.NOFOLLOW_LINKS))
                    .limit(LIMITE_ARQUIVOS + 1L).toArray(Path[]::new);
        }
        if (arquivos.length > LIMITE_ARQUIVOS) throw new IOException("Inventário excede o limite de manutenção.");
        long total = 0;
        for (Path item : arquivos) {
            long tamanho = Files.size(item);
            total += tamanho;
            if (tamanho > LIMITE_ARQUIVO || total > LIMITE_TOTAL)
                throw new IOException("Diário excede o limite seguro de manutenção.");
        }
        limparTemporarios(diretorio);
        Instant proxima = Instant.MAX;
        long expirados = 0;
        long invalidos = 0;
        for (Path item : arquivos) {
            var modificado = Files.getLastModifiedTime(item, LinkOption.NOFOLLOW_LINKS);
            Path temporario = Files.createTempFile(diretorio, ".retencao-eventos-", ".tmp");
            boolean mudou = false;
            int preservados = 0;
            try {
                try (var entrada = Files.newBufferedReader(item, StandardCharsets.UTF_8);
                        var saida = Files.newBufferedWriter(temporario, StandardCharsets.UTF_8)) {
                    String linha;
                    while ((linha = entrada.readLine()) != null) {
                        EventoOperacional evento = decodificar(linha);
                        if (evento != null && evento.instante().isBefore(corte)) {
                            expirados++;
                            mudou = true;
                            continue;
                        }
                        // Linha ilegível não tem data confiável: usa a idade do arquivo.
                        if (evento == null && modificado.toInstant().isBefore(corte)) {
                            invalidos++;
                            mudou = true;
                            continue;
                        }
                        Instant expira = (evento == null ? modificado.toInstant() : evento.instante())
                                .plus(DiarioOperacional.RETENCAO);
                        if (expira.isBefore(proxima)) proxima = expira;
                        saida.write(linha);
                        saida.newLine();
                        preservados++;
                    }
                }
                if (!mudou) continue;
                if (preservados == 0) Files.delete(item);
                else {
                    // Falha de movimento atômico preserva o original e deve ser sinalizada.
                    Files.setLastModifiedTime(temporario, modificado);
                    Files.move(temporario, item, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
                }
            } finally {
                Files.deleteIfExists(temporario);
            }
        }
        return new Resultado(proxima, expirados, invalidos);
    }

    /** Um processo interrompido pode não chegar ao finally; só remove temporários deste expurgo. */
    private void limparTemporarios(Path diretorio) throws IOException {
        Path[] pendentes;
        try (var itens = Files.list(diretorio)) {
            pendentes = itens.filter(item -> item.getFileName().toString().matches("\\.retencao-eventos-\\d+\\.tmp"))
                    .filter(item -> Files.isRegularFile(item, LinkOption.NOFOLLOW_LINKS))
                    .limit(LIMITE_ARQUIVOS + 1L).toArray(Path[]::new);
        }
        if (pendentes.length > LIMITE_ARQUIVOS) throw new IOException("Temporários excedem o limite de manutenção.");
        long total = 0;
        for (Path item : pendentes) {
            long tamanho = Files.size(item);
            total += tamanho;
            if (tamanho > LIMITE_ARQUIVO || total > LIMITE_TOTAL)
                throw new IOException("Temporários excedem o limite seguro de manutenção.");
        }
        for (Path item : pendentes) Files.delete(item);
    }
    static boolean nomeReconhecido(Path item) {
        return item.getFileName().toString().matches("eventos(?:\\.\\d{4}-\\d{2}-\\d{2}\\.\\d+)?\\.jsonl");
    }

    private EventoOperacional decodificar(String linha) {
        if (linha.length() > 8192) return null;
        try {
            var evento = json.readValue(linha, EventoOperacional.class);
            return recuperavel(evento) ? evento : null;
        } catch (RuntimeException erro) {
            return null;
        }
    }

    static boolean recuperavel(EventoOperacional evento) {
        return evento != null && evento.instante() != null && evento.nivel() != null
                && textoPresente(evento.id()) && textoPresente(evento.codigo())
                && textoPresente(evento.descricao()) && textoPresente(evento.origem())
                && textoPresente(evento.metodo()) && textoPresente(evento.rota())
                && evento.status() >= 100 && evento.status() <= 599
                && Double.isFinite(evento.duracaoMs()) && evento.duracaoMs() >= 0
                && (evento.traceId() == null || evento.traceId().matches("[a-fA-F0-9]{32}"));
    }

    private static boolean textoPresente(String texto) {
        return texto != null && !texto.isBlank();
    }
}
