package com.library.demo.usuario.integracao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.sql.Timestamp;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.transaction.annotation.Transactional;

import com.library.demo.biblioteca.aplicacao.ServicoVinculoBiblioteca;
import com.library.demo.suporte.ContextoAplicacaoHttp;
import com.library.demo.usuario.dominio.PerfilUsuario;
import com.library.demo.usuario.dominio.Usuario;
import com.library.demo.usuario.persistencia.UsuarioRepository;
import com.library.demo.usuario.seguranca.TarefaLimpezaTokensPersistentes;

/** Confere autenticação local, remember-me e acesso da conta suspensa. */
class AutenticacaoContaHttpTest extends ContextoAplicacaoHttp {

        @Autowired
        private UsuarioRepository usuarios;

        @Autowired
        private ServicoVinculoBiblioteca vinculos;

        @Autowired
        private PasswordEncoder codificadorSenha;

        @Autowired
        private JdbcTemplate jdbc;

        @PersistenceContext
        private EntityManager entityManager;

        @Autowired
        private TarefaLimpezaTokensPersistentes limpezaTokensPersistentes;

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
}
