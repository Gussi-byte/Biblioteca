package com.library.demo.architecture;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.fail;
import org.junit.jupiter.api.Test;

/**
 * Protege fronteiras arquiteturais do frontend sem fixar textos ou marcação
 * visual.
 */
class FrontendArchitectureTest {

        private static final Path RESOURCES = Path.of("src", "main", "resources");
        private static final Path TEMPLATES = RESOURCES.resolve("templates");
        private static final Path JAVASCRIPT = RESOURCES.resolve("static", "js");
        private static final Path CSS = RESOURCES.resolve("static", "css");

        private static final String TEMPLATE_PORTAL = "portal/inicio.html";
        private static final String TEMPLATE_LOGIN = "portal/autenticacao/login.html";
        private static final String TEMPLATE_CADASTRO = "portal/autenticacao/cadastro.html";
        private static final String TEMPLATE_INICIO_BIBLIOTECA = "biblioteca/inicio.html";
        private static final String TEMPLATE_CATALOGO = "biblioteca/acervo/catalogo.html";
        private static final String TEMPLATE_ESTANTE = "biblioteca/acervo/estante.html";
        private static final String TEMPLATE_REPOSITORIO = "biblioteca/acervo/administracao/repositorio.html";
        private static final String TEMPLATE_EMPRESTIMOS = "biblioteca/circulacao/emprestimos.html";
        private static final String TEMPLATE_GESTAO_USUARIOS = "biblioteca/usuario/gestao.html";
        private static final String TEMPLATE_PERFIL = "biblioteca/usuario/perfil/pagina.html";

        private static final Pattern HANDLER_INLINE = Pattern.compile(
                        "(?i)\\s(?:th:)?on[a-z]+\\s*=");

        private static final Pattern SCRIPT = Pattern.compile(
                        "(?is)<script\\b([^>]*)>(.*?)</script\\s*>");

        private static final Pattern SCRIPT_LOCAL = Pattern.compile(
                        "(?i)(?<![\\w:-])(?:th:)?src\\s*=\\s*\"(?:@\\{)?/(?!/)");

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

        private static final List<String> MODULOS_CSS_PORTAL = List.of(
                        "css/pages/portal/foundation.css",
                        "css/pages/portal/header.css",
                        "css/pages/portal/banner.css",
                        "css/pages/portal/hero.css",
                        "css/pages/portal/catalog.css",
                        "css/pages/portal/guidance.css",
                        "css/pages/portal/footer.css",
                        "css/pages/portal/responsive.css");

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

        private static final List<String> MODULOS_CSS_REPOSITORIO = List.of(
                        "css/pages/repositorio/foundation.css",
                        "css/pages/repositorio/legacy-sidebar.css",
                        "css/pages/repositorio/layout.css",
                        "css/pages/repositorio/controls.css",
                        "css/pages/repositorio/catalog.css",
                        "css/pages/repositorio/dialog-shell.css",
                        "css/pages/repositorio/work-form.css",
                        "css/pages/repositorio/cover-editor.css",
                        "css/pages/repositorio/categories.css",
                        "css/pages/repositorio/responsive.css");

        private static final List<String> MODULOS_CSS_ACERVO = List.of(
                        "css/pages/acervo/foundation.css",
                        "css/pages/acervo/header-search.css",
                        "css/pages/acervo/results.css",
                        "css/pages/acervo/filters.css",
                        "css/pages/acervo/books.css",
                        "css/pages/acervo/pagination-empty.css",
                        "css/pages/acervo/responsive.css",
                        "css/pages/acervo/card-actions-responsive.css",
                        "css/pages/acervo/filters-responsive.css",
                        "css/components/reservation-cancel-modal.css",
                        "css/pages/acervo/reservation-actions.css");

        private static final List<String> MODULOS_CSS_ESTANTE = List.of(
                        "css/pages/estante/foundation.css",
                        "css/pages/estante/book-hero.css",
                        "css/pages/estante/metadata.css",
                        "css/pages/estante/availability.css",
                        "css/pages/estante/description-actions.css",
                        "css/pages/estante/recommendations.css",
                        "css/pages/estante/responsive.css");

        private static final List<String> MODULOS_CSS_LOGIN = List.of(
                        "css/components/autenticacao/foundation.css",
                        "css/components/autenticacao/institutional-panel.css",
                        "css/components/autenticacao/back-link.css",
                        "css/components/toast.css",
                        "css/pages/login/form-shell.css",
                        "css/pages/login/form-controls.css",
                        "css/pages/login/responsive.css",
                        "css/components/portal-theme.css",
                        "css/components/portal-theme/auth.css");

        private static final List<String> MODULOS_CSS_CADASTRO = List.of(
                        "css/components/autenticacao/foundation.css",
                        "css/components/autenticacao/institutional-panel.css",
                        "css/components/autenticacao/back-link.css",
                        "css/components/toast.css",
                        "css/pages/cadastro/form-shell.css",
                        "css/pages/cadastro/form-controls.css",
                        "css/pages/cadastro/registration.css",
                        "css/pages/cadastro/responsive.css",
                        "css/components/portal-theme.css",
                        "css/components/portal-theme/auth.css",
                        "css/components/portal/termos-uso.css");

        private static final List<String> MODULOS_CSS_INDEX = List.of(
                        "css/pages/index/foundation.css",
                        "css/pages/index/header.css",
                        "css/pages/index/hero.css",
                        "css/pages/index/sections.css",
                        "css/pages/index/location-footer.css",
                        "css/pages/index/mobile-menu.css",
                        "css/pages/index/responsive.css",
                        "css/pages/index/refinements.css",
                        "css/pages/index/final-responsive.css");

        private static final List<String> MODULOS_CSS_PERFIL = List.of(
                        "css/pages/perfil/personal-data.css",
                        "css/pages/perfil/foundation.css",
                        "css/pages/perfil/identity.css",
                        "css/pages/perfil/loans.css",
                        "css/pages/perfil/responsive.css",
                        "css/pages/perfil/institutional-promo.css",
                        "css/pages/perfil/visual-refinements.css",
                        "css/pages/perfil/account-summary.css",
                        "css/pages/perfil/loan-dialog.css",
                        "css/pages/perfil/loan-empty-state.css",
                        "css/pages/perfil/typography.css",
                        "css/pages/perfil/renewal-actions.css",
                        "css/pages/perfil/tabs.css",
                        "css/pages/perfil/reservations.css",
                        "css/components/reservation-cancel-modal.css");

        private static final List<String> FOLHAS_CSS_LEGADAS_REMOVIDAS = List.of(
                        "style.css",
                        "perfil.css",
                        "perfil-abas.css",
                        "perfil-reservas.css",
                        "cadastro.css");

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
        void scriptsDosTemplatesDevemSerLocaisESemCorpoInline() throws IOException {
                List<String> violacoes = new ArrayList<>();
                for (Path template : arquivosComExtensao(TEMPLATES, ".html")) {
                        Matcher scripts = SCRIPT.matcher(Files.readString(template, StandardCharsets.UTF_8));
                        while (scripts.find()) {
                                if (!SCRIPT_LOCAL.matcher(scripts.group(1)).find() || !scripts.group(2).isBlank()) {
                                        violacoes.add(relativo(template));
                                        break;
                                }
                        }
                }
                assertTrue(violacoes.isEmpty(),
                                () -> "Scripts incompatíveis com a CSP aplicada:\n" + String.join("\n", violacoes));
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
        void javascriptDeveOrganizarApiRegrasEComponentesPorResponsabilidade()
                        throws IOException {

                List<String> violacoes = new ArrayList<>();
                try (Stream<Path> caminhos = Files.walk(JAVASCRIPT)) {
                        caminhos.filter(Files::isRegularFile)
                                        .filter(caminho -> caminho.toString().endsWith(".js"))
                                        .forEach(caminho -> {
                                                String relativo = JAVASCRIPT.relativize(caminho)
                                                                .toString()
                                                                .replace('\\', '/');
                                                String nome = caminho.getFileName().toString();
                                                if (relativo.contains("/components-")) {
                                                        violacoes.add(relativo
                                                                        + " usa diretorio redundante components-*");
                                                }
                                                if (nome.startsWith("api-") && !relativo.contains("/api/")) {
                                                        violacoes.add(relativo + " esta fora da camada api");
                                                }
                                                if (nome.startsWith("regras-") && !relativo.contains("/regras/")) {
                                                        violacoes.add(relativo + " esta fora da camada regras");
                                                }
                                        });
                }

                assertTrue(
                                violacoes.isEmpty(),
                                () -> "Organizacao ES Modules inconsistente:\n"
                                                + String.join("\n", violacoes));
        }

        @Test
        void perfilDadosDevePermanecerComoOrquestradorDeModulos() throws IOException {
                Path usuario = JAVASCRIPT.resolve("usuario");
                Path orquestrador = usuario.resolve("perfil-dados.js");
                List<Path> responsabilidades = List.of(
                                usuario.resolve("api/api-perfil.js"),
                                usuario.resolve("regras/regras-dados-perfil.js"),
                                usuario.resolve("componentes/editor-dados-perfil.js"),
                                usuario.resolve("componentes/painel-emprestimos-perfil.js"));

                for (Path responsabilidade : responsabilidades) {
                        assertTrue(
                                        Files.isRegularFile(responsabilidade),
                                        () -> "Módulo do perfil ausente: " + relativo(responsabilidade));
                }

                String conteudo = Files.readString(orquestrador, StandardCharsets.UTF_8);
                assertTrue(conteudo.lines().count() <= 40,
                                "perfil-dados.js deve apenas compor os módulos da página");
                assertTrue(!conteudo.contains("fetch("),
                                "perfil-dados.js não deve implementar transporte HTTP");
                assertTrue(conteudo.contains("./componentes/editor-dados-perfil.js"));
                assertTrue(conteudo.contains("./componentes/painel-emprestimos-perfil.js"));
        }

        @Test
        void diretoriosDeFragmentosCompostosDevemSerCompartilhados()
                        throws IOException {

                Path fragmentos = TEMPLATES.resolve("fragments");
                List<String> diretoriosInesperados;
                try (Stream<Path> caminhos = Files.list(fragmentos)) {
                        diretoriosInesperados = caminhos
                                        .filter(Files::isDirectory)
                                        .map(caminho -> caminho.getFileName().toString())
                                        .filter(nome -> !List.of("preferences", "portal").contains(nome))
                                        .sorted()
                                        .toList();
                }

                assertTrue(
                                diretoriosInesperados.isEmpty(),
                                () -> "Partes exclusivas nao pertencem a templates/fragments: "
                                                + String.join(", ", diretoriosInesperados));
        }

        @Test
        void templatesDevemSerOrganizadosPorContextoFuncional()
                        throws IOException {

                List<String> itensNaRaiz;
                try (Stream<Path> caminhos = Files.list(TEMPLATES)) {
                        itensNaRaiz = caminhos
                                        .map(caminho -> caminho.getFileName().toString())
                                        .sorted()
                                        .toList();
                }

                assertTrue(
                                itensNaRaiz.equals(List.of(
                                                "biblioteca",
                                                "fragments",
                                                "portal")),
                                () -> "A raiz de templates deve conter somente os contextos "
                                                + "portal, biblioteca e fragments compartilhados: "
                                                + String.join(", ", itensNaRaiz));
        }

        @Test
        void headerPublicoDeveSerCompiladoComoBundleCompartilhado()
                        throws IOException {

                String entrada = Files.readString(
                                CSS.resolve("entries").resolve("header.css"),
                                StandardCharsets.UTF_8);
                int importacaoAnterior = -1;
                for (String modulo : List.of(
                                "header/foundation.css",
                                "header/notifications.css",
                                "header/account.css",
                                "header/responsive.css")) {
                        int importacaoAtual = entrada.indexOf(
                                        "@import \"../components/" + modulo + "\";");
                        assertTrue(
                                        importacaoAtual > importacaoAnterior,
                                        () -> "Modulo ausente ou fora da cascata do header: " + modulo);
                        importacaoAnterior = importacaoAtual;
                }

                for (String template : List.of(
                                TEMPLATE_CATALOGO,
                                TEMPLATE_ESTANTE,
                                TEMPLATE_INICIO_BIBLIOTECA,
                                TEMPLATE_PERFIL)) {
                        String conteudo = Files.readString(
                                        TEMPLATES.resolve(template),
                                        StandardCharsets.UTF_8);
                        assertTrue(conteudo.contains("@{/css/bundles/header.min.css}"));
                        assertTrue(!conteudo.contains("@{/css/components/header.css}"));
                }
        }

        @Test
        void sidebarAdministrativaDeveSerCompiladaComoBundleCompartilhado()
                        throws IOException {

                String entrada = Files.readString(
                                CSS.resolve("entries").resolve("sidebar.css"),
                                StandardCharsets.UTF_8);
                int importacaoAnterior = -1;
                for (String modulo : List.of(
                                "preferences/foundation.css",
                                "preferences/branding-library.css",
                                "preferences/image-crop.css",
                                "preferences/branding-controls.css",
                                "preferences/theme-interface.css",
                                "preferences/actions.css",
                                "preferences/neutral-theme.css",
                                "preferences/responsive.css",
                                "sidebar/foundation.css")) {
                        int importacaoAtual = entrada.indexOf(
                                        "@import \"../components/" + modulo + "\";");
                        assertTrue(
                                        importacaoAtual > importacaoAnterior,
                                        () -> "Modulo ausente ou fora da cascata da sidebar: " + modulo);
                        importacaoAnterior = importacaoAtual;
                }

                for (String template : List.of(
                                TEMPLATE_GESTAO_USUARIOS,
                                TEMPLATE_EMPRESTIMOS,
                                TEMPLATE_REPOSITORIO)) {
                        String conteudo = Files.readString(
                                        TEMPLATES.resolve(template),
                                        StandardCharsets.UTF_8);
                        assertTrue(conteudo.contains("@{/css/bundles/sidebar.min.css}"));
                        assertTrue(!conteudo.contains("@{/css/components/sidebar.css}"));
                        assertTrue(!conteudo.contains("@{/css/components/preferences-modal.css}"));
                }
        }

        @Test
        void preferenciasDevemSepararPaineisEEditorEmFragmentos()
                        throws IOException {

                Path fragmentos = TEMPLATES.resolve("fragments").resolve("preferences");
                String shell = Files.readString(
                                TEMPLATES.resolve("fragments").resolve("preferences.html"),
                                StandardCharsets.UTF_8);

                Map<String, String> contratos = Map.of(
                                "painel-identidade", "painelIdentidade",
                                "painel-tema", "painelTema",
                                "painel-acessibilidade", "painelAcessibilidade",
                                "painel-personalizacao", "painelPersonalizacao",
                                "editor-imagem", "editorImagem");

                for (Map.Entry<String, String> contrato : contratos.entrySet()) {
                        String arquivo = contrato.getKey();
                        String fragmento = contrato.getValue();
                        assertTrue(shell.contains(
                                        "fragments/preferences/" + arquivo + " :: " + fragmento));
                        String conteudo = Files.readString(
                                        fragmentos.resolve(arquivo + ".html"),
                                        StandardCharsets.UTF_8);
                        assertTrue(
                                        conteudo.contains("th:fragment=\"" + fragmento + "\""),
                                        () -> "Fragmento de preferencias sem contrato: " + arquivo);
                }
        }

        @Test
        void repositorioDeveIsolarFormularioEConfirmacaoEmFragmentos()
                        throws IOException {

                String pagina = Files.readString(
                                TEMPLATES.resolve(TEMPLATE_REPOSITORIO),
                                StandardCharsets.UTF_8);
                Path partesRepositorio = TEMPLATES.resolve("biblioteca")
                                .resolve("acervo")
                                .resolve("administracao")
                                .resolve("partes");
                String formulario = Files.readString(
                                partesRepositorio.resolve("formulario-obra.html"),
                                StandardCharsets.UTF_8);
                String confirmacao = Files.readString(
                                partesRepositorio.resolve("confirmacao-exclusao.html"),
                                StandardCharsets.UTF_8);

                assertTrue(pagina.contains(
                                "biblioteca/acervo/administracao/partes/formulario-obra"
                                                + " :: formularioObra"));
                assertTrue(pagina.contains(
                                "biblioteca/acervo/administracao/partes/confirmacao-exclusao"
                                                + " :: confirmacaoExclusao"));
                for (String id : List.of(
                                "modalObra",
                                "modalTitulo",
                                "fecharModal",
                                "importadorOpenLibrary",
                                "salvarObra")) {
                        assertTrue(
                                        formulario.contains("id=\"" + id + "\""),
                                        () -> "Contrato do formulario de obra ausente: " + id);
                }
                for (String id : List.of(
                                "modalExcluirObra",
                                "tituloModalExcluirObra",
                                "textoModalExcluirObra",
                                "avisoModalExcluirObra",
                                "cancelarExclusaoObra",
                                "confirmarExclusaoObra")) {
                        assertTrue(
                                        confirmacao.contains("id=\"" + id + "\""),
                                        () -> "Contrato do dialogo de exclusao ausente: " + id);
                }
        }

        @Test
        void perfilDeveSepararRegioesEDialogosEmFragmentos()
                        throws IOException {

                String pagina = Files.readString(
                                TEMPLATES.resolve(TEMPLATE_PERFIL),
                                StandardCharsets.UTF_8);
                assertFalse(pagina.contains("editor-avatar"));
                assertFalse(pagina.contains("cropperjs"));
                Path partes = TEMPLATES.resolve("biblioteca")
                                .resolve("usuario")
                                .resolve("perfil")
                                .resolve("partes");
                Map<String, String> contratos = Map.of(
                                "cabecalho-e-abas", "cabecalhoEAbas",
                                "paineis", "paineis",
                                "barra-lateral", "barraLateral",
                                "modal-emprestimo", "modalEmprestimo");

                StringBuilder conteudoFragmentos = new StringBuilder();
                for (Map.Entry<String, String> contrato : contratos.entrySet()) {
                        String arquivo = contrato.getKey();
                        String fragmento = contrato.getValue();
                        assertTrue(pagina.contains(
                                        "biblioteca/usuario/perfil/partes/"
                                                        + arquivo + " :: " + fragmento));
                        String conteudo = Files.readString(
                                        partes.resolve(arquivo + ".html"),
                                        StandardCharsets.UTF_8);
                        assertTrue(
                                        conteudo.contains("th:fragment=\"" + fragmento + "\""),
                                        () -> "Fragmento do perfil sem contrato: " + arquivo);
                        conteudoFragmentos.append(conteudo);
                }
                String modalReserva = Files.readString(TEMPLATES.resolve("fragments/modal-cancelamento-reserva.html"),
                                StandardCharsets.UTF_8);
                assertTrue(modalReserva.contains("th:fragment=\"modalCancelamentoReserva\""));
                assertTrue(pagina.contains("fragments/modal-cancelamento-reserva :: modalCancelamentoReserva"));
                assertTrue(Files.readString(TEMPLATES.resolve("biblioteca/acervo/catalogo.html"), StandardCharsets.UTF_8)
                                .contains("fragments/modal-cancelamento-reserva :: modalCancelamentoReserva"));
                conteudoFragmentos.append(modalReserva);
                assertFalse(conteudoFragmentos.toString().contains("profileAvatarButton"));
                assertFalse(conteudoFragmentos.toString().contains("avatarCropModal"));

                for (String id : List.of(
                                "profileLoansList",
                                "profileDataForm",
                                "loanModal",
                                "reservationCancelModal")) {
                        assertTrue(
                                        conteudoFragmentos.toString().contains("id=\"" + id + "\""),
                                        () -> "Contrato funcional do perfil ausente: " + id);
                        assertTrue(
                                        !pagina.contains("id=\"" + id + "\""),
                                        () -> "Contrato funcional voltou ao shell do perfil: " + id);
                }
        }

        @Test
        void entradaCssDeUsuariosDevePreservarOrdemArquitetural()
                        throws IOException {

                assertEntradaCssEConsumoDoBundle(
                                "usuarios",
                                TEMPLATE_GESTAO_USUARIOS,
                                MODULOS_CSS_USUARIOS,
                                "css/bundles/sidebar.min.css",
                                true);
        }

        @Test
        void entradaCssDoPortalDeveSerNeutraEPreservarOrdemArquitetural()
                        throws IOException {

                Path entrada = CSS.resolve("entries").resolve("portal.css");
                String conteudoEntrada = Files.readString(entrada, StandardCharsets.UTF_8);
                int posicaoAnterior = -1;

                for (String modulo : MODULOS_CSS_PORTAL) {
                        String importacao = "@import \"../"
                                        + modulo.substring("css/".length()) + "\";";
                        int posicaoAtual = conteudoEntrada.indexOf(importacao);
                        assertTrue(posicaoAtual > posicaoAnterior,
                                        () -> "Import CSS ausente ou fora de ordem no portal: "
                                                        + importacao);
                        posicaoAnterior = posicaoAtual;
                }

                String template = Files.readString(
                                TEMPLATES.resolve(TEMPLATE_PORTAL),
                                StandardCharsets.UTF_8);
                assertTrue(template.contains("@{/css/bundles/portal.min.css}"));
                assertTrue(!template.contains("@{/css/components/theme.css}"),
                                "O portal neutro não deve herdar o tema de uma instituição");
        }

        @Test
        void entradaCssDeEmprestimosDevePreservarOrdemArquitetural()
                        throws IOException {

                List<String> modulos = new ArrayList<>(MODULOS_CSS_EMPRESTIMOS);
                modulos.addAll(MODULOS_CSS_RESERVAS_EMPRESTIMOS);

                assertEntradaCssEConsumoDoBundle(
                                "emprestimos",
                                TEMPLATE_EMPRESTIMOS,
                                modulos,
                                "css/bundles/sidebar.min.css",
                                true);
        }

        @Test
        void entradaCssDeRepositorioDevePreservarOrdemArquitetural()
                        throws IOException {

                assertEntradaCssEConsumoDoBundle(
                                "repositorio",
                                TEMPLATE_REPOSITORIO,
                                MODULOS_CSS_REPOSITORIO,
                                "css/bundles/sidebar.min.css",
                                true);
        }

        @Test
        void entradaCssDeAcervoDevePreservarOrdemArquitetural()
                        throws IOException {

                assertEntradaCssEConsumoDoBundle(
                                "acervo",
                                TEMPLATE_CATALOGO,
                                MODULOS_CSS_ACERVO,
                                "css/bundles/header.min.css",
                                false);
        }

        @Test
        void entradaCssDeEstanteDevePreservarOrdemArquitetural()
                        throws IOException {

                assertEntradaCssEConsumoDoBundle(
                                "estante",
                                TEMPLATE_ESTANTE,
                                MODULOS_CSS_ESTANTE,
                                "css/bundles/header.min.css",
                                false);
        }

        @Test
        void entradaCssDeLoginDevePreservarOrdemArquitetural()
                        throws IOException {

                assertEntradaCssEConsumoDoBundle(
                                "login",
                                TEMPLATE_LOGIN,
                                MODULOS_CSS_LOGIN,
                                "css/components/oauth-login.css",
                                true,
                                "css/components/portal-auth-theme.css");
        }

        @Test
        void entradaCssDeCadastroDevePreservarOrdemArquitetural()
                        throws IOException {

                assertEntradaCssEConsumoDoBundle(
                                "cadastro",
                                TEMPLATE_CADASTRO,
                                MODULOS_CSS_CADASTRO,
                                "css/components/oauth-login.css",
                                true,
                                "css/components/portal-auth-theme.css");
        }

        @Test
        void entradaCssDaPaginaInicialDevePreservarOrdemArquitetural()
                        throws IOException {

                assertEntradaCssEConsumoDoBundle(
                                "index",
                                TEMPLATE_INICIO_BIBLIOTECA,
                                MODULOS_CSS_INDEX,
                                "css/bundles/header.min.css",
                                false);
        }

        @Test
        void entradaCssDePerfilDevePreservarOrdemArquitetural()
                        throws IOException {

                assertEntradaCssEConsumoDoBundle(
                                "perfil",
                                TEMPLATE_PERFIL,
                                MODULOS_CSS_PERFIL,
                                "css/bundles/header.min.css",
                                false);
        }

        @Test
        void folhasCssMonoliticasMigradasNaoDevemRetornar() {
                List<String> existentes = FOLHAS_CSS_LEGADAS_REMOVIDAS.stream()
                                .map(CSS::resolve)
                                .filter(Files::exists)
                                .map(FrontendArchitectureTest::relativo)
                                .toList();

                assertTrue(
                                existentes.isEmpty(),
                                () -> "Folhas CSS monoliticas migradas voltaram ao projeto:\n"
                                                + String.join("\n", existentes));
        }

        private static void assertEntradaCssEConsumoDoBundle(
                        String pagina,
                        String nomeTemplate,
                        List<String> modulos,
                        String estiloCompartilhado,
                        boolean compartilhadoDepoisDoBundle) throws IOException {

                assertEntradaCssEConsumoDoBundle(
                                pagina,
                                nomeTemplate,
                                modulos,
                                estiloCompartilhado,
                                compartilhadoDepoisDoBundle,
                                "css/components/theme.css");
        }

        private static void assertEntradaCssEConsumoDoBundle(
                        String pagina,
                        String nomeTemplate,
                        List<String> modulos,
                        String estiloCompartilhado,
                        boolean compartilhadoDepoisDoBundle,
                        String estiloTema) throws IOException {

                Path entrada = CSS.resolve("entries").resolve(pagina + ".css");
                String conteudoEntrada = Files.readString(entrada, StandardCharsets.UTF_8);
                int posicaoAnterior = -1;

                for (String modulo : modulos) {
                        String caminhoRelativo = modulo.substring("css/".length());
                        String importacao = "@import \"../" + caminhoRelativo + "\";";
                        int posicaoAtual = conteudoEntrada.indexOf(importacao);

                        assertTrue(
                                        posicaoAtual > posicaoAnterior,
                                        () -> "Import CSS ausente ou fora de ordem em "
                                                        + relativo(entrada) + ": " + importacao);
                        posicaoAnterior = posicaoAtual;
                }

                long totalImports = conteudoEntrada.lines()
                                .filter(linha -> linha.stripLeading().startsWith("@import "))
                                .count();
                assertTrue(
                                totalImports == modulos.size(),
                                () -> "A entrada deve importar somente os modulos previstos: "
                                                + relativo(entrada));

                Path template = TEMPLATES.resolve(nomeTemplate);
                String conteudoTemplate = Files.readString(template, StandardCharsets.UTF_8);
                String bundle = "@{/css/bundles/" + pagina + ".min.css}";
                String referenciaCompartilhada = "@{/" + estiloCompartilhado + "}";
                String referenciaTema = "@{/" + estiloTema + "}";
                int posicaoBundle = conteudoTemplate.indexOf(bundle);
                int posicaoCompartilhado = conteudoTemplate.indexOf(referenciaCompartilhada);
                int posicaoTema = conteudoTemplate.indexOf(referenciaTema);

                assertTrue(
                                posicaoBundle >= 0,
                                () -> "Bundle CSS ausente em " + relativo(template) + ": " + bundle);
                boolean ordemCompartilhadaCorreta = compartilhadoDepoisDoBundle
                                ? posicaoCompartilhado > posicaoBundle
                                : posicaoCompartilhado >= 0 && posicaoCompartilhado < posicaoBundle;
                assertTrue(
                                ordemCompartilhadaCorreta,
                                () -> "Estilo compartilhado deve permanecer externo e preservar sua ordem em "
                                                + relativo(template) + ": " + referenciaCompartilhada);
                assertTrue(
                                posicaoTema > posicaoBundle,
                                () -> "Tema da página deve permanecer depois do bundle em "
                                                + relativo(template) + ": " + referenciaTema);

                for (String modulo : modulos) {
                        String referenciaDireta = "@{/" + modulo + "}";
                        assertTrue(
                                        !conteudoTemplate.contains(referenciaDireta),
                                        () -> "Template nao deve carregar modulo CSS diretamente: "
                                                        + referenciaDireta);
                }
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
