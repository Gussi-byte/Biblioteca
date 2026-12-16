package com.library.demo.smoke;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.io.IOException;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.List;
import javax.swing.text.html.HTML;
import javax.swing.text.html.HTMLEditorKit;
import javax.swing.text.html.parser.ParserDelegator;
import javax.swing.text.MutableAttributeSet;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.transaction.annotation.Transactional;

import com.library.demo.biblioteca.aplicacao.ServicoVinculoBiblioteca;
import com.library.demo.suporte.ContextoAplicacaoHttp;
import com.library.demo.usuario.dominio.PerfilUsuario;
import com.library.demo.usuario.dominio.Usuario;
import com.library.demo.usuario.persistencia.UsuarioRepository;

/** Confere apresentação pública, navegação entre bibliotecas e perfil global. */
class InterfacePortalHttpTest extends ContextoAplicacaoHttp {
        @org.springframework.beans.factory.annotation.Autowired org.springframework.jdbc.core.JdbcTemplate jdbcOperadorSintetico;
        @org.junit.jupiter.api.BeforeEach void garantirOperadorInstitucional() {
            com.library.demo.suporte.OperadorInstitucionalTeste.garantir(jdbcOperadorSintetico, "admin@biblioteca.gov.br", "ADMINISTRADOR");
        }


        @Autowired
        private UsuarioRepository usuarios;

        @Autowired
        private ServicoVinculoBiblioteca vinculos;

        @Autowired
        private JdbcTemplate jdbc;

        @Value("${biblioteca.versao}")
        private String versaoAplicacao;

        @Test
        @Transactional
        void portalDeveExibirPerfilDaContaLocalOuGoogleSemCargoInstitucional() throws Exception {
                Usuario conta = new Usuario();
                conta.setNomeUsuario("Ana Silva");
                conta.setEmail("ana-perfil@portal.test");
                conta.setSenha("senha-codificada-para-teste");
                conta.setPerfil(PerfilUsuario.LEITOR);
                conta.setAtivo(true);
                conta = usuarios.saveAndFlush(conta);
                var sessao = sessaoComPapel(conta.getEmail(), "ROLE_LEITOR");

                for (String rota : List.of("/portal", "/portal/bibliotecas")) {
                        String publico = mvc.perform(get(rota)).andExpect(status().isOk())
                                        .andReturn().getResponse().getContentAsString();
                        assertTrue(publico.contains("Entrar / Criar conta"));
                        assertFalse(publico.contains("data-portal-profile"));

                        String html = mvc.perform(get(rota).session(sessao)).andExpect(status().isOk())
                                        .andReturn().getResponse().getContentAsString();
                        assertTrue(html.contains("data-portal-profile"));
                        assertTrue(html.contains("id=\"profileAvatarButton\""));
                        assertTrue(html.contains("id=\"avatarCropModal\""));
                        assertTrue(html.contains("data-csrf-token="));
                        assertTrue(html.contains("Ana Silva"));
                        assertTrue(html.contains("ana-perfil@portal.test"));
                        assertTrue(html.contains("action=\"/logout\""));
                        assertTrue(html.contains("name=\"_csrf\""));
                        assertFalse(html.contains("Entrar / Criar conta"));
                        assertFalse(html.contains("href=\"/perfil\""));
                }

                conta.setGoogleSubject("google-perfil-teste");
                conta.setFotoGoogleUrl("https://lh3.googleusercontent.com/avatar-teste");
                usuarios.saveAndFlush(conta);
                var principal = new org.springframework.security.oauth2.core.user.DefaultOAuth2User(
                                List.of(new SimpleGrantedAuthority("ROLE_LEITOR")),
                                java.util.Map.of("sub", conta.getGoogleSubject(), "email", conta.getEmail()), "sub");
                var autenticacao = new org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken(
                                principal, principal.getAuthorities(), "google");
                var contexto = SecurityContextHolder.createEmptyContext();
                contexto.setAuthentication(autenticacao);
                var sessaoGoogle = new MockHttpSession();
                sessaoGoogle.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, contexto);
                for (String rota : List.of("/portal", "/portal/bibliotecas")) {
                        String html = mvc.perform(get(rota).session(sessaoGoogle)).andExpect(status().isOk())
                                        .andReturn().getResponse().getContentAsString();
                        assertTrue(html.contains("data-portal-profile"));
                        assertTrue(html.contains("src=\"https://lh3.googleusercontent.com/avatar-teste\""));
                }
        }

        @Test
        @Transactional
        void portalDeveExibirUltimaBibliotecaPublicaEValidarAcesso() throws Exception {
                jdbc.update("""
                                INSERT INTO bibliotecas (
                                    nome, slug, ativa, visibilidade, criado_em, atualizado_em
                                ) VALUES (?, ?, TRUE, 'PRIVADA', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
                                """,
                                "Biblioteca Reservada",
                                "biblioteca-reservada");
                jdbc.update("""
                                INSERT INTO bibliotecas (
                                    nome, slug, ativa, visibilidade, criado_em, atualizado_em
                                ) VALUES (?, ?, TRUE, 'PUBLICA', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
                                """,
                                "Biblioteca Comunitária",
                                "biblioteca-comunitaria");

                mvc.perform(get("/"))
                                .andExpect(status().isOk())
                                .andExpect(content().string(org.hamcrest.Matchers.containsString(
                                                "Portal de Bibliotecas")))
                                .andExpect(content().string(org.hamcrest.Matchers.containsString(
                                                "Sua próxima biblioteca aparecerá aqui")))
                                .andExpect(content().string(org.hamcrest.Matchers.not(
                                                org.hamcrest.Matchers.containsString("Biblioteca Municipal"))))
                                .andExpect(content().string(org.hamcrest.Matchers.not(
                                                org.hamcrest.Matchers.containsString("Biblioteca Reservada"))))
                                .andExpect(content().string(org.hamcrest.Matchers.containsString(
                                                "href=\"/cadastro\"")))
                                .andExpect(content().string(org.hamcrest.Matchers.not(
                                                org.hamcrest.Matchers.containsString(
                                                                "/bibliotecas/biblioteca-municipal/cadastro"))))
                                .andExpect(content().string(org.hamcrest.Matchers.not(
                                                org.hamcrest.Matchers.containsString("theme.css"))));

                mvc.perform(get("/bibliotecas/biblioteca-municipal/login"))
                                .andExpect(status().is3xxRedirection())
                                .andExpect(redirectedUrl(
                                                "/cadastro?biblioteca=biblioteca-municipal&origem=portal"));
                mvc.perform(get("/bibliotecas/biblioteca-municipal/cadastro"))
                                .andExpect(status().is3xxRedirection())
                                .andExpect(redirectedUrl(
                                                "/cadastro?biblioteca=biblioteca-municipal&origem=portal"));

                var sessaoDesconhecida = sessaoComPapel(
                                "conta-ausente@portal.test",
                                "ROLE_LEITOR");
                mvc.perform(get("/bibliotecas/biblioteca-municipal/login")
                                .session(sessaoDesconhecida))
                                .andExpect(status().is3xxRedirection())
                                .andExpect(redirectedUrl(
                                                "/cadastro?biblioteca=biblioteca-municipal&origem=portal"));
                mvc.perform(get("/portal").session(sessaoDesconhecida))
                                .andExpect(status().isOk())
                                .andExpect(content().string(org.hamcrest.Matchers.not(
                                                org.hamcrest.Matchers.containsString("Biblioteca Municipal"))));

                var portalContaAusente = mvc.perform(get("/portal")
                                .session(sessaoDesconhecida))
                                .andExpect(status().isOk())
                                .andReturn();
                var csrfContaAusente = (CsrfToken) portalContaAusente.getRequest()
                                .getAttribute("_csrf");
                assertNotNull(csrfContaAusente);
                mvc.perform(post("/bibliotecas/biblioteca-municipal/acessar")
                                .session(sessaoDesconhecida)
                                .header(
                                                csrfContaAusente.getHeaderName(),
                                                csrfContaAusente.getToken()))
                                .andExpect(status().is3xxRedirection())
                                .andExpect(redirectedUrl(
                                                "/cadastro?biblioteca=biblioteca-municipal&origem=portal"));
                mvc.perform(get("/portal").session(sessaoDesconhecida))
                                .andExpect(status().isOk())
                                .andExpect(content().string(org.hamcrest.Matchers.containsString(
                                                "Sua próxima biblioteca aparecerá aqui")));

                Usuario contaCentral = new Usuario();
                contaCentral.setNomeUsuario("Administrador do Portal");
                contaCentral.setEmail("admin-portal@biblioteca.test");
                contaCentral.setSenha("senha-codificada-para-teste");
                contaCentral.setPerfil(PerfilUsuario.ADMINISTRADOR);
                contaCentral.setAtivo(true);
                contaCentral = usuarios.saveAndFlush(contaCentral);

                var sessaoCentral = sessaoComPapel(
                                contaCentral.getEmail(),
                                "ROLE_ADMINISTRADOR");
                mvc.perform(get("/bibliotecas/biblioteca-comunitaria/login")
                                .session(sessaoCentral))
                                .andExpect(status().is3xxRedirection())
                                .andExpect(redirectedUrl(
                                                "/cadastro?biblioteca=biblioteca-comunitaria&origem=portal"));
                Integer vinculosAntesDoPost = jdbc.queryForObject("""
                                SELECT COUNT(*)
                                  FROM usuario_biblioteca ub
                                  JOIN bibliotecas b ON b.id = ub.biblioteca_id
                                 WHERE ub.usuario_id = ? AND b.slug = ?
                                """,
                                Integer.class,
                                contaCentral.getId(),
                                "biblioteca-comunitaria");
                assertEquals(0, vinculosAntesDoPost);

                mvc.perform(post("/bibliotecas/biblioteca-comunitaria/acessar")
                                .session(sessaoCentral))
                                .andExpect(status().isForbidden());
                var portalContaCentral = mvc.perform(get("/portal")
                                .session(sessaoCentral))
                                .andExpect(status().isOk())
                                .andReturn();
                var csrfContaCentral = (CsrfToken) portalContaCentral.getRequest()
                                .getAttribute("_csrf");
                assertNotNull(csrfContaCentral);
                mvc.perform(post("/bibliotecas/biblioteca-comunitaria/acessar")
                                .session(sessaoCentral)
                                .header(
                                                csrfContaCentral.getHeaderName(),
                                                csrfContaCentral.getToken()))
                                .andExpect(status().is3xxRedirection())
                                .andExpect(redirectedUrl("/inicio"));
                mvc.perform(get("/portal").session(sessaoCentral))
                                .andExpect(status().isOk())
                                .andExpect(content().string(org.hamcrest.Matchers.containsString(
                                                "Biblioteca Comunitária")))
                                .andExpect(content().string(org.hamcrest.Matchers.not(
                                                org.hamcrest.Matchers.containsString("Biblioteca Municipal"))))
                                .andExpect(content().string(org.hamcrest.Matchers.not(
                                                org.hamcrest.Matchers.containsString("Biblioteca Reservada"))));

                var contextoCentral = (org.springframework.security.core.context.SecurityContext) sessaoCentral
                                .getAttribute(
                                                HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY);
                assertNotNull(contextoCentral);
                assertTrue(contextoCentral.getAuthentication().getAuthorities().stream()
                                .anyMatch(autoridade -> autoridade.getAuthority().equals("ROLE_LEITOR")));

                String perfilNaNovaBiblioteca = jdbc.queryForObject("""
                                SELECT ub.perfil
                                  FROM usuario_biblioteca ub
                                  JOIN bibliotecas b ON b.id = ub.biblioteca_id
                                 WHERE ub.usuario_id = ? AND b.slug = ?
                                """,
                                String.class,
                                contaCentral.getId(),
                                "biblioteca-comunitaria");
                assertEquals("LEITOR", perfilNaNovaBiblioteca);

                mvc.perform(get("/bibliotecas/biblioteca-reservada/login"))
                                .andExpect(status().isNotFound());
                mvc.perform(post("/bibliotecas/biblioteca-reservada/acessar")
                                .session(sessaoCentral)
                                .header(
                                                csrfContaCentral.getHeaderName(),
                                                csrfContaCentral.getToken()))
                                .andExpect(status().isNotFound());
                mvc.perform(get("/bibliotecas/biblioteca-municipal/administracao"))
                                .andExpect(status().is3xxRedirection())
                                .andExpect(redirectedUrl("/login"));
        }

        @Test
        @Transactional
        void galeriaDeveListarPublicasSemExporBibliotecasPrivadasOuInativas()
                        throws Exception {
                jdbc.update("""
                                INSERT INTO bibliotecas (nome, slug, ativa, visibilidade, criado_em, atualizado_em)
                                VALUES ('Unidade restrita da galeria', 'galeria-restrita', TRUE,
                                        'PRIVADA', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                       ('Unidade inativa da galeria', 'galeria-inativa', FALSE,
                                        'PUBLICA', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
                                """);
                var resultado = mvc.perform(get("/portal/bibliotecas"))
                                .andExpect(status().isOk())
                                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers
                                                .model()
                                                .attributeDoesNotExist("configuracaoVisual", "identidadeVisual"))
                                .andReturn();
                String html = resultado.getResponse().getContentAsString();
                assertTrue(html.contains("Biblioteca Municipal"));
                assertTrue(html.contains("/css/bundles/galeria.min.css"));
                assertTrue(html.contains("/bibliotecas/biblioteca-municipal/acessar"));
                assertTrue(html.contains("gallery-details-biblioteca-municipal"));
                assertTrue(html.contains("name=\"_csrf\""));
                assertTrue(html.contains("Informações da biblioteca"));
                assertTrue(html.contains("Horário não informado"));
                assertFalse(html.contains("obras ativas"));
                assertTrue(html.contains("portal-footer__version"));
                assertFalse(html.contains("Unidade restrita da galeria"));
                assertFalse(html.contains("Unidade inativa da galeria"));
                assertFalse(html.contains("galeria-restrita"));
                assertFalse(html.contains("galeria-inativa"));
                assertFalse(html.contains("theme.css"));
                mvc.perform(get("/portal"))
                                .andExpect(status().isOk())
                                .andExpect(content().string(org.hamcrest.Matchers.containsString(
                                                "href=\"/portal/bibliotecas\"")));
        }

        @Test
        @Transactional
        void galeriaDeveEscaparMarcacaoPersistidaNosDadosPublicos() throws Exception {
                String nome = "<img src=x onerror=alert(1)>";
                String descricao = "<script>alert('galeria')</script>";
                jdbc.update("""
                                INSERT INTO bibliotecas (nome, slug, descricao, ativa, visibilidade,
                                        criado_em, atualizado_em)
                                VALUES (?, 'galeria-texto-seguro', ?, TRUE, 'PUBLICA',
                                        CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
                                """, nome, descricao);
                String html = mvc.perform(get("/portal/bibliotecas"))
                                .andExpect(status().isOk())
                                .andReturn().getResponse().getContentAsString();
                assertFalse(html.contains(nome));
                assertFalse(html.contains(descricao));
                assertTrue(html.contains("&lt;img"));
                assertTrue(html.contains("&lt;script&gt;"));
        }

        @Test
        void selecionarBibliotecaSemCsrfNaoDeveAlterarASessao() throws Exception {
                MockHttpSession sessao = new MockHttpSession();
                mvc.perform(post("/bibliotecas/biblioteca-municipal/acessar").session(sessao))
                                .andExpect(status().isForbidden());
                mvc.perform(get("/portal").session(sessao))
                                .andExpect(status().isOk())
                                .andExpect(content().string(org.hamcrest.Matchers.containsString(
                                                "Sua próxima biblioteca aparecerá aqui")));
        }

        @Test
        void paginasComIdentidadeVisualDevemRenderizar() throws Exception {
                mvc.perform(get("/inicio"))
                                .andExpect(status().isOk())
                                .andExpect(content().string(
                                                org.hamcrest.Matchers.containsString("/img/logo_generica.png")));
                mvc.perform(get("/login"))
                                .andExpect(status().isOk())
                                .andExpect(content().string(
                                                org.hamcrest.Matchers.containsString("<title>Pórtico | Login</title>")))
                                .andExpect(content().string(org.hamcrest.Matchers.not(
                                                org.hamcrest.Matchers.containsString(
                                                                "/css/components/theme.css"))));
                mvc.perform(get("/cadastro"))
                                .andExpect(status().isOk())
                                .andExpect(content().string(
                                                org.hamcrest.Matchers.containsString("<title>Pórtico | Cadastro</title>")))
                                .andExpect(content().string(org.hamcrest.Matchers.not(
                                                org.hamcrest.Matchers.containsString(
                                                                "/css/components/theme.css"))));

                var contexto = SecurityContextHolder.createEmptyContext();
                contexto.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                                "admin@biblioteca.gov.br",
                                "senha",
                                List.of(new SimpleGrantedAuthority("ROLE_ADMINISTRADOR"))));
                var sessao = new MockHttpSession();
                sessao.setAttribute(
                                HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY,
                                contexto);

                mvc.perform(get("/emprestimos").session(sessao))
                                .andExpect(status().isOk())
                                .andExpect(content().string(org.hamcrest.Matchers.containsString(
                                                "/img/logo_generica.png")));
                mvc.perform(get("/perfil").session(sessao))
                                .andExpect(status().isOk())
                                .andExpect(content()
                                                .string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString(
                                                                "id=\"avatarCropModal\""))));
        }

        @Test
        void visitanteDeveSerConvidadoAoCadastroNoCabecalho() throws Exception {
                String html = mvc.perform(get("/inicio"))
                                .andExpect(status().isOk())
                                .andReturn()
                                .getResponse()
                                .getContentAsString();
                List<LinkRenderizado> links = extrairLinks(html);

                long convitesAoCadastro = links.stream()
                                .filter(link -> link.href().equals("/cadastro"))
                                .filter(link -> link.texto().equals("Entrar"))
                                .count();

                assertEquals(2, convitesAoCadastro, "Desktop e mobile devem abrir o cadastro");
                assertFalse(links.stream()
                                .anyMatch(link -> link.href().equals("/login") && link.texto().equals("Entrar")));
        }

        @Test
        void changelogEVersaoDevemSerRenderizadosSomenteNoPortal() throws Exception {
                for (String rota : List.of("/", "/portal")) {
                        mvc.perform(get(rota))
                                        .andExpect(status().isOk())
                                        .andExpect(content().string(org.hamcrest.Matchers.containsString(
                                                        "id=\"releaseChangelog\"")))
                                        .andExpect(content().string(org.hamcrest.Matchers.containsString(
                                                        "data-release-version=\"" + versaoAplicacao + "\"")))
                                        .andExpect(content().string(org.hamcrest.Matchers.containsString(
                                                        "class=\"portal-footer__version\"")))
                                        .andExpect(content().string(org.hamcrest.Matchers.containsString(
                                                        "aria-label=\"Versão " + versaoAplicacao + "\"")))
                                        .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers
                                                        .model().attributeDoesNotExist(
                                                                        "configuracaoVisual", "identidadeVisual"));
                }
                for (String rota : List.of("/inicio", "/acervo", "/login", "/cadastro")) {
                        mvc.perform(get(rota))
                                        .andExpect(status().isOk())
                                        .andExpect(content().string(org.hamcrest.Matchers.not(
                                                        org.hamcrest.Matchers.containsString("releaseChangelog"))));
                }
        }

        @Test
        @Transactional
        void avataresDoPerfilDevemUsarAMesmaFotoResolvida() throws Exception {
                String email = "avatar-sincronizado@biblioteca.test";
                String foto = "/uploads/perfis/teste/avatar-sincronizado.png";
                Usuario usuario = new Usuario();
                usuario.setNomeUsuario("Avatar Sincronizado");
                usuario.setEmail(email);
                usuario.setSenha("senha-codificada-para-teste");
                usuario.setPerfil(PerfilUsuario.LEITOR);
                usuario.setAtivo(true);
                usuario.setFotoPerfilUrl(foto);
                usuario = usuarios.saveAndFlush(usuario);
                vinculos.garantirVinculoAtual(usuario);

                var contexto = SecurityContextHolder.createEmptyContext();
                contexto.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                                email,
                                "senha",
                                List.of(new SimpleGrantedAuthority("ROLE_LEITOR"))));
                var sessao = new MockHttpSession();
                sessao.setAttribute(
                                HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY,
                                contexto);

                String html = mvc.perform(get("/perfil").session(sessao))
                                .andExpect(status().isOk())
                                .andReturn()
                                .getResponse()
                                .getContentAsString();
                String atributoFoto = "src=\"" + foto + "\"";
                int ocorrencias = html.split(
                                java.util.regex.Pattern.quote(atributoFoto), -1).length - 1;

                assertEquals(
                                3,
                                ocorrencias,
                                "Avatar mobile, cabeçalho desktop e perfil devem usar a mesma foto");
                assertTrue(html.contains("id=\"profileAvatarImage\""));
        }

        private static List<LinkRenderizado> extrairLinks(String html) throws IOException {
                List<LinkRenderizado> links = new ArrayList<>();

                new ParserDelegator().parse(
                                new StringReader(html),
                                new HTMLEditorKit.ParserCallback() {
                                        private String href;
                                        private StringBuilder texto;

                                        @Override
                                        public void handleStartTag(
                                                        HTML.Tag tag,
                                                        MutableAttributeSet atributos,
                                                        int posicao) {
                                                if (tag == HTML.Tag.A) {
                                                        href = String.valueOf(
                                                                        atributos.getAttribute(HTML.Attribute.HREF));
                                                        texto = new StringBuilder();
                                                }
                                        }

                                        @Override
                                        public void handleText(char[] dados, int posicao) {
                                                if (texto != null) {
                                                        texto.append(dados).append(' ');
                                                }
                                        }

                                        @Override
                                        public void handleEndTag(HTML.Tag tag, int posicao) {
                                                if (tag == HTML.Tag.A && texto != null) {
                                                        links.add(new LinkRenderizado(
                                                                        href,
                                                                        texto.toString().trim().replaceAll("\\s+",
                                                                                        " ")));
                                                        href = null;
                                                        texto = null;
                                                }
                                        }
                                },
                                true);

                return links;
        }

        private record LinkRenderizado(String href, String texto) {
        }
}
