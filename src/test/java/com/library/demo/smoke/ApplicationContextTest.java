package com.library.demo.smoke;

import java.io.IOException;
import java.io.StringReader;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.Duration;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import javax.swing.text.MutableAttributeSet;
import javax.swing.text.html.HTML;
import javax.swing.text.html.HTMLEditorKit;
import javax.swing.text.html.parser.ParserDelegator;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.web.server.autoconfigure.ServerProperties;
import org.springframework.boot.autoconfigure.web.ErrorProperties;
import org.springframework.boot.autoconfigure.web.WebProperties;
import org.springframework.boot.web.server.servlet.Session.SessionTrackingMode;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.library.demo.acervo.compatibilidade.Obra;
import com.library.demo.acervo.dominio.Exemplar;
import com.library.demo.emprestimo.dominio.Emprestimo;
import com.library.demo.emprestimo.dominio.StatusEmprestimo;
import com.library.demo.emprestimo.persistencia.EmprestimoRepository;
import com.library.demo.catalogo.dominio.Edicao;
import com.library.demo.catalogo.dominio.TipoObra;
import com.library.demo.catalogo.aplicacao.dto.obra.ObraCriacaoRequest;
import com.library.demo.catalogo.persistencia.EdicaoRepository;
import com.library.demo.catalogo.persistencia.ObraBibliograficaRepository;
import com.library.demo.catalogo.aplicacao.CadastroCatalogoService;
import com.library.demo.acervo.compatibilidade.ObraService;
import com.library.demo.biblioteca.aplicacao.ServicoVinculoBiblioteca;
import com.library.demo.usuario.dominio.PerfilUsuario;
import com.library.demo.usuario.dominio.Usuario;
import com.library.demo.usuario.persistencia.UsuarioRepository;
import com.library.demo.usuario.seguranca.TarefaLimpezaTokensPersistentes;

/** Confere a inicialização e os fluxos integrados da aplicação com banco de teste e segurança ativa. */
@AutoConfigureMockMvc
@SpringBootTest(properties = {
                "spring.datasource.url=jdbc:h2:mem:biblioteca_test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
                "spring.datasource.driver-class-name=org.h2.Driver",
                "spring.datasource.username=sa",
                "spring.datasource.password=",
                "spring.jpa.hibernate.ddl-auto=validate",
                "spring.jpa.show-sql=false",
                "debug=false",
                "logging.level.root=WARN",
                "logging.level.org.hibernate.SQL=OFF",
                "spring.main.banner-mode=off",
                "spring.task.scheduling.enabled=false",
                "spring.security.oauth2.client.registration.google.client-id=test-client-id",
                "spring.security.oauth2.client.registration.google.client-secret=test-client-secret"
})
class ApplicationContextTest {

        @Autowired
        private MockMvc mvc;

        @Autowired
        private UsuarioRepository usuarios;

        @Autowired
        private ServicoVinculoBiblioteca vinculos;

        @Autowired
        private PasswordEncoder codificadorSenha;

        @Autowired
        private ObraService obras;

        @Autowired
        private CadastroCatalogoService catalogo;

        @Autowired
        private ObraBibliograficaRepository obrasBibliograficas;

        @Autowired
        private EdicaoRepository edicoes;

        @Autowired
        private JdbcTemplate jdbc;

        @Autowired
        private EmprestimoRepository emprestimos;

        @Autowired
        private TarefaLimpezaTokensPersistentes limpezaTokensPersistentes;

        @Autowired
        private ServerProperties propriedadesServidor;

        @Autowired
        private WebProperties propriedadesWeb;

        @PersistenceContext
        private EntityManager entityManager;

        @Value("${biblioteca.versao}")
        private String versaoAplicacao;

        @Test
        void flywayDeveAplicarTodasAsMigracoesAteV18() {
                Integer migracoesAplicadas = jdbc.queryForObject(
                                "select count(*) from \"flyway_schema_history\" "
                                                + "where \"success\" = true and \"version\" is not null",
                                Integer.class);
                String versaoAtual = jdbc.queryForObject(
                                "select \"version\" from \"flyway_schema_history\" "
                                                + "where \"success\" = true "
                                                + "order by \"installed_rank\" desc limit 1",
                                String.class);

                assertEquals(18, migracoesAplicadas);
                assertEquals("18", versaoAtual);
        }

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
        void configuracaoBaseDeveRestringirCookieESessao() {
                var propriedadesErro = propriedadesWeb.getError();
                assertEquals(ErrorProperties.IncludeAttribute.NEVER, propriedadesErro.getIncludeMessage());
                assertEquals(ErrorProperties.IncludeAttribute.NEVER, propriedadesErro.getIncludeStacktrace());
                assertEquals(ErrorProperties.IncludeAttribute.NEVER, propriedadesErro.getIncludeBindingErrors());
                assertFalse(propriedadesErro.isIncludeException());
                var sessao = propriedadesServidor.getServlet().getSession();
                var cookie = sessao.getCookie();

                assertEquals(Duration.ofMinutes(30), sessao.getTimeout());
                assertEquals(Set.of(SessionTrackingMode.COOKIE), sessao.getTrackingModes());
                assertEquals(Boolean.TRUE, cookie.getHttpOnly());
                assertEquals(Boolean.FALSE, cookie.getSecure());
                assertEquals("Lax", cookie.getSameSite().attributeValue());
        }

        @Test
        void respostasDevemRestringirScriptsEFormulariosSemBloquearOAuth() throws Exception {
                mvc.perform(get("/"))
                                .andExpect(status().isOk())
                                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                                .andExpect(header().string("X-Frame-Options", "DENY"))
                                .andExpect(header().string(
                                                "Referrer-Policy",
                                                "strict-origin-when-cross-origin"))
                                .andExpect(header().string(
                                                "Permissions-Policy",
                                                "camera=(), microphone=(), geolocation=(), payment=(), usb=()"))
                                .andExpect(header().string(
                                                "Content-Security-Policy-Report-Only",
                                                org.hamcrest.Matchers.allOf(
                                                                org.hamcrest.Matchers.containsString(
                                                                                "default-src 'self'"),
                                                                org.hamcrest.Matchers.containsString(
                                                                                "object-src 'none'"),
                                                                org.hamcrest.Matchers.containsString(
                                                                                "frame-ancestors 'none'"),
                                                                org.hamcrest.Matchers.containsString(
                                                                                "img-src 'self' data: blob:"),
                                                                org.hamcrest.Matchers.containsString(
                                                                                "https://*.googleusercontent.com"))))
                                .andExpect(header().string("Content-Security-Policy",
                                                "base-uri 'self'; object-src 'none'; frame-ancestors 'none'; "
                                                                + "script-src 'self' https://static.cloudflareinsights.com/beacon.min.js https://static.cloudflareinsights.com/beacon.min.js/; script-src-attr 'none'; "
                                                                + "form-action 'self' https://accounts.google.com"))
                                .andExpect(header().doesNotExist("Strict-Transport-Security"));

                mvc.perform(get("/").secure(true))
                                .andExpect(status().isOk())
                                .andExpect(header().string(
                                                "Strict-Transport-Security",
                                                "max-age=31536000"));
        }

        @Test
        @Transactional
        void loginLocalDeveUsarServicoDeUsuariosECodificadorConfigurados()
                        throws Exception {
                String email = "login-local@biblioteca.test";
                String senha = "Senha-segura-2026";
                Usuario usuario = new Usuario();
                usuario.setNomeUsuario("Login Local");
                usuario.setEmail(email);
                usuario.setSenha(codificadorSenha.encode(senha));
                usuario.setPerfil(PerfilUsuario.BIBLIOTECARIO);
                usuario.setAtivo(true);
                usuario = usuarios.saveAndFlush(usuario);
                vinculos.garantirVinculoAtual(usuario);
                entityManager.flush();

                MockHttpSession sessao = new MockHttpSession();
                var paginaLogin = mvc.perform(get("/login").session(sessao))
                                .andExpect(status().isOk())
                                .andReturn();
                var csrf = (CsrfToken) paginaLogin.getRequest().getAttribute("_csrf");
                assertNotNull(csrf);
                String identificadorSessaoAntesDoLogin = sessao.getId();

                var resultadoLogin = mvc.perform(post("/login")
                                .session(sessao)
                                .with(requisicao -> {
                                        requisicao.setRequestedSessionId(
                                                        identificadorSessaoAntesDoLogin);
                                        requisicao.setRequestedSessionIdValid(true);
                                        return requisicao;
                                })
                                .header(csrf.getHeaderName(), csrf.getToken())
                                .param("username", email)
                                .param("password", senha))
                                .andExpect(status().is3xxRedirection())
                                .andExpect(redirectedUrl("/portal"))
                                .andReturn();

                assertNotEquals(identificadorSessaoAntesDoLogin, sessao.getId());
                assertNull(resultadoLogin.getResponse().getCookie("BIBLIOTECA_LEMBRAR"));
                assertEquals(0, jdbc.queryForObject(
                                "select count(*) from persistent_logins where username = ?",
                                Integer.class,
                                email));

                var contexto = sessao.getAttribute(
                                HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY);
                assertNotNull(contexto);
                var seguranca = (org.springframework.security.core.context.SecurityContext) contexto;
                assertTrue(seguranca.getAuthentication().isAuthenticated());
                assertEquals(email, seguranca.getAuthentication().getName());
                assertTrue(seguranca.getAuthentication().getAuthorities().stream()
                                .anyMatch(autoridade -> autoridade.getAuthority().equals("ROLE_PORTAL")));
        }

        @Test
        @Transactional
        void lembrarMeDeveCriarCookieHttpOnlyETokenPersistente() throws Exception {
                String email = "login-lembrado@biblioteca.test";
                String senha = "Senha-segura-2026";
                Usuario usuario = new Usuario();
                usuario.setNomeUsuario("Login Lembrado");
                usuario.setEmail(email);
                usuario.setSenha(codificadorSenha.encode(senha));
                usuario.setPerfil(PerfilUsuario.LEITOR);
                usuario.setAtivo(true);
                usuario = usuarios.saveAndFlush(usuario);
                vinculos.garantirVinculoAtual(usuario);
                entityManager.flush();

                MockHttpSession sessao = new MockHttpSession();
                var paginaLogin = mvc.perform(get("/login").session(sessao))
                                .andExpect(status().isOk())
                                .andReturn();
                var csrf = (CsrfToken) paginaLogin.getRequest().getAttribute("_csrf");
                assertNotNull(csrf);

                var resultado = mvc.perform(post("/login")
                                .session(sessao)
                                .header(csrf.getHeaderName(), csrf.getToken())
                                .param("username", email)
                                .param("password", senha)
                                .param("remember-me", "true"))
                                .andExpect(status().is3xxRedirection())
                                .andExpect(redirectedUrl("/portal"))
                                .andReturn();

                var cookie = resultado.getResponse().getCookie("BIBLIOTECA_LEMBRAR");
                assertNotNull(cookie);
                assertTrue(cookie.isHttpOnly());
                assertEquals("/", cookie.getPath());
                assertEquals("Lax", cookie.getAttribute("SameSite"));
                assertTrue(cookie.getMaxAge() > 0);
                assertEquals(1, jdbc.queryForObject(
                                "select count(*) from persistent_logins where username = ?",
                                Integer.class,
                                email));

                mvc.perform(get("/api/usuarios/me").cookie(cookie))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.email").value(email));

                var paginaAutenticada = mvc.perform(get("/").session(sessao))
                                .andExpect(status().isOk())
                                .andReturn();
                var csrfLogout = (CsrfToken) paginaAutenticada.getRequest()
                                .getAttribute("_csrf");
                assertNotNull(csrfLogout);

                var resultadoLogout = mvc.perform(post("/logout")
                                .session(sessao)
                                .cookie(cookie)
                                .header(csrfLogout.getHeaderName(), csrfLogout.getToken()))
                                .andExpect(status().is3xxRedirection())
                                .andExpect(redirectedUrl("/portal"))
                                .andReturn();

                var cookieRememberMeRemovido = resultadoLogout.getResponse()
                                .getCookie("BIBLIOTECA_LEMBRAR");
                var cookieSessaoRemovido = resultadoLogout.getResponse()
                                .getCookie("JSESSIONID");
                assertNotNull(cookieRememberMeRemovido);
                assertEquals(0, cookieRememberMeRemovido.getMaxAge());
                assertNotNull(cookieSessaoRemovido);
                assertEquals(0, cookieSessaoRemovido.getMaxAge());
                assertTrue(sessao.isInvalid());
                assertEquals(0, jdbc.queryForObject(
                                "select count(*) from persistent_logins where username = ?",
                                Integer.class,
                                email));
        }

        @Test
        @Transactional
        void limpezaRememberMeDeveRemoverSomenteTokensVencidos() {
                jdbc.update("""
                                INSERT INTO persistent_logins (username, series, token, last_used)
                                VALUES (?, ?, ?, ?)
                                """,
                                "token-vencido@biblioteca.test",
                                "serie-vencida",
                                "token-vencido",
                                Timestamp.from(Instant.now().minus(15, ChronoUnit.DAYS)));
                jdbc.update("""
                                INSERT INTO persistent_logins (username, series, token, last_used)
                                VALUES (?, ?, ?, ?)
                                """,
                                "token-valido@biblioteca.test",
                                "serie-valida",
                                "token-valido",
                                Timestamp.from(Instant.now()));

                limpezaTokensPersistentes.removerExpirados();

                assertEquals(0, jdbc.queryForObject(
                                "select count(*) from persistent_logins where series = ?",
                                Integer.class,
                                "serie-vencida"));
                assertEquals(1, jdbc.queryForObject(
                                "select count(*) from persistent_logins where series = ?",
                                Integer.class,
                                "serie-valida"));
        }

        @Test
        @Transactional
        void usuarioSuspensoDeveEntrarEConsultarPerfilSemCriarReserva()
                        throws Exception {
                String email = "usuario-suspenso@biblioteca.test";
                String senha = "Senha-segura-2026";
                Usuario usuario = new Usuario();
                usuario.setNomeUsuario("Usuário Suspenso");
                usuario.setEmail(email);
                usuario.setSenha(codificadorSenha.encode(senha));
                usuario.setPerfil(PerfilUsuario.LEITOR);
                usuario.setAtivo(true);
                usuario = usuarios.saveAndFlush(usuario);
                var vinculo = vinculos.garantirVinculoAtual(usuario);
                vinculo.desativar();
                entityManager.flush();

                MockHttpSession sessao = new MockHttpSession();
                var paginaLogin = mvc.perform(get("/login").session(sessao))
                                .andExpect(status().isOk())
                                .andReturn();
                var csrfLogin = (CsrfToken) paginaLogin.getRequest().getAttribute("_csrf");
                assertNotNull(csrfLogin);

                mvc.perform(post("/login")
                                .session(sessao)
                                .header(csrfLogin.getHeaderName(), csrfLogin.getToken())
                                .param("username", email)
                                .param("password", senha))
                                .andExpect(status().is3xxRedirection())
                                .andExpect(redirectedUrl("/portal"));

                var portalSuspenso = mvc.perform(get("/portal").session(sessao)).andReturn();
                var tokenEntrada = (CsrfToken) portalSuspenso.getRequest().getAttribute("_csrf");
                mvc.perform(post("/bibliotecas/biblioteca-municipal/acessar").session(sessao)
                                .header(tokenEntrada.getHeaderName(), tokenEntrada.getToken()))
                                .andExpect(redirectedUrl("/inicio"));

                var contexto = (org.springframework.security.core.context.SecurityContext) sessao.getAttribute(
                                HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY);
                assertNotNull(contexto);
                assertTrue(contexto.getAuthentication().getAuthorities().stream()
                                .anyMatch(autoridade -> autoridade.getAuthority().equals("ROLE_SUSPENSO")));

                var paginaPerfil = mvc.perform(get("/perfil").session(sessao))
                                .andExpect(status().isOk())
                                .andReturn();
                var csrfPerfil = (CsrfToken) paginaPerfil.getRequest().getAttribute("_csrf");
                assertNotNull(csrfPerfil);

                mvc.perform(get("/api/reservas/minhas").session(sessao))
                                .andExpect(status().isOk());
                mvc.perform(post("/api/reservas")
                                .session(sessao)
                                .header(csrfPerfil.getHeaderName(), csrfPerfil.getToken())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"obraId\":1}"))
                                .andExpect(status().isForbidden());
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
        @Transactional
        void cadastroCentralEEntradaPublicaDevemManterPerfilLeitor() throws Exception {
                MockHttpSession sessao = new MockHttpSession();
                var paginaCadastro = mvc.perform(get("/cadastro").session(sessao))
                                .andExpect(status().isOk()).andReturn();
                var csrfCadastro = (CsrfToken) paginaCadastro.getRequest().getAttribute("_csrf");
                assertNotNull(csrfCadastro);
                mvc.perform(post("/api/usuarios").session(sessao)
                                .header(csrfCadastro.getHeaderName(), csrfCadastro.getToken())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                                {"nomeUsuario":"Leitor do Portal",
                                                 "email":"leitor-release@biblioteca.test",
                                                 "senha":"Senha-segura-2026", "perfil":"ADMINISTRADOR"}
                                                """))
                                .andExpect(status().isCreated())
                                .andExpect(jsonPath("$.perfil").value("LEITOR"));
                assertEquals(0, jdbc.queryForObject("""
                                select count(*) from usuario_biblioteca v join usuarios u on u.id = v.usuario_id
                                where u.email = 'leitor-release@biblioteca.test'
                                """, Integer.class));
                mvc.perform(post("/login").session(sessao)
                                .header(csrfCadastro.getHeaderName(), csrfCadastro.getToken())
                                .param("username", "leitor-release@biblioteca.test")
                                .param("password", "Senha-segura-2026"))
                                .andExpect(redirectedUrl("/portal"));
                assertEquals(0, jdbc.queryForObject("""
                                select count(*) from usuario_biblioteca v join usuarios u on u.id = v.usuario_id
                                where u.email = 'leitor-release@biblioteca.test'
                                """, Integer.class));
                var portal = mvc.perform(get("/portal").session(sessao))
                                .andExpect(status().isOk()).andReturn();
                var csrfPortal = (CsrfToken) portal.getRequest().getAttribute("_csrf");
                assertNotNull(csrfPortal);
                mvc.perform(post("/bibliotecas/biblioteca-municipal/acessar").session(sessao)
                                .header(csrfPortal.getHeaderName(), csrfPortal.getToken()))
                                .andExpect(redirectedUrl("/inicio"));
                var contexto = (org.springframework.security.core.context.SecurityContext) sessao
                                .getAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY);
                assertNotNull(contexto);
                assertEquals(List.of("ROLE_LEITOR"), contexto.getAuthentication().getAuthorities()
                                .stream().map(autoridade -> autoridade.getAuthority()).toList());
                assertEquals("LEITOR", jdbc.queryForObject("""
                                SELECT ub.perfil FROM usuario_biblioteca ub
                                JOIN usuarios u ON u.id = ub.usuario_id
                                JOIN bibliotecas b ON b.id = ub.biblioteca_id
                                WHERE u.email = ? AND b.slug = ?
                                """, String.class, "leitor-release@biblioteca.test", "biblioteca-municipal"));

                mvc.perform(post("/bibliotecas/sair").session(sessao))
                                .andExpect(status().isForbidden());
                var paginaSaida = mvc.perform(get("/portal").session(sessao)).andReturn();
                var csrfSaida = (CsrfToken) paginaSaida.getRequest().getAttribute("_csrf");
                mvc.perform(post("/bibliotecas/sair").session(sessao)
                                .header(csrfSaida.getHeaderName(), csrfSaida.getToken()))
                                .andExpect(redirectedUrl("/portal"));
                mvc.perform(get("/portal").session(sessao))
                                .andExpect(status().isOk())
                                .andExpect(content().string(org.hamcrest.Matchers
                                                .containsString("leitor-release@biblioteca.test")));
                var depoisDaSaida = (org.springframework.security.core.context.SecurityContext) sessao
                                .getAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY);
                assertTrue(depoisDaSaida.getAuthentication().isAuthenticated());
                assertEquals(List.of("ROLE_PORTAL"), depoisDaSaida.getAuthentication().getAuthorities()
                                .stream().map(autoridade -> autoridade.getAuthority()).toList());
                mvc.perform(get("/usuarios").session(sessao)).andExpect(status().isForbidden());
        }

        @Test
        @Transactional
        void removerVinculoDeveApagarHistoricoLocalEPreservarIdentidadeEOutraBiblioteca() throws Exception {
                Usuario administrador = criarContaDoPortal("Gestor da remoção", "gestor-remocao@portal.test",
                                PerfilUsuario.ADMINISTRADOR);
                vinculos.garantirVinculoAtual(administrador);
                Usuario leitor = criarContaDoPortal("Leitor da remoção", "leitor-remocao@portal.test",
                                PerfilUsuario.LEITOR);
                leitor.setFotoPerfilUrl("/uploads/perfis/foto-preservada.png");
                usuarios.saveAndFlush(leitor);
                vinculos.garantirVinculoAtual(leitor);
                Usuario somentePortal = criarContaDoPortal("Somente portal", "somente-portal@portal.test",
                                PerfilUsuario.LEITOR);
                jdbc.update("""
                                insert into bibliotecas (nome, slug, ativa, visibilidade, criado_em, atualizado_em)
                                values ('Outra unidade', 'outra-unidade-remocao', TRUE, 'PUBLICA', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
                                """);
                Long outraBiblioteca = jdbc.queryForObject(
                                "select id from bibliotecas where slug = 'outra-unidade-remocao'", Long.class);
                jdbc.update("""
                                insert into usuario_biblioteca (usuario_id, biblioteca_id, perfil, ativo, criado_em, atualizado_em)
                                values (?, ?, 'LEITOR', TRUE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
                                """,
                                leitor.getId(), outraBiblioteca);

                Obra obra = new Obra();
                obra.setTitulo("Histórico removível");
                obra = obras.salvarComRelacionamentos(obra, "Autor", "Teste", null);
                Exemplar exemplar = entityManager.createQuery(
                                "select e from Exemplar e where e.registroAcervo.obraLegada.id = :obraId",
                                Exemplar.class)
                                .setParameter("obraId", obra.getId()).getResultList().getFirst();
                var agora = java.time.LocalDateTime.now();
                var reserva = com.library.demo.reserva.dominio.Reserva.builder()
                                .usuario(leitor).obra(obra).registroAcervo(exemplar.getRegistroAcervo()).build();
                reserva.aprovar(agora, agora.plusDays(2));
                reserva.marcarComoAtendida(agora);
                entityManager.persist(reserva);
                Emprestimo emprestimo = new Emprestimo();
                emprestimo.vincularAoAcervo(obra, exemplar.getRegistroAcervo(), exemplar);
                emprestimo.setUsuario(leitor);
                emprestimo.vincularAReserva(reserva);
                emprestimo.setDataEmprestimo(LocalDate.now().minusDays(10));
                emprestimo.setDataDevolucaoPrevista(LocalDate.now());
                emprestimo.setDataDevolucaoReal(LocalDate.now());
                emprestimo.setStatus(StatusEmprestimo.DEVOLVIDO);
                emprestimos.saveAndFlush(emprestimo);
                var renovacao = new com.library.demo.emprestimo.dominio.SolicitacaoRenovacao(emprestimo,
                                agora.minusDays(5));
                renovacao.rejeitar("Teste encerrado", agora);
                entityManager.persist(renovacao);
                var alteracao = new com.library.demo.usuario.dominio.HistoricoGestaoUsuario(obra.getBiblioteca(),
                                leitor,
                                administrador, com.library.demo.usuario.dominio.TipoAlteracaoGestaoUsuario.STATUS,
                                "true", "false");
                entityManager.persist(alteracao);
                entityManager.flush();

                // Pendências e histórico da outra instituição não impedem a remoção local.
                Obra outraObra = new Obra();
                outraObra.setTitulo("Acervo da outra unidade");
                outraObra.associarBiblioteca(entityManager.find(
                                com.library.demo.biblioteca.dominio.Biblioteca.class, outraBiblioteca));
                entityManager.persist(outraObra);
                var outroRegistro = com.library.demo.acervo.dominio.RegistroAcervo.vincular(
                                outraObra, exemplar.getRegistroAcervo().getEdicao());
                entityManager.persist(outroRegistro);
                var outroExemplar = Exemplar.inicialDe(outroRegistro, "OUTRA-UNIDADE-REMOVER",
                                com.library.demo.acervo.compatibilidade.StatusObra.DISPONIVEL);
                entityManager.persist(outroExemplar);
                var reservaExterna = com.library.demo.reserva.dominio.Reserva.builder()
                                .usuario(leitor).obra(outraObra).registroAcervo(outroRegistro).build();
                entityManager.persist(reservaExterna);
                Emprestimo emprestimoExterno = new Emprestimo();
                emprestimoExterno.vincularAoAcervo(outraObra, outroRegistro, outroExemplar);
                emprestimoExterno.setUsuario(leitor);
                emprestimoExterno.setDataEmprestimo(LocalDate.now().minusDays(5));
                emprestimoExterno.setDataDevolucaoPrevista(LocalDate.now());
                // O empréstimo ativo é de outra biblioteca e deve ser preservado.
                emprestimos.saveAndFlush(emprestimoExterno);

                var sessao = sessaoComPapel(administrador.getEmail(), "ROLE_ADMINISTRADOR");
                mvc.perform(get("/api/gestao/usuarios").param("busca", "portal.test").session(sessao))
                                .andExpect(jsonPath("$.itens[?(@.email == 'somente-portal@portal.test')]")
                                                .doesNotExist())
                                .andExpect(jsonPath("$.itens[?(@.email == 'leitor-remocao@portal.test')]").exists());
                var pagina = mvc.perform(get("/usuarios").session(sessao)).andReturn();
                var csrf = (CsrfToken) pagina.getRequest().getAttribute("_csrf");
                mvc.perform(delete("/api/gestao/usuarios/{id}", leitor.getId()).session(sessao)
                                .header(csrf.getHeaderName(), csrf.getToken())).andExpect(status().isNoContent());
                entityManager.clear();
                assertTrue(usuarios.findById(somentePortal.getId()).isPresent());
                assertEquals("/uploads/perfis/foto-preservada.png",
                                usuarios.findById(leitor.getId()).orElseThrow().getFotoPerfilUrl());
                assertEquals(1, jdbc.queryForObject(
                                "select count(*) from usuario_biblioteca where usuario_id = ? and biblioteca_id = ?",
                                Integer.class, leitor.getId(), outraBiblioteca));
                assertTrue(emprestimos.findById(emprestimoExterno.getId()).isPresent());
                assertEquals(1, jdbc.queryForObject("select count(*) from reservas where id = ? and biblioteca_id = ?",
                                Integer.class, reservaExterna.getId(), outraBiblioteca));
                for (String tabela : List.of("emprestimos", "reservas", "historico_gestao_usuarios")) {
                        assertEquals(0, jdbc.queryForObject(
                                        "select count(*) from " + tabela
                                                        + " where usuario_id = ? and biblioteca_id = ?",
                                        Integer.class, leitor.getId(), obra.getBiblioteca().getId()));
                }
                assertEquals(0, jdbc.queryForObject(
                                "select count(*) from solicitacoes_renovacao where emprestimo_id = ?",
                                Integer.class, emprestimo.getId()));
                mvc.perform(get("/api/gestao/usuarios").session(sessao))
                                .andExpect(jsonPath("$.itens[?(@.email == 'leitor-remocao@portal.test')]")
                                                .doesNotExist());
        }

        private Usuario criarContaDoPortal(String nome, String email, PerfilUsuario perfil) {
                Usuario usuario = new Usuario();
                usuario.setNomeUsuario(nome);
                usuario.setEmail(email);
                usuario.setSenha(codificadorSenha.encode("Senha-segura-2026"));
                usuario.setPerfil(perfil);
                usuario.setAtivo(true);
                return usuarios.saveAndFlush(usuario);
        }

        @Test
        @Transactional
        void filaMensalDevePreservarHistoricoEIsolarBiblioteca() {
                Obra obra = new Obra();
                obra.setTitulo("Acervo da fila mensal");
                obra = obras.salvarComRelacionamentos(obra, "Autor", "Teste", null);
                Exemplar exemplar = entityManager.createQuery(
                                "select e from Exemplar e where e.registroAcervo.obraLegada.id = :obraId",
                                Exemplar.class).setParameter("obraId", obra.getId())
                                .getResultList().getFirst();
                Usuario usuario = new Usuario();
                usuario.setNomeUsuario("Leitor da fila mensal");
                usuario.setEmail("fila-mensal@biblioteca.test");
                usuario.setSenha("senha-codificada-para-teste");
                usuario.setPerfil(PerfilUsuario.LEITOR);
                usuario.setAtivo(true);
                usuario = usuarios.saveAndFlush(usuario);

                LocalDate janeiro = LocalDate.of(2027, 1, 1);
                List<Emprestimo> historico = new ArrayList<>();
                for (LocalDate data : List.of(janeiro.minusDays(1), janeiro,
                                janeiro.plusMonths(1).minusDays(1), janeiro.plusMonths(1))) {
                        Emprestimo registro = new Emprestimo();
                        registro.vincularAoAcervo(obra, exemplar.getRegistroAcervo(), exemplar);
                        registro.setUsuario(usuario);
                        registro.setDataEmprestimo(janeiro.minusMonths(2));
                        registro.setDataDevolucaoPrevista(janeiro);
                        registro.setStatus(StatusEmprestimo.DEVOLVIDO);
                        registro.setDataDevolucaoReal(data);
                        historico.add(emprestimos.save(registro));
                }
                Emprestimo ativo = new Emprestimo();
                ativo.vincularAoAcervo(obra, exemplar.getRegistroAcervo(), exemplar);
                ativo.setUsuario(usuario);
                ativo.setDataEmprestimo(janeiro.minusMonths(2));
                ativo.setDataDevolucaoPrevista(janeiro.minusDays(10));
                ativo = emprestimos.saveAndFlush(ativo);
                Long bibliotecaId = obra.getBiblioteca().getId();

                var fila = emprestimos.consultarFilaAdministrativa(
                                bibliotecaId, StatusEmprestimo.ATIVO, janeiro, janeiro.plusMonths(1));
                assertEquals(Set.of(ativo.getId(), historico.get(1).getId(),
                                historico.get(2).getId()),
                                fila.stream().map(emprestimo -> emprestimo.getId())
                                                .collect(java.util.stream.Collectors.toSet()));
                assertTrue(emprestimos.consultarFilaAdministrativa(
                                bibliotecaId + 1000, StatusEmprestimo.ATIVO,
                                janeiro, janeiro.plusMonths(1)).isEmpty());
                var fevereiro = emprestimos.consultarFilaAdministrativa(
                                bibliotecaId, StatusEmprestimo.ATIVO,
                                janeiro.plusMonths(1), janeiro.plusMonths(2));
                assertEquals(Set.of(ativo.getId(), historico.get(3).getId()),
                                fevereiro.stream().map(emprestimo -> emprestimo.getId())
                                                .collect(java.util.stream.Collectors.toSet()));
                assertEquals(5, emprestimos
                                .findDistinctByUsuarioIdAndBibliotecaIdOrderByDataEmprestimoDescIdDesc(
                                                usuario.getId(), bibliotecaId)
                                .size());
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
                                                org.hamcrest.Matchers.containsString("Portal de Bibliotecas")))
                                .andExpect(content().string(org.hamcrest.Matchers.not(
                                                org.hamcrest.Matchers.containsString(
                                                                "/css/components/theme.css"))));
                mvc.perform(get("/cadastro"))
                                .andExpect(status().isOk())
                                .andExpect(content().string(
                                                org.hamcrest.Matchers.containsString("Portal de Bibliotecas")))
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
        void repositorioDeveRenderizarPrimeiraObraComRelacionamentos() throws Exception {
                Obra obra = new Obra();
                obra.setTitulo("Primeira obra oficial");
                obra.setEdicao("2ª edição");
                obra = obras.salvarComRelacionamentos(
                                obra,
                                "Machado de Assis",
                                "Literatura brasileira",
                                null);

                var contexto = SecurityContextHolder.createEmptyContext();
                contexto.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                                "admin@biblioteca.gov.br",
                                "senha",
                                List.of(new SimpleGrantedAuthority("ROLE_ADMINISTRADOR"))));
                var sessao = new MockHttpSession();
                sessao.setAttribute(
                                HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY,
                                contexto);

                try {
                        mvc.perform(get("/repositorio").session(sessao))
                                        .andExpect(status().isOk())
                                        .andExpect(content().string(org.hamcrest.Matchers.containsString(
                                                        "Primeira obra oficial")))
                                        .andExpect(content().string(org.hamcrest.Matchers.containsString(
                                                        "Machado de Assis")))
                                        .andExpect(content().string(org.hamcrest.Matchers.containsString(
                                                        "Literatura brasileira")))
                                        .andExpect(content().string(org.hamcrest.Matchers.containsString(
                                                        "id=\"catalogoBusca\"")))
                                        .andExpect(content().string(org.hamcrest.Matchers.containsString(
                                                        "id=\"catalogoDisclosure\"")))
                                        .andExpect(content().string(org.hamcrest.Matchers.matchesPattern(
                                                        "(?s).*id=\"dadosGeraisDisclosure\"\\s+open.*")))
                                        .andExpect(content().string(org.hamcrest.Matchers.containsString(
                                                        "id=\"edicaoDisclosure\"")))
                                        .andExpect(content().string(org.hamcrest.Matchers.containsString(
                                                        "id=\"midiaDisclosure\"")))
                                        .andExpect(content().string(org.hamcrest.Matchers.containsString(
                                                        "id=\"exemplarDisclosure\"")))
                                        .andExpect(content().string(org.hamcrest.Matchers.containsString(
                                                        "Remover seleção")))
                                        .andExpect(content().string(org.hamcrest.Matchers.containsString(
                                                        "Obra-base do cadastro atual")))
                                        .andExpect(content().string(org.hamcrest.Matchers.containsString(
                                                        "class=\"obra-form__scroll\"")))
                                        .andExpect(content().string(org.hamcrest.Matchers.containsString(
                                                        "id=\"salvarObra\"")))
                                        .andExpect(content().string(org.hamcrest.Matchers.containsString(
                                                        "Edição: 2ª edição")))
                                        .andExpect(content().string(org.hamcrest.Matchers.not(
                                                        org.hamcrest.Matchers
                                                                        .containsString("Observações do exemplar"))))
                                        .andExpect(content().string(org.hamcrest.Matchers.containsString(
                                                        "id=\"codigoTombo\"")))
                                        .andExpect(content().string(org.hamcrest.Matchers.containsString(
                                                        "/js/acervo/repositorio.js")));
                } finally {
                        obras.deletar(obra.getId());
                }
        }

        @Test
        @Transactional
        void repositorioDeveCadastrarObraEdicaoEExemplarManualmente() throws Exception {
                var contexto = SecurityContextHolder.createEmptyContext();
                contexto.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                                "admin@biblioteca.gov.br",
                                "senha",
                                List.of(new SimpleGrantedAuthority("ROLE_ADMINISTRADOR"))));
                var sessao = new MockHttpSession();
                sessao.setAttribute(
                                HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY,
                                contexto);
                var carregamento = mvc.perform(get("/repositorio").session(sessao))
                                .andExpect(status().isOk())
                                .andReturn();
                var csrf = (CsrfToken) carregamento.getRequest().getAttribute("_csrf");
                assertNotNull(csrf);

                mvc.perform(post("/repositorio/salvar")
                                .session(sessao)
                                .header(csrf.getHeaderName(), csrf.getToken())
                                .param("titulo", "Cadastro completo pelo repositório")
                                .param("subtitulo", "Subtítulo do cadastro")
                                .param("descricao", "Descrição do item cadastrado")
                                .param("tipo", "LIVRO")
                                .param("autorNomes", "Autora de Teste")
                                .param("categoriasNomes", "Categoria de Teste")
                                .param("anoPublicacao", "2024")
                                .param("isbn", "978-85-12345-67-8")
                                .param("edicao", "3ª edição")
                                .param("volume", "2")
                                .param("idioma", "Português")
                                .param("quantidadePaginas", "352")
                                .param("editora", "Editora de Teste")
                                .param("codigoCdu", "82-31")
                                .param("codigoTombo", "TOMBO-FORM-2026")
                                .param("condicao", "REGULAR")
                                .param("localizacao", "Estante de integração")
                                .param("observacoes", "Exemplar conferido"))
                                .andExpect(status().is3xxRedirection());

                var itemCriado = jdbc.queryForMap("""
                                select obra.subtitulo,
                                       obra.descricao,
                                       edicao.ano_publicacao,
                                       edicao.editora,
                                       edicao.edicao,
                                       edicao.volume_legado,
                                       edicao.idioma,
                                       edicao.quantidade_paginas,
                                       registro.codigo_cdu,
                                       exemplar.codigo_tombo,
                                       exemplar.condicao,
                                       exemplar.localizacao,
                                       exemplar.observacoes
                                from exemplares exemplar
                                join registros_acervo registro
                                  on registro.id = exemplar.registro_acervo_id
                                join edicoes edicao
                                  on edicao.id = registro.edicao_id
                                join obras_bibliograficas obra
                                  on obra.id = edicao.obra_bibliografica_id
                                where obra.titulo = ?
                                """,
                                "Cadastro completo pelo repositório");
                assertEquals("Subtítulo do cadastro", itemCriado.get("SUBTITULO"));
                assertEquals("Descrição do item cadastrado", itemCriado.get("DESCRICAO"));
                assertEquals(2024, ((Number) itemCriado.get("ANO_PUBLICACAO")).intValue());
                assertEquals("Editora de Teste", itemCriado.get("EDITORA"));
                assertEquals("3ª edição", itemCriado.get("EDICAO"));
                assertEquals("2", itemCriado.get("VOLUME_LEGADO"));
                assertEquals("Português", itemCriado.get("IDIOMA"));
                assertEquals(352, ((Number) itemCriado.get("QUANTIDADE_PAGINAS")).intValue());
                assertEquals("82-31", itemCriado.get("CODIGO_CDU"));
                assertEquals("TOMBO-FORM-2026", itemCriado.get("CODIGO_TOMBO"));
                assertEquals("REGULAR", itemCriado.get("CONDICAO"));
                assertEquals("Estante de integração", itemCriado.get("LOCALIZACAO"));
                assertEquals("Exemplar conferido", itemCriado.get("OBSERVACOES"));

                mvc.perform(get("/api/admin/acervo/obras-bibliograficas")
                                .session(sessao)
                                .param("termo", "Cadastro completo"))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.totalItens").value(1))
                                .andExpect(jsonPath("$.itens[0].titulo")
                                                .value("Cadastro completo pelo repositório"))
                                .andExpect(jsonPath("$.itens[0].autores[0]")
                                                .value("Autora de Teste"))
                                .andExpect(jsonPath("$.itens[0].categorias[0]")
                                                .value("Categoria de Teste"));
        }

        @Test
        @Transactional
        void catalogoDeveManterOrdenacaoEstavelPorTitulo() throws Exception {
                catalogo.cadastrar(new ObraCriacaoRequest(
                                "Ordenacao catalogo Z",
                                null,
                                null,
                                TipoObra.LIVRO,
                                List.of(),
                                List.of()));
                catalogo.cadastrar(new ObraCriacaoRequest(
                                "Ordenacao catalogo A",
                                null,
                                null,
                                TipoObra.LIVRO,
                                List.of(),
                                List.of()));

                var contexto = SecurityContextHolder.createEmptyContext();
                contexto.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                                "admin@biblioteca.gov.br",
                                "senha",
                                List.of(new SimpleGrantedAuthority("ROLE_ADMINISTRADOR"))));
                var sessao = new MockHttpSession();
                sessao.setAttribute(
                                HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY,
                                contexto);

                mvc.perform(get("/api/admin/acervo/obras-bibliograficas")
                                .session(sessao)
                                .param("termo", "Ordenacao catalogo"))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.totalItens").value(2))
                                .andExpect(jsonPath("$.itens[0].titulo")
                                                .value("Ordenacao catalogo A"))
                                .andExpect(jsonPath("$.itens[1].titulo")
                                                .value("Ordenacao catalogo Z"));
        }

        @Test
        void repositorioDeveReverterCadastroQuandoTomboJaExiste() throws Exception {
                Obra existente = new Obra();
                existente.setTitulo("Item que reserva o tombo");
                existente = obras.salvarComRelacionamentos(
                                existente,
                                "Autora Existente",
                                "Categoria Existente",
                                null);
                String tomboExistente = "LEGADO-" + existente.getId();

                var contexto = SecurityContextHolder.createEmptyContext();
                contexto.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                                "admin@biblioteca.gov.br",
                                "senha",
                                List.of(new SimpleGrantedAuthority("ROLE_ADMINISTRADOR"))));
                var sessao = new MockHttpSession();
                sessao.setAttribute(
                                HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY,
                                contexto);

                try {
                        var carregamento = mvc.perform(get("/repositorio").session(sessao))
                                        .andExpect(status().isOk())
                                        .andReturn();
                        var csrf = (CsrfToken) carregamento.getRequest().getAttribute("_csrf");
                        assertNotNull(csrf);

                        mvc.perform(post("/repositorio/salvar")
                                        .session(sessao)
                                        .header(csrf.getHeaderName(), csrf.getToken())
                                        .param("titulo", "Cadastro que deve ser revertido")
                                        .param("tipo", "LIVRO")
                                        .param("codigoTombo", tomboExistente)
                                        .param("condicao", "BOM"))
                                        .andExpect(status().is3xxRedirection())
                                        .andExpect(flash().attribute(
                                                        "mensagemErro",
                                                        "Já existe um exemplar com este código de tombo na biblioteca ativa."));

                        assertEquals(0, jdbc.queryForObject(
                                        "select count(*) from obras where titulo = ?",
                                        Integer.class,
                                        "Cadastro que deve ser revertido"));
                        assertEquals(0, jdbc.queryForObject(
                                        "select count(*) from obras_bibliograficas where titulo = ?",
                                        Integer.class,
                                        "Cadastro que deve ser revertido"));
                } finally {
                        obras.deletar(existente.getId());
                }
        }

        @Test
        @Transactional
        void repositorioDeveReutilizarObraEEdicaoDoCatalogo() throws Exception {
                var obraCatalogo = catalogo.cadastrar(new ObraCriacaoRequest(
                                "Obra compartilhada para seleção",
                                "Subtítulo preservado",
                                "Descrição compartilhada",
                                TipoObra.LIVRO,
                                List.of("Autora Compartilhada"),
                                List.of("Referência")));
                var bibliografica = obrasBibliograficas.findById(obraCatalogo.id()).orElseThrow();
                var edicao = edicoes.save(Edicao.nova(
                                bibliografica,
                                2025,
                                "Editora Compartilhada",
                                "978-85-7654-321-0",
                                "1ª edição",
                                "Volume único",
                                "Português",
                                320));
                var contexto = SecurityContextHolder.createEmptyContext();
                contexto.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                                "admin@biblioteca.gov.br",
                                "senha",
                                List.of(new SimpleGrantedAuthority("ROLE_ADMINISTRADOR"))));
                var sessao = new MockHttpSession();
                sessao.setAttribute(
                                HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY,
                                contexto);
                var carregamento = mvc.perform(get("/repositorio").session(sessao))
                                .andExpect(status().isOk())
                                .andReturn();
                var csrf = (CsrfToken) carregamento.getRequest().getAttribute("_csrf");
                assertNotNull(csrf);

                mvc.perform(post("/repositorio/salvar")
                                .session(sessao)
                                .header(csrf.getHeaderName(), csrf.getToken())
                                .param("obraBibliograficaId", obraCatalogo.id().toString())
                                .param("edicaoCatalogoId", edicao.getId().toString())
                                .param("codigoCdu", "02")
                                .param("codigoTombo", "TOMBO-CATALOGO-2026")
                                .param("condicao", "BOM"))
                                .andExpect(status().is3xxRedirection());

                Integer vinculos = jdbc.queryForObject("""
                                select count(*)
                                from registros_acervo registro
                                join obras obra on obra.id = registro.obra_legada_id
                                join exemplares exemplar
                                  on exemplar.registro_acervo_id = registro.id
                                where registro.edicao_id = ?
                                  and obra.titulo = ?
                                  and obra.isbn = ?
                                  and exemplar.codigo_tombo = ?
                                """,
                                Integer.class,
                                edicao.getId(),
                                "Obra compartilhada para seleção",
                                "978-85-7654-321-0",
                                "TOMBO-CATALOGO-2026");
                assertEquals(1, vinculos);
        }

        @Test
        void edicaoDeveSerRevertidaQuandoNovoTomboJaExiste() throws Exception {
                Obra primeira = new Obra();
                primeira.setTitulo("Primeiro item para conflito de edição");
                primeira = obras.salvarComRelacionamentos(
                                primeira,
                                "Autora Um",
                                "Categoria Um",
                                null);
                Obra segunda = new Obra();
                segunda.setTitulo("Segundo item antes do conflito");
                segunda = obras.salvarComRelacionamentos(
                                segunda,
                                "Autora Dois",
                                "Categoria Dois",
                                null);

                Long primeiraId = primeira.getId();
                Long segundaId = segunda.getId();
                String tomboPrimeira = "LEGADO-" + primeiraId;
                String tomboOriginalSegunda = "LEGADO-" + segundaId;
                var contexto = SecurityContextHolder.createEmptyContext();
                contexto.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                                "admin@biblioteca.gov.br",
                                "senha",
                                List.of(new SimpleGrantedAuthority("ROLE_ADMINISTRADOR"))));
                var sessao = new MockHttpSession();
                sessao.setAttribute(
                                HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY,
                                contexto);

                try {
                        var carregamento = mvc.perform(get("/repositorio").session(sessao))
                                        .andExpect(status().isOk())
                                        .andReturn();
                        var csrf = (CsrfToken) carregamento.getRequest().getAttribute("_csrf");
                        assertNotNull(csrf);

                        mvc.perform(multipart("/api/obras/{id}", segundaId)
                                        .with(request -> {
                                                request.setMethod("PUT");
                                                return request;
                                        })
                                        .session(sessao)
                                        .header(csrf.getHeaderName(), csrf.getToken())
                                        .param("titulo", "Titulo que nao deve persistir")
                                        .param("tipo", "REVISTA")
                                        .param("status", "DISPONIVEL")
                                        .param("autorNomes", "Autora Alterada")
                                        .param("categoriasNomes", "Categoria Alterada")
                                        .param("codigoTombo", tomboPrimeira)
                                        .param("condicao", "DANIFICADO"))
                                        .andExpect(status().isConflict())
                                        .andExpect(jsonPath("$.mensagem").value(
                                                        "Já existe um exemplar com este código de tombo na biblioteca ativa."));

                        var estadoPersistido = jdbc.queryForMap("""
                                        select legado.titulo as titulo_legado,
                                               catalogo.titulo as titulo_catalogo,
                                               exemplar.codigo_tombo
                                        from obras legado
                                        join registros_acervo registro
                                          on registro.obra_legada_id = legado.id
                                        join edicoes edicao
                                          on edicao.id = registro.edicao_id
                                        join obras_bibliograficas catalogo
                                          on catalogo.id = edicao.obra_bibliografica_id
                                        join exemplares exemplar
                                          on exemplar.registro_acervo_id = registro.id
                                        where legado.id = ?
                                        """,
                                        segundaId);
                        assertEquals(
                                        "Segundo item antes do conflito",
                                        estadoPersistido.get("TITULO_LEGADO"));
                        assertEquals(
                                        "Segundo item antes do conflito",
                                        estadoPersistido.get("TITULO_CATALOGO"));
                        assertEquals(
                                        tomboOriginalSegunda,
                                        estadoPersistido.get("CODIGO_TOMBO"));
                } finally {
                        obras.deletar(segundaId);
                        obras.deletar(primeiraId);
                }
        }

        @Test
        @Transactional
        void repositorioDeveEditarEExcluirItemSemApagarOCatalogoCompartilhado()
                        throws Exception {
                Obra obra = new Obra();
                obra.setTitulo("Item antes da edição completa");
                obra = obras.salvarComRelacionamentos(
                                obra,
                                "Autora Inicial",
                                "Categoria Inicial",
                                null);
                Long obraId = obra.getId();
                var contexto = SecurityContextHolder.createEmptyContext();
                contexto.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                                "admin@biblioteca.gov.br",
                                "senha",
                                List.of(new SimpleGrantedAuthority("ROLE_ADMINISTRADOR"))));
                var sessao = new MockHttpSession();
                sessao.setAttribute(
                                HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY,
                                contexto);
                var carregamento = mvc.perform(get("/repositorio").session(sessao))
                                .andExpect(status().isOk())
                                .andReturn();
                var csrf = (CsrfToken) carregamento.getRequest().getAttribute("_csrf");
                assertNotNull(csrf);

                mvc.perform(get("/api/obras/{id}", obraId).session(sessao))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.tipo").value("LIVRO"))
                                .andExpect(jsonPath("$.codigoTombo").value("LEGADO-" + obraId))
                                .andExpect(jsonPath("$.condicao").value("BOM"));

                mvc.perform(multipart("/api/obras/{id}", obraId)
                                .with(request -> {
                                        request.setMethod("PUT");
                                        return request;
                                })
                                .session(sessao)
                                .header(csrf.getHeaderName(), csrf.getToken())
                                .param("titulo", "Item depois da edição completa")
                                .param("tipo", "REVISTA")
                                .param("status", "DISPONIVEL")
                                .param("autorNomes", "Autora Atualizada")
                                .param("categoriasNomes", "Categoria Atualizada")
                                .param("isbn", "ISSN-TESTE")
                                .param("edicao", "Edição revisada")
                                .param("codigoCdu", "05")
                                .param("codigoTombo", "TOMBO-EDITADO-2026")
                                .param("condicao", "DANIFICADO")
                                .param("localizacao", "Sala de reparos")
                                .param("observacoes", "Revisar encadernação"))
                                .andExpect(status().isNoContent());

                entityManager.flush();
                entityManager.clear();
                var itemAtualizado = jdbc.queryForMap("""
                                select obra.titulo,
                                       obra.tipo,
                                       registro.codigo_cdu,
                                       exemplar.id as exemplar_id,
                                       exemplar.codigo_tombo,
                                       exemplar.condicao,
                                       exemplar.localizacao,
                                       exemplar.observacoes
                                from obras obra
                                join registros_acervo registro
                                  on registro.obra_legada_id = obra.id
                                join exemplares exemplar
                                  on exemplar.registro_acervo_id = registro.id
                                where obra.id = ?
                                """,
                                obraId);
                assertEquals("Item depois da edição completa", itemAtualizado.get("TITULO"));
                assertEquals("REVISTA", itemAtualizado.get("TIPO"));
                assertEquals("05", itemAtualizado.get("CODIGO_CDU"));
                assertEquals("TOMBO-EDITADO-2026", itemAtualizado.get("CODIGO_TOMBO"));
                assertEquals("DANIFICADO", itemAtualizado.get("CONDICAO"));
                assertEquals("Sala de reparos", itemAtualizado.get("LOCALIZACAO"));
                assertEquals("Revisar encadernação", itemAtualizado.get("OBSERVACOES"));
                Long exemplarId = ((Number) itemAtualizado.get("EXEMPLAR_ID")).longValue();

                mvc.perform(delete("/api/obras/{id}", obraId)
                                .session(sessao)
                                .header(csrf.getHeaderName(), csrf.getToken()))
                                .andExpect(status().isNoContent());

                assertEquals(0, jdbc.queryForObject(
                                "select count(*) from obras where id = ?",
                                Integer.class,
                                obraId));
                assertEquals(0, jdbc.queryForObject(
                                "select count(*) from registros_acervo where obra_legada_id = ?",
                                Integer.class,
                                obraId));
                assertEquals(0, jdbc.queryForObject(
                                "select count(*) from exemplares where id = ?",
                                Integer.class,
                                exemplarId));
                assertEquals(1, jdbc.queryForObject("""
                                select count(*)
                                from obras_bibliograficas
                                where titulo = 'Item depois da edição completa'
                                """,
                                Integer.class));
        }

        @Test
        void leitorNaoDeveAlterarONovoAcervoAdministrativo() throws Exception {
                var contexto = SecurityContextHolder.createEmptyContext();
                contexto.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                                "leitor@biblioteca.test",
                                "senha",
                                List.of(new SimpleGrantedAuthority("ROLE_LEITOR"))));
                var sessao = new MockHttpSession();
                sessao.setAttribute(
                                HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY,
                                contexto);

                var carregamento = mvc.perform(get("/perfil").session(sessao))
                                .andExpect(status().isOk())
                                .andReturn();
                var csrf = (CsrfToken) carregamento.getRequest().getAttribute("_csrf");
                assertNotNull(csrf);

                mvc.perform(post("/api/admin/acervo/registros/1/exemplares")
                                .session(sessao)
                                .header(csrf.getHeaderName(), csrf.getToken())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{}"))
                                .andExpect(status().isForbidden());
        }

        @Test
        void leitorNaoDeveConsultarCatalogoExternoAdministrativo() throws Exception {
                var contexto = SecurityContextHolder.createEmptyContext();
                contexto.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                                "leitor@biblioteca.test",
                                "senha",
                                List.of(new SimpleGrantedAuthority("ROLE_LEITOR"))));
                var sessao = new MockHttpSession();
                sessao.setAttribute(
                                HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY,
                                contexto);

                mvc.perform(get("/api/admin/acervo/catalogo-externo/open-library/obras")
                                .session(sessao)
                                .param("termo", "Dom Casmurro"))
                                .andExpect(status().isForbidden());
        }

        @Test
        void leitorNaoDeveRejeitarReservaAdministrativa() throws Exception {
                var contexto = SecurityContextHolder.createEmptyContext();
                contexto.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                                "leitor@biblioteca.test",
                                "senha",
                                List.of(new SimpleGrantedAuthority("ROLE_LEITOR"))));
                var sessao = new MockHttpSession();
                sessao.setAttribute(
                                HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY,
                                contexto);

                var carregamento = mvc.perform(get("/perfil").session(sessao))
                                .andExpect(status().isOk())
                                .andReturn();
                var csrf = (CsrfToken) carregamento.getRequest().getAttribute("_csrf");
                assertNotNull(csrf);

                mvc.perform(patch("/api/admin/reservas/{id}/rejeitar", 1L)
                                .session(sessao)
                                .header(csrf.getHeaderName(), csrf.getToken()))
                                .andExpect(status().isForbidden());
        }

        @Test
        void bibliotecarioDeveAcessarTelaMasNaoAlterarPerfis() throws Exception {
                var sessao = sessaoComPapel(
                                "bibliotecario@biblioteca.test",
                                "ROLE_BIBLIOTECARIO");

                var pagina = mvc.perform(get("/usuarios").session(sessao))
                                .andExpect(status().isOk())
                                .andReturn();
                var csrf = (CsrfToken) pagina.getRequest().getAttribute("_csrf");
                assertNotNull(csrf);
                mvc.perform(patch("/api/gestao/usuarios/{id}/perfil", 1L)
                                .session(sessao)
                                .header(csrf.getHeaderName(), csrf.getToken())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"perfil\":\"LEITOR\"}"))
                                .andExpect(status().isForbidden());

                mvc.perform(get("/api/gestao/usuarios/{id}/exclusao", 1L)
                                .session(sessao))
                                .andExpect(status().isForbidden());
        }

        @Test
        void leitorNaoDeveEnviarMensagemPelaGestaoDeUsuarios() throws Exception {
                var sessao = sessaoComPapel(
                                "leitor-mensagem@biblioteca.test",
                                "ROLE_LEITOR");
                var pagina = mvc.perform(get("/perfil").session(sessao))
                                .andExpect(status().isOk())
                                .andReturn();
                var csrf = (CsrfToken) pagina.getRequest().getAttribute("_csrf");
                assertNotNull(csrf);

                mvc.perform(post("/api/gestao/usuarios/{id}/notificacoes", 1L)
                                .session(sessao)
                                .header(csrf.getHeaderName(), csrf.getToken())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"mensagem\":\"Aviso indevido\"}"))
                                .andExpect(status().isForbidden());

                mvc.perform(delete("/api/gestao/usuarios/{id}", 1L)
                                .session(sessao)
                                .header(csrf.getHeaderName(), csrf.getToken()))
                                .andExpect(status().isForbidden());
        }

        @Test
        void administradorSemCsrfNaoDeveAlterarGestaoDeUsuarios() throws Exception {
                var sessao = sessaoComPapel(
                                "admin-csrf@biblioteca.test",
                                "ROLE_ADMINISTRADOR");

                mvc.perform(patch("/api/gestao/usuarios/{id}/status", 1L)
                                .session(sessao)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"ativo\":false}"))
                                .andExpect(status().isForbidden());
        }

        @Test
        @Transactional
        void administradorDeveListarEAlterarPerfilInstitucional() throws Exception {
                Usuario administrador = new Usuario();
                administrador.setNomeUsuario("Administrador da Gestão");
                administrador.setEmail("admin-gestao@biblioteca.test");
                administrador.setSenha("senha-codificada-para-teste");
                administrador.setPerfil(PerfilUsuario.ADMINISTRADOR);
                administrador.setAtivo(true);
                administrador = usuarios.saveAndFlush(administrador);
                vinculos.garantirVinculoAtual(administrador);

                Usuario leitor = new Usuario();
                leitor.setNomeUsuario("Leitor Gerenciado");
                leitor.setEmail("leitor-gerenciado@biblioteca.test");
                leitor.setSenha("senha-codificada-para-teste");
                leitor.setPerfil(PerfilUsuario.LEITOR);
                leitor.setAtivo(true);
                leitor = usuarios.saveAndFlush(leitor);
                vinculos.garantirVinculoAtual(leitor);

                Usuario descartavel = new Usuario();
                descartavel.setNomeUsuario("Conta sem histórico");
                descartavel.setEmail("conta-sem-historico@biblioteca.test");
                descartavel.setSenha("senha-codificada-para-teste");
                descartavel.setPerfil(PerfilUsuario.LEITOR);
                descartavel.setAtivo(true);
                descartavel = usuarios.saveAndFlush(descartavel);
                vinculos.garantirVinculoAtual(descartavel);

                var sessao = sessaoComPapel(
                                administrador.getEmail(),
                                "ROLE_ADMINISTRADOR");
                var pagina = mvc.perform(get("/usuarios").session(sessao))
                                .andExpect(status().isOk())
                                .andExpect(content().string(
                                                org.hamcrest.Matchers.containsString("Gestão de usuários")))
                                .andReturn();
                var csrf = (CsrfToken) pagina.getRequest().getAttribute("_csrf");
                assertNotNull(csrf);

                mvc.perform(get("/api/gestao/usuarios").param("busca", "leitor-gerenciado@biblioteca.test")
                                .session(sessao))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.itens[?(@.email == 'leitor-gerenciado@biblioteca.test')]")
                                                .exists());

                mvc.perform(get("/api/gestao/usuarios/{id}/historico", leitor.getId())
                                .session(sessao))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.usuarioId").value(leitor.getId()))
                                .andExpect(jsonPath("$.totalEmprestimos").value(0))
                                .andExpect(jsonPath("$.totalReservas").value(0));

                mvc.perform(get("/api/gestao/usuarios/{id}/exclusao", descartavel.getId())
                                .session(sessao))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.permitida").value(true))
                                .andExpect(jsonPath("$.motivo").isEmpty());

                mvc.perform(delete("/api/gestao/usuarios/{id}", descartavel.getId())
                                .session(sessao)
                                .header(csrf.getHeaderName(), csrf.getToken()))
                                .andExpect(status().isNoContent());
                assertTrue(usuarios.findById(descartavel.getId()).isPresent());
                assertEquals(0, jdbc.queryForObject("select count(*) from usuario_biblioteca where usuario_id = ?",
                                Integer.class, descartavel.getId()));

                mvc.perform(post("/api/gestao/usuarios/{id}/notificacoes", leitor.getId())
                                .session(sessao)
                                .header(csrf.getHeaderName(), csrf.getToken())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"mensagem\":\"Compareça ao balcão de atendimento.\"}"))
                                .andExpect(status().isCreated())
                                .andExpect(jsonPath("$.tipo").value("AVISO_ADMINISTRATIVO"))
                                .andExpect(jsonPath("$.mensagem").value(
                                                "Compareça ao balcão de atendimento."));

                assertEquals(1, jdbc.queryForObject("""
                                select count(*)
                                from notificacoes
                                where usuario_id = ?
                                  and tipo = 'AVISO_ADMINISTRATIVO'
                                  and mensagem = 'Compareça ao balcão de atendimento.'
                                """, Integer.class, leitor.getId()));

                mvc.perform(patch("/api/gestao/usuarios/{id}/perfil", leitor.getId())
                                .session(sessao)
                                .header(csrf.getHeaderName(), csrf.getToken())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"perfil\":\"BIBLIOTECARIO\"}"))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.perfil").value("BIBLIOTECARIO"));

                assertEquals(
                                PerfilUsuario.BIBLIOTECARIO,
                                vinculos.exigirVinculoAtivo(leitor).getPerfil());

                Long alteracaoId = jdbc.queryForObject(
                                "select max(id) from historico_gestao_usuarios where usuario_id = ?",
                                Long.class,
                                leitor.getId());
                assertNotNull(alteracaoId);

                mvc.perform(post(
                                "/api/gestao/usuarios/{usuarioId}/historico/{alteracaoId}/reverter",
                                leitor.getId(),
                                alteracaoId)
                                .session(sessao)
                                .header(csrf.getHeaderName(), csrf.getToken()))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.perfil").value("LEITOR"));

                assertEquals(
                                PerfilUsuario.LEITOR,
                                vinculos.exigirVinculoAtivo(leitor).getPerfil());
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

        private static MockHttpSession sessaoComPapel(
                        String identidade,
                        String papel) {
                var contexto = SecurityContextHolder.createEmptyContext();
                contexto.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                                identidade,
                                "senha",
                                List.of(new SimpleGrantedAuthority(papel))));
                var sessao = new MockHttpSession();
                sessao.setAttribute(
                                HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY,
                                contexto);
                return sessao;
        }

        private record LinkRenderizado(String href, String texto) {
        }
}
