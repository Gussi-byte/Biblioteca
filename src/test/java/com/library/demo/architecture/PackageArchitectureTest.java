package com.library.demo.architecture;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;
import org.junit.jupiter.api.Test;

/** Valida invariantes duráveis da organização do código Java. */
class PackageArchitectureTest {

        private static final Path JAVA_PRINCIPAL = Path.of("src", "main", "java");

        private static final Pattern TIPO_PUBLICO = Pattern.compile(
                        "(?m)^public\\s+(?:(?:final|sealed|abstract)\\s+)?"
                                        + "(?:class|record|interface|enum|@interface)\\s+(\\w+)");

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
                        "com.library.demo.biblioteca.excecao",
                        "com.library.demo.biblioteca.model",
                        "com.library.demo.biblioteca.repository",
                        "com.library.demo.biblioteca.servico",
                        "com.library.demo.catalogo.web.dto",
                        "com.library.demo.compartilhado.web.dto",
                        "com.library.demo.emprestimo.controller",
                        "com.library.demo.emprestimo.dto",
                        "com.library.demo.emprestimo.model",
                        "com.library.demo.emprestimo.repository",
                        "com.library.demo.emprestimo.service",
                        "com.library.demo.notificacao.controlador",
                        "com.library.demo.notificacao.dto",
                        "com.library.demo.notificacao.modelo",
                        "com.library.demo.notificacao.repositorio",
                        "com.library.demo.notificacao.servico",
                        "com.library.demo.preferencia.controller",
                        "com.library.demo.preferencia.dto",
                        "com.library.demo.preferencia.model",
                        "com.library.demo.preferencia.repository",
                        "com.library.demo.preferencia.service",
                        "com.library.demo.reserva.config",
                        "com.library.demo.reserva.scheduling",
                        "com.library.demo.reserva.controller",
                        "com.library.demo.reserva.dto",
                        "com.library.demo.reserva.mapper",
                        "com.library.demo.reserva.model",
                        "com.library.demo.reserva.repository",
                        "com.library.demo.reserva.service",
                        "com.library.demo.shared",
                        "com.library.demo.usuario.controller",
                        "com.library.demo.usuario.dto",
                        "com.library.demo.usuario.model",
                        "com.library.demo.usuario.repository",
                        "com.library.demo.usuario.security",
                        "com.library.demo.usuario.service");

        private static final List<String> PACOTES_ACERVO_ANTIGOS = List.of(
                        "com.library.demo.acervo.controller",
                        "com.library.demo.acervo.dto",
                        "com.library.demo.acervo.model",
                        "com.library.demo.acervo.repository",
                        "com.library.demo.acervo.service",
                        "com.library.demo.acervo.web.dto",
                        "com.library.demo.acervo.compatibilidade.persistencia");

        private static final Map<String, Set<String>> PACOTES_POR_MODULO = Map.ofEntries(
                        Map.entry("engajamento", Set.of(
                                        "com.library.demo.engajamento",
                                        "com.library.demo.engajamento.dominio",
                                        "com.library.demo.engajamento.aplicacao",
                                        "com.library.demo.engajamento.persistencia",
                                        "com.library.demo.engajamento.web",
                                        "com.library.demo.engajamento.configuracao")),
                        Map.entry("suporte", Set.of(
                                        "com.library.demo.suporte",
                                        "com.library.demo.suporte.aplicacao",
                                        "com.library.demo.suporte.aplicacao.dto",
                                        "com.library.demo.suporte.configuracao",
                                        "com.library.demo.suporte.infraestrutura",
                                        "com.library.demo.suporte.web")),
                        Map.entry("acervo", Set.of(
                                        "com.library.demo.acervo",
                                        "com.library.demo.acervo.aplicacao",
                                        "com.library.demo.acervo.aplicacao.dto",
                                        "com.library.demo.acervo.aplicacao.dto.edicao",
                                        "com.library.demo.acervo.aplicacao.dto.exemplar",
                                        "com.library.demo.acervo.aplicacao.dto.item",
                                        "com.library.demo.acervo.aplicacao.dto.registro",
                                        "com.library.demo.acervo.capa",
                                        "com.library.demo.acervo.compatibilidade",
                                        "com.library.demo.acervo.dominio",
                                        "com.library.demo.acervo.persistencia",
                                        "com.library.demo.acervo.web",
                                        "com.library.demo.acervo.web.controller")),
                        Map.entry("biblioteca", Set.of(
                                        "com.library.demo.biblioteca",
                                        "com.library.demo.biblioteca.aplicacao",
                                        "com.library.demo.biblioteca.aplicacao.dto",
                                        "com.library.demo.biblioteca.configuracao",
                                        "com.library.demo.biblioteca.dominio",
                                        "com.library.demo.biblioteca.persistencia",
                                        "com.library.demo.biblioteca.infraestrutura",
                                        "com.library.demo.biblioteca.web",
                                        "com.library.demo.biblioteca.web.controller",
                                        "com.library.demo.biblioteca.web.sessao")),
                        Map.entry("catalogo", Set.of(
                                        "com.library.demo.catalogo",
                                        "com.library.demo.catalogo.aplicacao",
                                        "com.library.demo.catalogo.aplicacao.dto",
                                        "com.library.demo.catalogo.aplicacao.dto.edicao",
                                        "com.library.demo.catalogo.aplicacao.dto.externo",
                                        "com.library.demo.catalogo.aplicacao.dto.obra",
                                        "com.library.demo.catalogo.dominio",
                                        "com.library.demo.catalogo.infraestrutura.catalogoexterno.openlibrary",
                                        "com.library.demo.catalogo.persistencia",
                                        "com.library.demo.catalogo.web",
                                        "com.library.demo.catalogo.web.controller")),
                        Map.entry("compartilhado", Set.of(
                                        "com.library.demo.compartilhado",
                                        "com.library.demo.compartilhado.excecao",
                                        "com.library.demo.compartilhado.imagem",
                                        "com.library.demo.compartilhado.web")),
                        Map.entry("configuracao", Set.of(
                                        "com.library.demo.configuracao")),
                        Map.entry("emprestimo", Set.of(
                                        "com.library.demo.emprestimo",
                                        "com.library.demo.emprestimo.aplicacao",
                                        "com.library.demo.emprestimo.aplicacao.dto",
                                        "com.library.demo.emprestimo.configuracao",
                                        "com.library.demo.emprestimo.dominio",
                                        "com.library.demo.emprestimo.persistencia",
                                        "com.library.demo.emprestimo.web",
                                        "com.library.demo.emprestimo.web.controller")),
                        Map.entry("integracao", Set.of(
                                        "com.library.demo.integracao",
                                        "com.library.demo.integracao.aplicacao",
                                        "com.library.demo.integracao.dominio",
                                        "com.library.demo.integracao.persistencia")),
                        Map.entry("observabilidade", Set.of(
                                        "com.library.demo.observabilidade.dominio",
                                        "com.library.demo.observabilidade.aplicacao",
                                        "com.library.demo.observabilidade.persistencia",
                                        "com.library.demo.observabilidade.web")),
                        Map.entry("notificacao", Set.of(
                                        "com.library.demo.notificacao",
                                        "com.library.demo.notificacao.agendamento",
                                        "com.library.demo.notificacao.aplicacao",
                                        "com.library.demo.notificacao.aplicacao.dto",
                                        "com.library.demo.notificacao.configuracao",
                                        "com.library.demo.notificacao.dominio",
                                        "com.library.demo.notificacao.persistencia",
                                        "com.library.demo.notificacao.web",
                                        "com.library.demo.notificacao.web.controller")),
                        Map.entry("preferencia", Set.of(
                                        "com.library.demo.preferencia",
                                        "com.library.demo.preferencia.aplicacao",
                                        "com.library.demo.preferencia.aplicacao.dto",
                                        "com.library.demo.preferencia.dominio",
                                        "com.library.demo.preferencia.persistencia",
                                        "com.library.demo.preferencia.web",
                                        "com.library.demo.preferencia.web.controller")),
                        Map.entry("reserva", Set.of(
                                        "com.library.demo.reserva",
                                        "com.library.demo.reserva.agendamento",
                                        "com.library.demo.reserva.aplicacao",
                                        "com.library.demo.reserva.aplicacao.dto",
                                        "com.library.demo.reserva.configuracao",
                                        "com.library.demo.reserva.dominio",
                                        "com.library.demo.reserva.persistencia",
                                        "com.library.demo.reserva.web",
                                        "com.library.demo.reserva.web.controller")),
                        Map.entry("usuario", Set.of(
                                        "com.library.demo.usuario",
                                        "com.library.demo.usuario.aplicacao",
                                        "com.library.demo.usuario.aplicacao.dto",
                                        "com.library.demo.usuario.dominio",
                                        "com.library.demo.usuario.persistencia",
                                        "com.library.demo.usuario.seguranca",
                                        "com.library.demo.usuario.web",
                                        "com.library.demo.usuario.web.controller")));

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

                        for (String pacote : PACOTES_ACERVO_ANTIGOS) {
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

                        for (String pacote : PACOTES_ACERVO_ANTIGOS) {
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
        void catalogoCompartilhadoNaoDeveDependerDoAcervoInstitucional()
                        throws IOException {
                List<String> violacoes = new ArrayList<>();

                for (Path arquivo : arquivosJava()) {
                        String conteudo = Files.readString(arquivo, StandardCharsets.UTF_8);
                        String pacote = extrairPackage(conteudo);
                        if (pacote == null || !pacote.startsWith("com.library.demo.catalogo")) {
                                continue;
                        }

                        conteudo.lines()
                                        .map(linha -> linha.trim())
                                        .filter(linha -> linha.startsWith(
                                                        "import com.library.demo.acervo."))
                                        .forEach(importacao -> violacoes.add(
                                                        relativo(arquivo) + " -> " + importacao));
                }

                assertTrue(
                                violacoes.isEmpty(),
                                () -> "O catálogo compartilhado depende do acervo institucional:\n"
                                                + String.join("\n", violacoes));
        }

        /** Telemetria observa a circulação; a circulação não depende da disponibilidade da telemetria. */
        @Test
        void engajamentoMantemFronteirasDeHttpEPersistencia() throws IOException {
                List<String> violacoes = new ArrayList<>();
                for (Path arquivo : arquivosJava()) {
                        String conteudo = Files.readString(arquivo, StandardCharsets.UTF_8);
                        String pacote = extrairPackage(conteudo);
                        if (pacote == null) continue;
                        boolean httpColeta = pacote.startsWith("com.library.demo.engajamento.web");
                        boolean circulacao = pacote.startsWith("com.library.demo.reserva")
                                        || pacote.startsWith("com.library.demo.emprestimo");
                        if (httpColeta && conteudo.contains("import com.library.demo.engajamento.persistencia.")) {
                                violacoes.add(relativo(arquivo) + " -> HTTP usa persistência diretamente");
                        }
                        if (circulacao && conteudo.contains("import com.library.demo.engajamento.")) {
                                violacoes.add(relativo(arquivo) + " -> circulação depende de telemetria");
                        }
                }
                assertTrue(violacoes.isEmpty(), () -> String.join("\n", violacoes));
        }

        @Test
        void compartilhadoNaoDeveDependerDeModulosDeNegocio()
                        throws IOException {
                Set<String> modulosDeNegocio = Set.of(
                                "observabilidade",
                                "engajamento",
                                "acervo",
                                "biblioteca",
                                "suporte",
                                "catalogo",
                                "emprestimo",
                                "integracao",
                                "notificacao",
                                "preferencia",
                                "reserva",
                                "usuario");
                List<String> violacoes = new ArrayList<>();

                for (Path arquivo : arquivosJava()) {
                        String conteudo = Files.readString(arquivo, StandardCharsets.UTF_8);
                        String pacote = extrairPackage(conteudo);
                        if (pacote == null
                                        || !pacote.startsWith("com.library.demo.compartilhado")) {
                                continue;
                        }

                        conteudo.lines()
                                        .map(linha -> linha.trim())
                                        .filter(linha -> modulosDeNegocio.stream().anyMatch(
                                                        modulo -> linha.startsWith(
                                                                        "import com.library.demo." + modulo + ".")))
                                        .forEach(importacao -> violacoes.add(
                                                        relativo(arquivo) + " -> " + importacao));
                }

                assertTrue(
                                violacoes.isEmpty(),
                                () -> "O pacote compartilhado depende de modulos de negocio:\n"
                                                + String.join("\n", violacoes));
        }

        @Test
        void contratosNovosDevemExplicitarSeuPapel() throws IOException {
                List<String> violacoes = new ArrayList<>();

                for (Path arquivo : arquivosJava()) {
                        String conteudo = Files.readString(arquivo, StandardCharsets.UTF_8);
                        String pacote = extrairPackage(conteudo);
                        boolean contratoNovo = pacote != null
                                        && pacote.startsWith("com.library.demo.")
                                        && possuiSegmento(pacote, "aplicacao")
                                        && possuiSegmento(pacote, "dto");
                        if (contratoNovo
                                        && arquivo.getFileName().toString().endsWith("DTO.java")) {
                                violacoes.add(relativo(arquivo));
                        }
                }

                assertTrue(
                                violacoes.isEmpty(),
                                () -> "Contratos sem papel explícito Request/Response:\n"
                                                + String.join("\n", violacoes));
        }

        @Test
        void modulosDevemUsarSomentePacotesComResponsabilidadeDefinida()
                        throws IOException {
                List<String> violacoes = new ArrayList<>();

                for (Path arquivo : arquivosJava()) {
                        String conteudo = Files.readString(arquivo, StandardCharsets.UTF_8);
                        String pacote = extrairPackage(conteudo);
                        for (var modulo : PACOTES_POR_MODULO.entrySet()) {
                                String prefixo = "com.library.demo." + modulo.getKey();
                                if (pacote != null
                                                && (pacote.equals(prefixo) || pacote.startsWith(prefixo + "."))
                                                && !modulo.getValue().contains(pacote)) {
                                        violacoes.add(relativo(arquivo) + " -> " + pacote);
                                }
                        }
                }

                assertTrue(
                                violacoes.isEmpty(),
                                () -> "Pacotes sem responsabilidade documentada:\n"
                                                + String.join("\n", violacoes));
        }

        @Test
        void aplicacaoNaoDeveDependerDaCamadaWebDoMesmoModulo()
                        throws IOException {
                List<String> violacoes = new ArrayList<>();

                for (Path arquivo : arquivosJava()) {
                        String conteudo = Files.readString(arquivo, StandardCharsets.UTF_8);
                        String pacote = extrairPackage(conteudo);
                        for (String modulo : PACOTES_POR_MODULO.keySet()) {
                                String prefixo = "com.library.demo." + modulo;
                                if (pacote == null || !pacote.startsWith(prefixo + ".aplicacao")) {
                                        continue;
                                }

                                conteudo.lines()
                                                .map(linha -> linha.trim())
                                                .filter(linha -> linha.startsWith("import " + prefixo + ".web."))
                                                .forEach(importacao -> violacoes.add(
                                                                relativo(arquivo) + " -> " + importacao));
                        }
                }

                assertTrue(
                                violacoes.isEmpty(),
                                () -> "A aplicação depende da camada web do mesmo módulo:\n"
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
        void pacotesDevemUsarSomenteLetrasMinusculas() throws IOException {
                List<String> violacoes = new ArrayList<>();

                for (Path arquivo : arquivosJava()) {
                        String pacote = extrairPackage(
                                        Files.readString(arquivo, StandardCharsets.UTF_8));
                        if (pacote != null && !pacote.equals(pacote.toLowerCase(Locale.ROOT))) {
                                violacoes.add(relativo(arquivo) + " -> " + pacote);
                        }
                }

                assertTrue(
                                violacoes.isEmpty(),
                                () -> "Pacotes Java devem usar somente letras minúsculas:\n"
                                                + String.join("\n", violacoes));
        }

        @Test
        void cadaPacoteDeveDescreverSuaResponsabilidade() throws IOException {
                List<String> violacoes;

                try (Stream<Path> stream = Files.walk(JAVA_PRINCIPAL)) {
                        violacoes = stream
                                        .filter(Files::isDirectory)
                                        .filter(PackageArchitectureTest::possuiArquivoJava)
                                        .filter(diretorio -> !Files.isRegularFile(
                                                        diretorio.resolve("package-info.java")))
                                        .map(PackageArchitectureTest::relativo)
                                        .toList();
                }

                assertTrue(
                                violacoes.isEmpty(),
                                () -> "Pacotes sem package-info.java:\n"
                                                + String.join("\n", violacoes));
        }

        @Test
        void arquivoDeveTerNoMaximoUmTipoPublicoComNomeCorrespondente()
                        throws IOException {
                List<String> violacoes = new ArrayList<>();

                for (Path arquivo : arquivosJava()) {
                        if (arquivo.getFileName().toString().equals("package-info.java")) {
                                continue;
                        }

                        String conteudo = Files.readString(arquivo, StandardCharsets.UTF_8);
                        List<String> tipos = TIPO_PUBLICO.matcher(conteudo)
                                        .results()
                                        .map(resultado -> resultado.group(1))
                                        .toList();
                        String nomeEsperado = arquivo.getFileName().toString()
                                        .replaceFirst("\\.java$", "");

                        if (tipos.size() > 1
                                        || (tipos.size() == 1 && !tipos.get(0).equals(nomeEsperado))) {
                                violacoes.add(relativo(arquivo) + " -> tipos públicos: " + tipos);
                        }
                }

                assertTrue(
                                violacoes.isEmpty(),
                                () -> "Cada arquivo deve declarar no máximo um tipo público "
                                                + "principal com o mesmo nome:\n"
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
                                || possuiSegmento(pacote, "dominio")
                                || possuiSegmento(pacote, "repository")
                                || possuiSegmento(pacote, "repositorio")
                                || possuiSegmento(pacote, "persistencia");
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
                                || possuiSegmento(linha, "aplicacao")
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

        private static boolean possuiArquivoJava(Path diretorio) {
                try (Stream<Path> stream = Files.list(diretorio)) {
                        return stream
                                        .filter(Files::isRegularFile)
                                        .anyMatch(path -> path.getFileName().toString().endsWith(".java"));
                } catch (IOException erro) {
                        throw new IllegalStateException(
                                        "Não foi possível inspecionar " + diretorio, erro);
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
