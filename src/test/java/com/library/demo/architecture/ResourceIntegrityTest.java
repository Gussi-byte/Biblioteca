package com.library.demo.architecture;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;
import org.junit.jupiter.api.Test;

/**
 * Valida a integridade física dos recursos, sem testar sua implementação
 * interna.
 */
class ResourceIntegrityTest {

        private static final Path RESOURCES = Path.of("src", "main", "resources");
        private static final Path TEMPLATES = RESOURCES.resolve("templates");
        private static final Path STATIC = RESOURCES.resolve("static");
        private static final Path MIGRATIONS = RESOURCES.resolve("db/migration");
        private static final Path MIGRATIONS_POSTGRESQL = RESOURCES.resolve("db/migration-postgresql");
        private static final Path MIGRATIONS_H2 = Path.of(
                        "src", "test", "resources", "db", "migration-h2");

        private static final Pattern RECURSO_THYMELEAF = Pattern.compile(
                        "@\\{/(css|js|img|images|assets)/([^}'\"?#]+)");

        private static final Pattern IMPORT_JAVASCRIPT = Pattern.compile(
                        "(?s)import\\s+(?:[^;]*?\\s+from\\s+)?[\"'](\\.{1,2}/[^\"']+)[\"']");

        private static final Pattern VERSAO_MIGRATION = Pattern.compile(
                        "^V(\\d+)__.+\\.sql$");

        @Test
        void recursosDeTextoDevemSerUtf8ENaoVazios() throws IOException {
                List<String> invalidos = new ArrayList<>();

                for (Path raiz : List.of(TEMPLATES, STATIC.resolve("css"), STATIC.resolve("js"))) {
                        for (Path arquivo : arquivosDeTexto(raiz)) {
                                String conteudo = Files.readString(arquivo, StandardCharsets.UTF_8);
                                if (conteudo.isBlank()) {
                                        invalidos.add(relativo(arquivo) + " está vazio");
                                }
                        }
                }

                assertTrue(
                                invalidos.isEmpty(),
                                () -> "Recursos de texto inválidos:\n" + String.join("\n", invalidos));
        }

        @Test
        void recursosLocaisReferenciadosNosTemplatesDevemExistir() throws IOException {
                Path raizEstatica = STATIC.toAbsolutePath().normalize();
                List<String> ausentes = new ArrayList<>();

                for (Path template : arquivosComExtensao(TEMPLATES, ".html")) {
                        Matcher matcher = RECURSO_THYMELEAF.matcher(
                                        Files.readString(template, StandardCharsets.UTF_8));

                        while (matcher.find()) {
                                String caminho = matcher.group(1) + "/" + matcher.group(2);
                                Path recurso = STATIC.resolve(caminho).toAbsolutePath().normalize();

                                if (!recurso.startsWith(raizEstatica) || !Files.isRegularFile(recurso)) {
                                        ausentes.add(relativo(template) + " -> /" + caminho);
                                }
                        }
                }

                assertTrue(
                                ausentes.isEmpty(),
                                () -> "Recursos locais referenciados mas não encontrados:\n"
                                                + String.join("\n", ausentes));
        }

        @Test
        void importsJavascriptRelativosDevemExistirEDependerDaRaizJavascript()
                        throws IOException {

                Path raizJavascript = STATIC.resolve("js").toAbsolutePath().normalize();
                List<String> invalidos = new ArrayList<>();

                for (Path arquivo : arquivosComExtensao(STATIC.resolve("js"), ".js")) {
                        Matcher matcher = IMPORT_JAVASCRIPT.matcher(
                                        Files.readString(arquivo, StandardCharsets.UTF_8));

                        while (matcher.find()) {
                                String referencia = matcher.group(1);
                                Path importado = arquivo.getParent()
                                                .resolve(referencia)
                                                .toAbsolutePath()
                                                .normalize();

                                if (!importado.startsWith(raizJavascript)
                                                || !Files.isRegularFile(importado)) {
                                        invalidos.add(relativo(arquivo) + " -> " + referencia);
                                }
                        }
                }

                assertTrue(
                                invalidos.isEmpty(),
                                () -> "Imports JavaScript relativos inválidos:\n"
                                                + String.join("\n", invalidos));
        }

        @Test
        void paginasDevemIncluirCarregamentoGlobal() throws IOException {
                List<String> ausentes = new ArrayList<>();

                try (Stream<Path> stream = Files.list(TEMPLATES)) {
                        for (Path template : stream
                                        .filter(Files::isRegularFile)
                                        .filter(path -> path.getFileName().toString().endsWith(".html"))
                                        .sorted()
                                        .toList()) {
                                String conteudo = Files.readString(template, StandardCharsets.UTF_8);
                                if (!conteudo.contains("fragments/loading :: pageLoader")) {
                                        ausentes.add(relativo(template));
                                }
                        }
                }

                assertTrue(
                                ausentes.isEmpty(),
                                () -> "Páginas sem o carregamento global:\n"
                                                + String.join("\n", ausentes));
        }

        @Test
        void variantesDeMigrationDevemSerExplicitasECorrespondentes()
                        throws IOException {

                List<String> compartilhadas = nomesSql(MIGRATIONS);
                List<String> postgresql = nomesSql(MIGRATIONS_POSTGRESQL);
                List<String> h2 = nomesSql(MIGRATIONS_H2);

                assertTrue(
                                postgresql.equals(h2),
                                () -> "Variantes PostgreSQL e H2 divergentes: PostgreSQL="
                                                + postgresql + ", H2=" + h2);
                assertTrue(
                                compartilhadas.stream().noneMatch(postgresql::contains),
                                () -> "Uma migration não pode existir simultaneamente na pasta "
                                                + "compartilhada e nas pastas específicas: " + postgresql);

                String propriedades = Files.readString(
                                RESOURCES.resolve("application.properties"),
                                StandardCharsets.UTF_8);
                assertTrue(
                                propriedades.contains(
                                                "spring.flyway.locations=classpath:db/migration,"
                                                                + "classpath:db/migration-{vendor}"),
                                "A configuração deve carregar migrations comuns e do banco atual");
        }

        @Test
        void deployDeveEsperarAUltimaMigrationDisponivel() throws IOException {
                int ultimaVersao = Stream.concat(
                                nomesSql(MIGRATIONS).stream(),
                                nomesSql(MIGRATIONS_POSTGRESQL).stream())
                                .map(VERSAO_MIGRATION::matcher)
                                .filter(matcher -> matcher.matches())
                                .mapToInt(matcher -> Integer.parseInt(matcher.group(1)))
                                .max()
                                .orElseThrow(() -> new IllegalStateException(
                                                "Nenhuma migration versionada foi encontrada"));

                String workflow = Files.readString(
                                Path.of(".github", "workflows", "deploy.yml"),
                                StandardCharsets.UTF_8);

                assertTrue(
                                workflow.contains("EXPECTED_FLYWAY_VERSION: \"" + ultimaVersao + "\""),
                                () -> "O deploy deve esperar Flyway V" + ultimaVersao);
        }

        @Test
        void buildDockerDeveDisponibilizarImagensAoCompiladorCss() throws IOException {
                String dockerfile = Files.readString(
                                Path.of("Dockerfile"), StandardCharsets.UTF_8);
                String origemImagens = "src/main/resources/static/img/";
                List<String> imagensDisponiveis = new ArrayList<>();
                for (String linha : dockerfile.lines().toList()) {
                        String copia = linha.strip();
                        if (copia.startsWith("COPY ")) copia = copia.substring(5);
                        if (copia.startsWith(origemImagens)) {
                                imagensDisponiveis.add(copia.split(" ")[0].substring(origemImagens.length()));
                        }
                }

                // Confere as URLs reais dos bundles: reduzir o COPY não pode quebrar imagens.
                Pattern urlLocal = Pattern.compile("""
                                url[(][ ]*["']?((?:[.][.]?/|/)[^ )"'?#]+)
                                """.strip());
                int referencias = 0;
                for (Path css : arquivosComExtensao(STATIC.resolve("css/bundles"), ".css")) {
                        Matcher urls = urlLocal.matcher(Files.readString(css, StandardCharsets.UTF_8));
                        while (urls.find()) {
                                String url = urls.group(1);
                                Path recurso = (url.startsWith("/")
                                                ? STATIC.resolve(url.substring(1))
                                                : css.getParent().resolve(url)).normalize();
                                assertTrue(recurso.startsWith(STATIC.resolve("img")),
                                                () -> "Revisar o COPY Docker para o recurso CSS: " + url);
                                String nome = STATIC.resolve("img").relativize(recurso)
                                                .toString().replace(java.io.File.separatorChar, '/');
                                assertTrue(Files.isRegularFile(recurso) && imagensDisponiveis.contains(nome),
                                                () -> "Recurso CSS indisponível no estágio frontend: " + url);
                                referencias++;
                        }
                }
                assertTrue(referencias > 0, "Compilar os bundles antes de validar os recursos do Docker");
        }

        @Test
        void deployDeveValidarRememberMeAntesDeOperarOServidor() throws IOException {
                String script = Files.readString(
                                Path.of("scripts", "deploy", "implantar.sh"),
                                StandardCharsets.UTF_8);
                String validacao = "if [ \"${#REMEMBER_ME_KEY}\" -lt 32 ]; then";

                assertTrue(
                                script.contains(validacao),
                                "O deploy deve rejeitar uma REMEMBER_ME_KEY curta");
                assertTrue(
                                script.indexOf(validacao) < script.indexOf("docker compose"),
                                "A chave deve ser validada antes de operar banco e containers");
        }

        private static List<Path> arquivosDeTexto(Path raiz) throws IOException {
                return arquivos(raiz).stream()
                                .filter(path -> {
                                        String nome = path.getFileName().toString();
                                        return nome.endsWith(".html")
                                                        || nome.endsWith(".css")
                                                        || nome.endsWith(".js");
                                })
                                .toList();
        }

        private static List<Path> arquivosComExtensao(Path raiz, String extensao)
                        throws IOException {
                return arquivos(raiz).stream()
                                .filter(path -> path.getFileName().toString().endsWith(extensao))
                                .toList();
        }

        private static List<String> nomesSql(Path raiz) throws IOException {
                return arquivosComExtensao(raiz, ".sql").stream()
                                .map(path -> path.getFileName().toString())
                                .sorted()
                                .toList();
        }

        private static List<Path> arquivos(Path raiz) throws IOException {
                if (!Files.isDirectory(raiz)) {
                        fail("Diretório esperado não encontrado: " + raiz);
                }

                try (Stream<Path> stream = Files.walk(raiz)) {
                        return stream.filter(Files::isRegularFile).sorted().toList();
                }
        }

        private static String relativo(Path path) {
                return Path.of("").toAbsolutePath()
                                .normalize()
                                .relativize(path.toAbsolutePath().normalize())
                                .toString();
        }
}
