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

    private static final Pattern IMPORT_JAVASCRIPT = Pattern.compile(
            "(?s)import\\s+(?:[^;]*?\\s+from\\s+)?[\"'](\\.{1,2}/[^\"']+)[\"']");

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
    void importsJavascriptRelativosDevemExistir() throws IOException {
        Path raizJavascript = STATIC.resolve("js").toAbsolutePath().normalize();
        List<String> ausentes = new ArrayList<>();

        for (Path arquivo : arquivosComExtensao(STATIC.resolve("js"), ".js")) {
            String conteudo = Files.readString(arquivo, StandardCharsets.UTF_8);
            Matcher matcher = IMPORT_JAVASCRIPT.matcher(conteudo);

            while (matcher.find()) {
                String referencia = matcher.group(1);
                Path importado = arquivo.getParent()
                        .resolve(referencia)
                        .toAbsolutePath()
                        .normalize();

                if (!importado.startsWith(raizJavascript) || !Files.isRegularFile(importado)) {
                    ausentes.add(relativo(arquivo) + " -> " + referencia);
                }
            }
        }

        assertTrue(
                ausentes.isEmpty(),
                () -> "Módulos JavaScript importados mas não encontrados:\n"
                        + String.join("\n", ausentes));
    }

    @Test
    void recursosEssenciaisDaEstanteDevemExistir() {
        verificarExiste(STATIC.resolve("js/acervo/estante.js"));
        verificarExiste(STATIC.resolve("css/estante.css"));
        verificarExiste(STATIC.resolve("img/vazio.gif"));
        verificarExiste(TEMPLATES.resolve("estante.html"));
    }

    @Test
    void javascriptDeveCentralizarUtilitariosCompartilhados() throws IOException {
        Path textos = STATIC.resolve("js/compartilhado/utilitarios/textos.js");
        Path datas = STATIC.resolve("js/compartilhado/utilitarios/datas.js");
        Path recursos = STATIC.resolve("js/compartilhado/utilitarios/recursos.js");
        Path http = STATIC.resolve("js/compartilhado/api/http.js");

        verificarExiste(textos);
        verificarExiste(datas);
        verificarExiste(recursos);
        verificarExiste(http);

        assertTrue(Files.readString(textos, StandardCharsets.UTF_8)
                .contains("function escaparHtml"));
        assertTrue(Files.readString(datas, StandardCharsets.UTF_8)
                .contains("function formatarData"));
        assertTrue(Files.readString(recursos, StandardCharsets.UTF_8)
                .contains("function obterUrlCapa"));
        assertTrue(Files.readString(http, StandardCharsets.UTF_8)
                .contains("async function lerRespostaHttp"));

        List<String> consumidores = List.of(
                "acervo/acervo.js",
                "emprestimo/emprestimos.js",
                "reserva/emprestimos-reservas.js",
                "usuario/perfil-dados.js",
                "reserva/perfil-reservas.js",
                "acervo/repositorio.js");

        for (String consumidor : consumidores) {
            String conteudo = Files.readString(
                    STATIC.resolve("js").resolve(consumidor), StandardCharsets.UTF_8);

            assertTrue(
                    conteudo.contains("compartilhado/"),
                    () -> consumidor + " não importa capacidades compartilhadas");
            assertFalse(
                    conteudo.contains("components/biblioteca.js"),
                    () -> consumidor + " voltou a depender do módulo curinga antigo");
            assertFalse(
                    conteudo.contains("function escaparHtml"),
                    () -> consumidor + " voltou a duplicar escaparHtml");
            assertFalse(
                    conteudo.contains("window.Biblioteca"),
                    () -> consumidor + " voltou a depender de uma API global");
        }
    }

    @Test
    void javascriptModularNaoDevePublicarApisInternasNoWindow() throws IOException {
        List<String> violacoes = new ArrayList<>();
        List<String> globaisInternos = List.of(
                "window.Biblioteca",
                "window.toast",
                "window.csrfFetch",
                "window.profileAvatar",
                "window.carregarEmprestimos",
                "window.prepararEdicao");

        for (Path arquivo : arquivosComExtensao(STATIC.resolve("js"), ".js")) {
            String conteudo = Files.readString(arquivo, StandardCharsets.UTF_8);

            for (String global : globaisInternos) {
                if (conteudo.contains(global)) {
                    violacoes.add(relativo(arquivo) + " -> " + global);
                }
            }
        }

        assertTrue(
                violacoes.isEmpty(),
                () -> "APIs internas publicadas no escopo global:\n"
                        + String.join("\n", violacoes));
    }

    @Test
    void templatesNaoDevemUsarHandlersJavascriptInline() throws IOException {
        Pattern handlerInline = Pattern.compile(
                "(?i)\\son(?:click|change|input|submit|keydown|keyup|load)\\s*=");
        List<String> violacoes = new ArrayList<>();

        for (Path template : arquivosComExtensao(TEMPLATES, ".html")) {
            String conteudo = Files.readString(template, StandardCharsets.UTF_8);

            if (handlerInline.matcher(conteudo).find()) {
                violacoes.add(relativo(template));
            }
        }

        assertTrue(
                violacoes.isEmpty(),
                () -> "Templates com handlers JavaScript inline:\n"
                        + String.join("\n", violacoes));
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
    void modalDePreferenciasDeveSalvarTemaEIdentidadePelaApi() throws IOException {
        String interfacePreferencias = Files.readString(
                STATIC.resolve("js/preferencia/preferencias.js"), StandardCharsets.UTF_8);
        String api = Files.readString(
                STATIC.resolve("js/preferencia/api/api-identidade-visual.js"),
                StandardCharsets.UTF_8);
        String regras = Files.readString(
                STATIC.resolve("js/preferencia/regras/regras-identidade-visual.js"),
                StandardCharsets.UTF_8);

        assertTrue(api.contains("/api/preferencias/identidade"));
        assertTrue(regras.contains("tema: normalizarTema(tema)"));
        assertTrue(api.contains("requisicaoComCsrf"));
        assertTrue(interfacePreferencias.contains("document.documentElement.dataset.theme"));
    }

    @Test
    void identidadeVisualDeveSerPersistidaEAplicadaNosDestinos() throws IOException {
        String api = Files.readString(
                STATIC.resolve("js/preferencia/api/api-identidade-visual.js"),
                StandardCharsets.UTF_8);
        String preferencias = Files.readString(
                TEMPLATES.resolve("fragments/preferences.html"), StandardCharsets.UTF_8);
        String cabecalho = Files.readString(
                TEMPLATES.resolve("fragments/header.html"), StandardCharsets.UTF_8);
        String sidebar = Files.readString(
                TEMPLATES.resolve("fragments/sidebar.html"), StandardCharsets.UTF_8);
        String login = Files.readString(
                TEMPLATES.resolve("login.html"), StandardCharsets.UTF_8);
        String cadastro = Files.readString(
                TEMPLATES.resolve("cadastro.html"), StandardCharsets.UTF_8);
        String index = Files.readString(
                TEMPLATES.resolve("index.html"), StandardCharsets.UTF_8);

        assertTrue(api.contains("/api/preferencias/identidade"));
        assertTrue(api.contains("new FormData()"));
        assertTrue(preferencias.contains("${identidadeVisual.imagens}"));
        assertTrue(cabecalho.contains("identidadeVisual.cabecalhoPublico.url"));
        assertTrue(sidebar.contains("identidadeVisual.menuAdministrativo.url"));
        assertTrue(login.contains("identidadeVisual.paginasAcesso.url"));
        assertTrue(cadastro.contains("identidadeVisual.paginasAcesso.url"));
        assertTrue(index.contains("identidadeVisual.rodapePublico.url"));
    }

    @Test
    void acoesPublicasEDestaquesDeAcessoDevemAcompanharTema() throws IOException {
        String tema = Files.readString(
                STATIC.resolve("css/components/theme.css"), StandardCharsets.UTF_8);
        String cabecalho = Files.readString(
                STATIC.resolve("css/components/header.css"), StandardCharsets.UTF_8);
        String paginaInicial = Files.readString(
                STATIC.resolve("css/style.css"), StandardCharsets.UTF_8);
        String login = Files.readString(
                STATIC.resolve("css/login.css"), StandardCharsets.UTF_8);
        String cadastro = Files.readString(
                STATIC.resolve("css/cadastro.css"), StandardCharsets.UTF_8);

        assertTrue(tema.contains("--header-action-bg: var(--theme-accent)"));
        assertTrue(tema.contains("--header-action-text: var(--theme-on-accent)"));
        assertTrue(cabecalho.contains("background: var(--header-action-bg)"));
        assertTrue(paginaInicial.contains("var(--header-action-bg, var(--theme-accent))"));
        assertFalse(paginaInicial.contains("background: #1cc053"),
                "O botão Entrar não deve manter o verde fixo");
        assertTrue(login.contains("var(--theme-accent, var(--green-muted))"));
        assertTrue(login.contains("var(--theme-on-accent, #ffffff)"));
        assertTrue(cadastro.contains("var(--theme-accent, var(--green-muted))"));
        assertTrue(cadastro.contains("var(--theme-on-accent, #ffffff)"));
    }

    @Test
    void editorDeIdentidadeDevePreservarOriginalEPermitirRecorte() throws IOException {
        String modal = Files.readString(
                TEMPLATES.resolve("fragments/preferences.html"), StandardCharsets.UTF_8);
        String javascript = Files.readString(
                STATIC.resolve("js/preferencia/componentes/editor-recorte.js"),
                StandardCharsets.UTF_8);
        String preferencias = Files.readString(
                STATIC.resolve("js/preferencia/preferencias.js"), StandardCharsets.UTF_8);
        String estilos = Files.readString(
                STATIC.resolve("css/components/preferences-modal.css"), StandardCharsets.UTF_8);
        String pom = Files.readString(Path.of("pom.xml"), StandardCharsets.UTF_8);

        assertTrue(pom.contains("<artifactId>cropperjs</artifactId>"));
        assertTrue(getClass().getResource(
                "/META-INF/resources/webjars/cropperjs/2.1.0/dist/cropper.min.js") != null);
        assertTrue(modal.contains("id=\"modalRecorteMarca\""));
        assertTrue(modal.contains("name=\"formatoRecorteMarca\""));
        assertTrue(modal.contains("/webjars/cropperjs/2.1.0/dist/cropper.min.js"));
        assertTrue(preferencias.contains("originalSrc"));
        assertTrue(javascript.contains("selecao.$toCanvas"));
        assertTrue(javascript.contains("criarCanvasNoFormato"));
        assertTrue(javascript.contains("contexto.arc("),
                "O formato circular deve gerar um PNG com recorte circular real");
        assertTrue(javascript.contains("previa.replaceChildren(canvasPrevia)"),
                "A prévia deve usar um canvas estável e limitado pelo painel");
        assertFalse(javascript.contains("document.createElement(\"cropper-viewer\")"),
                "A troca de formatos não deve recriar viewers reativos");
        assertFalse(javascript.contains("selecao.initialAspectRatio = formato.ratio"),
                "A troca de formatos não deve acumular reinicializações da seleção");
        assertTrue(javascript.contains("URL.revokeObjectURL"));
        assertTrue(modal.contains("Arraste qualquer borda ou canto"));
        assertTrue(modal.contains("&Aacute;rea externa transparente"));
        assertTrue(estilos.contains("--preferences-primary: #2d3236"),
                "O painel de preferências deve usar uma identidade neutra");
        assertFalse(estilos.contains("--preferences-primary: var(--theme-primary"),
                "Os controles do painel não devem herdar a cor do tema configurado");
        int resetTransform = javascript.indexOf("imagem.$resetTransform()");
        int recentralizacao = javascript.indexOf(
                "imagem.$center(\"contain\")", resetTransform);
        assertTrue(resetTransform >= 0 && recentralizacao > resetTransform,
                "O reset deve recentralizar e conter a imagem depois de zerar a transformação");
    }

    @Test
    void editorDaFotoDePerfilDeveSerClicavelEControlarOperacoes() throws IOException {
        String perfil = Files.readString(
                TEMPLATES.resolve("perfil.html"), StandardCharsets.UTF_8);
        String javascript = Files.readString(
                STATIC.resolve("js/usuario/perfil-avatar.js"), StandardCharsets.UTF_8);
        String estilos = Files.readString(
                STATIC.resolve("css/perfil.css"), StandardCharsets.UTF_8);

        assertTrue(perfil.contains("class=\"profile-avatar-trigger\""));
        assertTrue(perfil.contains("class=\"profile-avatar-edit-overlay\""));
        assertFalse(perfil.contains("class=\"camera-button\""));
        assertTrue(estilos.contains(".profile-avatar-trigger:hover .profile-avatar-edit-overlay"));
        assertTrue(estilos.contains("cursor: pointer"));

        assertTrue(javascript.contains("image.$center(\"contain\")"));
        assertFalse(perfil.contains("id=\"avatarCropReset\""));
        assertFalse(javascript.contains("resetEditor"));
        assertTrue(javascript.contains("image.translatable = false"));
        assertTrue(javascript.contains("image.scalable = false"));
        assertTrue(javascript.contains("image.rotatable = false"));
        assertTrue(javascript.contains("image.skewable = false"));
        assertTrue(javascript.contains("selection.movable = true"));
        assertTrue(javascript.contains("selection.resizable = false"));
        assertTrue(javascript.contains("selection.zoomable = false"),
                "A imagem deve permanecer fixa enquanto o usuário posiciona o recorte");
        assertTrue(javascript.contains("canvas.scaleStep = 0"));
        assertTrue(javascript.contains("allowOnlyCircleMovement"));
        assertTrue(javascript.contains("cropper-handle[action=\"select\"]"));
        assertTrue(javascript.contains("cropper-handle:not([action=\"move\"])"),
                "Somente o controle responsável por mover o círculo deve permanecer");
        assertTrue(estilos.contains(".avatar-action[hidden]"),
                "O botão de remoção deve permanecer oculto durante o fallback");
        assertTrue(perfil.contains("id=\"avatarFallbackNotice\""));
        assertTrue(perfil.contains("Foto vinculada ao Google"));
        assertTrue(perfil.contains("class=\"avatar-crop-instructions\""));
        assertTrue(estilos.contains(".avatar-fallback-notice__eyebrow"));
        assertTrue(javascript.contains("A foto do Google é usada como padrão"));
        assertTrue(javascript.contains("new AbortController()"));
        assertTrue(javascript.contains("controller.abort()"),
                "Upload e remoção não podem ficar carregando indefinidamente");
    }

    @Test
    void dadosPessoaisDevemUsarFormularioBloqueadoComRestauracao() throws IOException {
        String perfil = Files.readString(
                TEMPLATES.resolve("perfil.html"), StandardCharsets.UTF_8);
        String javascript = Files.readString(
                STATIC.resolve("js/usuario/perfil-dados.js"), StandardCharsets.UTF_8);
        String estilos = Files.readString(
                STATIC.resolve("css/perfil.css"), StandardCharsets.UTF_8);

        assertTrue(perfil.contains("id=\"profileDataForm\""));
        assertTrue(perfil.contains("id=\"profileDataFields\" disabled"));
        assertTrue(perfil.contains("id=\"profileEditButton\""));
        assertFalse(perfil.contains("class=\"card-link\""));
        assertTrue(perfil.indexOf("class=\"personal-data-actions\"")
                < perfil.indexOf("id=\"profileEditButton\""),
                "As ações do formulário devem permanecer no rodapé");
        assertTrue(perfil.contains("id=\"profileCreatedAt\""));
        assertTrue(perfil.contains("id=\"profileUpdatedAt\""));
        assertTrue(perfil.contains("class=\"promo-button\" href=\"/\""));
        assertTrue(javascript.contains("method: \"PUT\""));
        assertTrue(javascript.contains("fillProfileForm(usuarioConfirmado)"),
                "Falhas e cancelamentos devem restaurar os últimos dados confirmados");
        assertTrue(javascript.contains("profile:tabchange"));
        assertTrue(javascript.contains("profilePhoneInput.setCustomValidity"));
        assertTrue(javascript.contains("user.atualizadoEm || user.criadoEm"));
        assertTrue(javascript.contains("function fecharDetalhesEmprestimo"));
        assertFalse(perfil.contains("@{/js/perfil.js}"),
                "O controlador legado não deve voltar a disputar o modal do perfil");
        assertTrue(estilos.contains(".personal-data-card.is-locked .personal-data-input"));
        assertTrue(estilos.contains(".personal-data-card.is-editing"));
        assertTrue(estilos.contains("grid-template-rows: auto 46px minmax(34px, auto)"));
    }

    @Test
    void textosDoPainelDePreferenciasDevemSerDiretosEConsistentes() throws IOException {
        String modal = Files.readString(
                TEMPLATES.resolve("fragments/preferences.html"), StandardCharsets.UTF_8);
        String javascript = Files.readString(
                STATIC.resolve("js/preferencia/preferencias.js"), StandardCharsets.UTF_8);
        Pattern rotuloComPontoFinal = Pattern.compile(
                "(?is)[\\p{L};]\\.\\s*</(?:small|strong|span|button|legend|label)\\s*>");

        assertTrue(modal.contains(
                "Personalize a apar&ecirc;ncia e a identidade do sistema"));
        assertFalse(modal.contains(
                "Defina a identidade e a experi&ecirc;ncia visual de todo o sistema"));
        assertFalse(rotuloComPontoFinal.matcher(modal).find(),
                "Rótulos e textos auxiliares não devem terminar com ponto final");
        assertFalse(javascript.contains("Salvando..."));
    }

    @Test
    void acervoNaoDeveInserirDadosDoBancoSemEscapeNoHtml() throws IOException {
        String javascript = Files.readString(
                STATIC.resolve("js/acervo/acervo.js"), StandardCharsets.UTF_8);

        assertTrue(javascript.contains("import { escaparHtml }"));
        assertTrue(javascript.contains(
                "from \"../compartilhado/utilitarios/textos.js\""));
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
