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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.fail;
import org.junit.jupiter.api.Test;

class ResourceIntegrityTest {

    private static final Path RESOURCES = Path.of("src", "main", "resources");
    private static final Path TEMPLATES = RESOURCES.resolve("templates");
    private static final Path STATIC = RESOURCES.resolve("static");

    private static final List<String> REFERENCIAS_LEGADAS = List.of(
            "com.library.demo.model.",
            "com.library.demo.service.",
            "com.library.demo.repository.",
            "com.library.demo.controller.",
            "com.library.demo.dto.",
            "com.library.demo.security.");

    private static final Pattern RECURSO_THYMELEAF = Pattern.compile(
            "@\\{/(css|js|img|images|assets)/([^}'\"?#]+)");

    @Test
    void templatesNaoDevemReferenciarPacotesLegados() throws IOException {
        List<String> violacoes = new ArrayList<>();

        for (Path arquivo : arquivosComExtensao(TEMPLATES, ".html")) {
            String conteudo = Files.readString(arquivo, StandardCharsets.UTF_8);

            for (String referencia : REFERENCIAS_LEGADAS) {
                if (conteudo.contains(referencia)) {
                    violacoes.add(relativo(arquivo) + " -> " + referencia);
                }
            }
        }

        assertTrue(
                violacoes.isEmpty(),
                () -> "Referências Java antigas encontradas nos templates:\n"
                        + String.join("\n", violacoes));
    }

    @Test
    void javascriptDeveSerTextoLegivelENaoBinario() throws IOException {
        List<String> violacoes = new ArrayList<>();

        for (Path arquivo : arquivosComExtensao(STATIC.resolve("js"), ".js")) {
            byte[] bytes = Files.readAllBytes(arquivo);

            if (bytes.length == 0) {
                violacoes.add(relativo(arquivo) + " está vazio");
                continue;
            }

            int suspeitos = 0;
            boolean possuiNul = false;

            for (byte b : bytes) {
                int valor = b & 0xFF;

                if (valor == 0) {
                    possuiNul = true;
                }

                boolean permitido = valor == 9 || valor == 10 || valor == 13 ||
                        (valor >= 32 && valor <= 126) ||
                        valor >= 128;

                if (!permitido) {
                    suspeitos++;
                }
            }

            double proporcaoSuspeita = (double) suspeitos / bytes.length;

            if (possuiNul || proporcaoSuspeita > 0.01) {
                violacoes.add(relativo(arquivo)
                        + " parece conter dados binários/corrompidos");
            }
        }

        assertTrue(
                violacoes.isEmpty(),
                () -> "Arquivos JavaScript suspeitos:\n"
                        + String.join("\n", violacoes));
    }

    @Test
    void recursosLocaisReferenciadosNosTemplatesDevemExistir() throws IOException {
        List<String> ausentes = new ArrayList<>();

        for (Path template : arquivosComExtensao(TEMPLATES, ".html")) {
            String conteudo = Files.readString(template, StandardCharsets.UTF_8);
            Matcher matcher = RECURSO_THYMELEAF.matcher(conteudo);

            while (matcher.find()) {
                String pasta = matcher.group(1);
                String restante = matcher.group(2);
                Path recurso = STATIC.resolve(pasta).resolve(restante).normalize();

                if (!Files.exists(recurso)) {
                    ausentes.add(relativo(template) + " -> /"
                            + pasta + "/" + restante);
                }
            }
        }

        assertTrue(
                ausentes.isEmpty(),
                () -> "Recursos estáticos referenciados mas não encontrados:\n"
                        + String.join("\n", ausentes));
    }

    @Test
    void recursosEssenciaisDaEstanteDevemExistir() {
        verificarExiste(STATIC.resolve("js/estante.js"));
        verificarExiste(STATIC.resolve("css/estante.css"));
        verificarExiste(STATIC.resolve("img/vazio.gif"));
        verificarExiste(TEMPLATES.resolve("estante.html"));
    }

    @Test
    void preferenciasDevemSerRenderizadasSomenteParaAdministradores() throws IOException {
        String sidebar = Files.readString(
                TEMPLATES.resolve("fragments/sidebar.html"), StandardCharsets.UTF_8);
        String modal = Files.readString(
                TEMPLATES.resolve("fragments/preferences.html"), StandardCharsets.UTF_8);

        assertTrue(sidebar.contains("sec:authorize=\"hasRole('ADMINISTRADOR')\""));
        assertTrue(sidebar.contains("fragments/preferences :: preferencesModal"));
        assertTrue(modal.contains("sec:authorize=\"hasRole('ADMINISTRADOR')\""));
        assertFalse(modal.contains("hasRole('BIBLIOTECARIO')"));
    }

    @Test
    void paginasDevemCarregarTemaGlobalRenderizadoPeloServidor() throws IOException {
        List<String> paginas = List.of(
                "acervo.html",
                "cadastro.html",
                "emprestimos.html",
                "estante.html",
                "index.html",
                "login.html",
                "perfil.html",
                "repositorio.html");

        for (String pagina : paginas) {
            String conteudo = Files.readString(
                    TEMPLATES.resolve(pagina), StandardCharsets.UTF_8);

            assertTrue(
                    conteudo.contains("data-theme=${configuracaoVisual.tema}"),
                    () -> pagina + " não recebe o tema do servidor");
            assertTrue(
                    conteudo.contains("@{/css/components/theme.css}"),
                    () -> pagina + " não carrega os tokens globais");
        }
    }

    @Test
    void modalDePreferenciasDeveSalvarTemaPelaApi() throws IOException {
        String javascript = Files.readString(
                STATIC.resolve("js/components/preferences.js"), StandardCharsets.UTF_8);

        assertTrue(javascript.contains("/api/preferencias/tema"));
        assertTrue(javascript.contains("window.csrfFetch"));
        assertTrue(javascript.contains("document.documentElement.dataset.theme"));
    }

    @Test
    void acervoNaoDeveInserirDadosDoBancoSemEscapeNoHtml() throws IOException {
        String javascript = Files.readString(
                STATIC.resolve("js/acervo.js"), StandardCharsets.UTF_8);

        assertTrue(javascript.contains("function escaparHtml"));
        assertFalse(javascript.contains("${obra.titulo}"));
        assertFalse(javascript.contains("${obra.autor}"));
        assertFalse(javascript.contains("${obra.descricao}"));
        assertFalse(javascript.contains("<span>${categoria}</span>"));
    }

    private static List<Path> arquivosComExtensao(Path raiz, String extensao)
            throws IOException {

        if (!Files.exists(raiz)) {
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

    private static void verificarExiste(Path arquivo) {
        assertTrue(
                Files.isRegularFile(arquivo),
                () -> "Recurso essencial ausente: " + relativo(arquivo));
    }

    private static String relativo(Path path) {
        return Path.of("").toAbsolutePath()
                .normalize()
                .relativize(path.toAbsolutePath().normalize())
                .toString();
    }
}
