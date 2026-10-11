package com.library.demo.architecture;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;
import org.junit.jupiter.api.Test;

/** Valida invariantes duráveis da organização do código Java. */
class PackageArchitectureTest {

    private static final Path JAVA_PRINCIPAL = Path.of("src", "main", "java");

    private static final List<String> PACOTES_LEGADOS = List.of(
            "com.library.demo.model",
            "com.library.demo.service",
            "com.library.demo.repository",
            "com.library.demo.controller",
            "com.library.demo.dto",
            "com.library.demo.security",
            "com.library.demo.config",
            "com.library.demo.notificacao.config",
            "com.library.demo.notificacao.scheduling",
            "com.library.demo.notificacao.controller",
            "com.library.demo.notificacao.model",
            "com.library.demo.notificacao.repository",
            "com.library.demo.notificacao.service",
            "com.library.demo.reserva.config",
            "com.library.demo.reserva.scheduling",
            "com.library.demo.shared",
            "com.library.demo.usuario.security");

    @Test
    void naoDeveExistirClasseNosPacotesLegados() throws IOException {
        List<String> violacoes = new ArrayList<>();

        for (Path arquivo : arquivosJava()) {
            String conteudo = Files.readString(arquivo, StandardCharsets.UTF_8);

            for (String pacote : PACOTES_LEGADOS) {
                if (declaraPacoteLegado(conteudo, pacote)) {
                    violacoes.add(relativo(arquivo) + " -> package " + pacote);
                }
            }
        }

        assertTrue(
                violacoes.isEmpty(),
                () -> "Classes ainda declaradas em packages legados:\n"
                        + String.join("\n", violacoes));
    }

    @Test
    void codigoNaoDeveImportarPacotesLegados() throws IOException {
        List<String> violacoes = new ArrayList<>();

        for (Path arquivo : arquivosJava()) {
            String conteudo = Files.readString(arquivo, StandardCharsets.UTF_8);

            for (String pacote : PACOTES_LEGADOS) {
                if (importaPacoteLegado(conteudo, pacote)) {
                    violacoes.add(relativo(arquivo) + " -> import " + pacote);
                }
            }
        }

        assertTrue(
                violacoes.isEmpty(),
                () -> "Imports para packages legados encontrados:\n"
                        + String.join("\n", violacoes));
    }

    @Test
    void caminhoFisicoDeveCombinarComPackageDeclarado() throws IOException {
        List<String> violacoes = new ArrayList<>();

        for (Path arquivo : arquivosJava()) {
            String conteudo = Files.readString(arquivo, StandardCharsets.UTF_8);
            String pacote = extrairPackage(conteudo);

            if (pacote == null) {
                violacoes.add(relativo(arquivo) + " -> sem declaração package");
                continue;
            }

            Path relativoAoJava = JAVA_PRINCIPAL.relativize(arquivo);
            Path diretorioEsperado = Path.of(
                    pacote.replace('.', java.io.File.separatorChar));

            Path diretorioReal = relativoAoJava.getParent();

            if (diretorioReal == null || !diretorioReal.equals(diretorioEsperado)) {
                violacoes.add(
                        relativo(arquivo)
                                + " -> package declarado: " + pacote
                                + " | diretório esperado: "
                                + JAVA_PRINCIPAL.resolve(diretorioEsperado));
            }
        }

        assertTrue(
                violacoes.isEmpty(),
                () -> "Package e caminho físico não correspondem:\n"
                        + String.join("\n", violacoes));
    }

    @Test
    void modelosERepositoriosNaoDevemDependerDeCamadasSuperiores()
            throws IOException {

        List<String> violacoes = new ArrayList<>();

        for (Path arquivo : arquivosJava()) {
            String conteudo = Files.readString(arquivo, StandardCharsets.UTF_8);
            String pacote = extrairPackage(conteudo);

            if (!pertenceACamadaBase(pacote)) {
                continue;
            }

            conteudo.lines()
                    .map(linha -> linha.trim())
                    .filter(PackageArchitectureTest::importaCamadaSuperior)
                    .forEach(importacao -> violacoes.add(
                            relativo(arquivo) + " -> " + importacao));
        }

        assertTrue(
                violacoes.isEmpty(),
                () -> "Modelos ou repositórios dependem de camadas superiores:\n"
                        + String.join("\n", violacoes));
    }

    private static boolean declaraPacoteLegado(String conteudo, String pacote) {
        return conteudo.lines()
                .map(linha -> linha.trim())
                .anyMatch(linha -> linha.equals("package " + pacote + ";")
                        || linha.startsWith("package " + pacote + "."));
    }

    private static boolean importaPacoteLegado(String conteudo, String pacote) {
        return conteudo.lines()
                .map(linha -> linha.trim())
                .anyMatch(linha -> linha.startsWith("import " + pacote + ".")
                        || linha.startsWith("import static " + pacote + "."));
    }

    private static String extrairPackage(String conteudo) {
        return conteudo.lines()
                .map(linha -> linha.trim())
                .filter(linha -> linha.startsWith("package ") && linha.endsWith(";"))
                .map(linha -> linha.substring(
                        "package ".length(),
                        linha.length() - 1).trim())
                .findFirst()
                .orElse(null);
    }

    private static boolean pertenceACamadaBase(String pacote) {
        if (pacote == null) {
            return false;
        }

        return possuiSegmento(pacote, "model")
                || possuiSegmento(pacote, "modelo")
                || possuiSegmento(pacote, "repository")
                || possuiSegmento(pacote, "repositorio");
    }

    private static boolean importaCamadaSuperior(String linha) {
        if (!linha.startsWith("import com.library.demo.")
                && !linha.startsWith("import static com.library.demo.")) {
            return false;
        }

        return possuiSegmento(linha, "controller")
                || possuiSegmento(linha, "controlador")
                || possuiSegmento(linha, "service")
                || possuiSegmento(linha, "servico")
                || possuiSegmento(linha, "web");
    }

    private static boolean possuiSegmento(String valor, String segmento) {
        return valor.contains("." + segmento + ".")
                || valor.endsWith("." + segmento)
                || valor.endsWith("." + segmento + ";");
    }

    private static List<Path> arquivosJava() throws IOException {
        if (!Files.isDirectory(JAVA_PRINCIPAL)) {
            fail("Diretório de produção não encontrado: " + JAVA_PRINCIPAL);
        }

        try (Stream<Path> stream = Files.walk(JAVA_PRINCIPAL)) {
            return stream
                    .filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().endsWith(".java"))
                    .sorted()
                    .toList();
        }
    }

    private static String relativo(Path path) {
        return Path.of("")
                .toAbsolutePath()
                .normalize()
                .relativize(path.toAbsolutePath().normalize())
                .toString();
    }
}
