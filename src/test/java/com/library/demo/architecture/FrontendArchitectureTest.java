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

/** Protege fronteiras arquiteturais do frontend sem fixar textos ou marcação visual. */
class FrontendArchitectureTest {

    private static final Path RESOURCES = Path.of("src", "main", "resources");
    private static final Path TEMPLATES = RESOURCES.resolve("templates");
    private static final Path JAVASCRIPT = RESOURCES.resolve("static", "js");

    private static final Pattern HANDLER_INLINE = Pattern.compile(
            "(?i)\\son(?:click|change|input|submit|keydown|keyup|load)\\s*=");

    private static final Pattern PUBLICACAO_GLOBAL = Pattern.compile(
            "\\b(?:window|globalThis)\\.(?!location\\b)[A-Za-z_$][\\w$]*\\s*=");

    private static final Pattern IMPORT_JAVASCRIPT = Pattern.compile(
            "(?s)import\\s+(?:[^;]*?\\s+from\\s+)?[\"'](\\.{1,2}/[^\"']+)[\"']");

    private static final List<String> MODULOS_CSS_USUARIOS = List.of(
            "css/pages/usuarios/foundation.css",
            "css/pages/usuarios/metrics.css",
            "css/pages/usuarios/directory.css",
            "css/pages/usuarios/message-dialog.css",
            "css/pages/usuarios/motion.css",
            "css/pages/usuarios/responsive.css");

    private static final List<String> MODULOS_CSS_EMPRESTIMOS = List.of(
            "css/pages/emprestimos/foundation.css",
            "css/pages/emprestimos/controls.css",
            "css/pages/emprestimos/metrics.css",
            "css/pages/emprestimos/filters.css",
            "css/pages/emprestimos/table.css",
            "css/pages/emprestimos/dialog-shell.css",
            "css/pages/emprestimos/loan-form.css",
            "css/pages/emprestimos/responsive.css",
            "css/pages/emprestimos/empty-state.css");

    private static final List<String> MODULOS_CSS_RESERVAS_EMPRESTIMOS = List.of(
            "css/pages/emprestimos/reservation-requests.css",
            "css/pages/emprestimos/tabs-refresh.css",
            "css/pages/emprestimos/requests-responsive.css",
            "css/pages/emprestimos/renewal-requests.css");

    @Test
    void templatesNaoDevemDeclararHandlersJavascriptInline() throws IOException {
        List<String> violacoes = new ArrayList<>();

        for (Path template : arquivosComExtensao(TEMPLATES, ".html")) {
            String conteudo = Files.readString(template, StandardCharsets.UTF_8);
            if (HANDLER_INLINE.matcher(conteudo).find()) {
                violacoes.add(relativo(template));
            }
        }

        assertTrue(
                violacoes.isEmpty(),
                () -> "Templates com handlers JavaScript inline:\n"
                        + String.join("\n", violacoes));
    }

    @Test
    void modulosNaoDevemPublicarApisInternasNoEscopoGlobal() throws IOException {
        List<String> violacoes = new ArrayList<>();

        for (Path arquivo : arquivosComExtensao(JAVASCRIPT, ".js")) {
            String conteudo = Files.readString(arquivo, StandardCharsets.UTF_8);
            if (PUBLICACAO_GLOBAL.matcher(conteudo).find()) {
                violacoes.add(relativo(arquivo));
            }
        }

        assertTrue(
                violacoes.isEmpty(),
                () -> "Módulos que publicam APIs no escopo global:\n"
                        + String.join("\n", violacoes));
    }

    @Test
    void modulosCompartilhadosNaoDevemDependerDeDominios() throws IOException {
        Path compartilhado = JAVASCRIPT.resolve("compartilhado").toAbsolutePath().normalize();
        List<String> violacoes = new ArrayList<>();

        for (Path arquivo : arquivosComExtensao(compartilhado, ".js")) {
            Matcher matcher = IMPORT_JAVASCRIPT.matcher(
                    Files.readString(arquivo, StandardCharsets.UTF_8));

            while (matcher.find()) {
                Path importado = arquivo.getParent()
                        .resolve(matcher.group(1))
                        .toAbsolutePath()
                        .normalize();
                if (!importado.startsWith(compartilhado)) {
                    violacoes.add(relativo(arquivo) + " -> " + matcher.group(1));
                }
            }
        }

        assertTrue(
                violacoes.isEmpty(),
                () -> "Módulos compartilhados dependem de módulos de domínio:\n"
                        + String.join("\n", violacoes));
    }

    @Test
    void paginaUsuariosDeveCarregarModulosCssNaOrdemArquitetural()
            throws IOException {

        Path template = TEMPLATES.resolve("usuarios.html");
        String conteudo = Files.readString(template, StandardCharsets.UTF_8);
        int posicaoAnterior = -1;

        for (String modulo : MODULOS_CSS_USUARIOS) {
            String referencia = "@{/" + modulo + "}";
            int posicaoAtual = conteudo.indexOf(referencia);

            assertTrue(
                    posicaoAtual > posicaoAnterior,
                    () -> "Modulo CSS ausente ou fora de ordem em "
                            + relativo(template) + ": " + referencia);
            posicaoAnterior = posicaoAtual;
        }

        assertTrue(
                !conteudo.contains("@{/css/usuarios.css}"),
                "A pagina de usuarios nao deve voltar ao CSS monolitico.");
    }

    @Test
    void paginaEmprestimosDeveCarregarModulosCssNaOrdemArquitetural()
            throws IOException {

        Path template = TEMPLATES.resolve("emprestimos.html");
        String conteudo = Files.readString(template, StandardCharsets.UTF_8);
        int posicaoAnterior = -1;

        for (String modulo : MODULOS_CSS_EMPRESTIMOS) {
            String referencia = "@{/" + modulo + "}";
            int posicaoAtual = conteudo.indexOf(referencia);

            assertTrue(
                    posicaoAtual > posicaoAnterior,
                    () -> "Modulo CSS ausente ou fora de ordem em "
                            + relativo(template) + ": " + referencia);
            posicaoAnterior = posicaoAtual;
        }

        for (String modulo : MODULOS_CSS_RESERVAS_EMPRESTIMOS) {
            String referencia = "@{/" + modulo + "}";
            int posicaoAtual = conteudo.indexOf(referencia);

            assertTrue(
                    posicaoAtual > posicaoAnterior,
                    () -> "Modulo CSS de reservas ausente ou fora de ordem em "
                            + relativo(template) + ": " + referencia);
            posicaoAnterior = posicaoAtual;
        }

        assertTrue(
                !conteudo.contains("@{/css/emprestimos.css}"),
                "A pagina de emprestimos nao deve voltar ao CSS monolitico.");
        assertTrue(
                !conteudo.contains("@{/css/emprestimos-reservas.css}"),
                "A pagina de emprestimos nao deve voltar ao complemento monolitico.");
    }

    private static List<Path> arquivosComExtensao(Path raiz, String extensao)
            throws IOException {
        if (!Files.isDirectory(raiz)) {
            fail("Diretório esperado não encontrado: " + raiz);
        }

        try (Stream<Path> stream = Files.walk(raiz)) {
            return stream
                    .filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().endsWith(extensao))
                    .sorted()
                    .toList();
        }
    }

    private static String relativo(Path path) {
        return Path.of("").toAbsolutePath()
                .normalize()
                .relativize(path.toAbsolutePath().normalize())
                .toString();
    }
}
