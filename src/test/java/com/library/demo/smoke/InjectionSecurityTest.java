package com.library.demo.smoke;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.library.demo.biblioteca.aplicacao.ServicoVinculoBiblioteca;
import com.library.demo.catalogo.aplicacao.CadastroCatalogoService;
import com.library.demo.catalogo.aplicacao.dto.obra.ObraCriacaoRequest;
import com.library.demo.catalogo.dominio.TipoObra;
import com.library.demo.usuario.dominio.PerfilUsuario;
import com.library.demo.usuario.dominio.Usuario;
import com.library.demo.usuario.persistencia.UsuarioRepository;

/** Ataques simulados contra as bordas HTTP reais da aplicacao. */
@AutoConfigureMockMvc
@SpringBootTest(properties = {
                "spring.datasource.url=jdbc:h2:mem:biblioteca_injection_test;"
                                + "MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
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
class InjectionSecurityTest {
        @org.springframework.beans.factory.annotation.Autowired org.springframework.jdbc.core.JdbcTemplate jdbcOperadorSintetico;
        @org.junit.jupiter.api.BeforeEach void garantirOperadorInstitucional() {
            com.library.demo.suporte.OperadorInstitucionalTeste.garantir(jdbcOperadorSintetico, "auditor-seguranca@biblioteca.test", "ADMINISTRADOR");
        }


        private static final String SENHA_VALIDA = "Senha-segura-2026";

        @Autowired
        private MockMvc mvc;

        @Autowired
        private UsuarioRepository usuarios;

        @Autowired
        private ServicoVinculoBiblioteca vinculos;

        @Autowired
        private PasswordEncoder codificadorSenha;

        @Autowired
        private CadastroCatalogoService catalogo;

        @Autowired
        private JdbcTemplate jdbc;

        @Test
        @Transactional
        void payloadSqlNaoDeveContornarOLogin() throws Exception {
                String email = "alvo-injection@biblioteca.test";
                Usuario usuario = new Usuario();
                usuario.setNomeUsuario("Alvo Injection");
                usuario.setEmail(email);
                usuario.setSenha(codificadorSenha.encode(SENHA_VALIDA));
                usuario.setPerfil(PerfilUsuario.ADMINISTRADOR);
                usuario.setAtivo(true);
                usuario = usuarios.saveAndFlush(usuario);
                vinculos.garantirVinculoAtual(usuario);

                MockHttpSession sessao = new MockHttpSession();
                CsrfToken csrf = obterCsrf("/login", sessao);

                mvc.perform(post("/login")
                                .session(sessao)
                                .header(csrf.getHeaderName(), csrf.getToken())
                                .param("username", email + "' OR '1'='1' --")
                                .param("password", SENHA_VALIDA))
                                .andExpect(status().is3xxRedirection())
                                .andExpect(redirectedUrl("/login?erro=true"));

                assertNull(sessao.getAttribute(
                                HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY));
        }

        @Test
        @Transactional
        void repetidasFalhasDeLoginDevemSerTemporariamenteLimitadas()
                        throws Exception {
                String email = "alvo-bruteforce@biblioteca.test";
                Usuario usuario = new Usuario();
                usuario.setNomeUsuario("Alvo Brute Force");
                usuario.setEmail(email);
                usuario.setSenha(codificadorSenha.encode(SENHA_VALIDA));
                usuario.setPerfil(PerfilUsuario.LEITOR);
                usuario.setAtivo(true);
                usuario = usuarios.saveAndFlush(usuario);
                vinculos.garantirVinculoAtual(usuario);

                MockHttpSession sessaoAtaque = new MockHttpSession();
                CsrfToken csrfAtaque = obterCsrf("/login", sessaoAtaque);
                for (int tentativa = 1; tentativa <= 5; tentativa++) {
                        mvc.perform(post("/login")
                                        .session(sessaoAtaque)
                                        .with(requisicao -> {
                                                requisicao.setRemoteAddr("127.0.0.1");
                                                return requisicao;
                                        })
                                        .header(
                                                        csrfAtaque.getHeaderName(),
                                                        csrfAtaque.getToken())
                                        .param("username", email)
                                        .param("password", "senha-incorreta-" + tentativa))
                                        .andExpect(status().is3xxRedirection())
                                        .andExpect(redirectedUrl("/login?erro=true"));
                }

                mvc.perform(post("/login")
                                .session(sessaoAtaque)
                                .with(requisicao -> {
                                        requisicao.setRemoteAddr("127.0.0.1");
                                        return requisicao;
                                })
                                .header(
                                                csrfAtaque.getHeaderName(),
                                                csrfAtaque.getToken())
                                .accept(MediaType.APPLICATION_JSON)
                                .param("username", email)
                                .param("password", "sexta-senha-incorreta"))
                                .andExpect(status().isTooManyRequests())
                                .andExpect(jsonPath("$.mensagem").value(
                                                "Muitas tentativas. Aguarde antes de tentar novamente."));

                mvc.perform(post("/login")
                                .session(sessaoAtaque)
                                .with(requisicao -> {
                                        requisicao.setRemoteAddr("127.0.0.1");
                                        return requisicao;
                                })
                                .header(
                                                csrfAtaque.getHeaderName(),
                                                csrfAtaque.getToken())
                                .accept(MediaType.APPLICATION_JSON)
                                .param("username", email)
                                .param("password", SENHA_VALIDA))
                                .andExpect(status().isTooManyRequests());
        }

        @Test
        @Transactional
        void cadastroPublicoDiferenciaEmailExistenteDeNomeExistente()
                        throws Exception {
                Usuario existente = new Usuario();
                existente.setNomeUsuario("Conta Enumeravel");
                existente.setEmail("enumeravel@biblioteca.test");
                existente.setSenha(codificadorSenha.encode(SENHA_VALIDA));
                existente.setPerfil(PerfilUsuario.LEITOR);
                existente.setAtivo(true);
                existente = usuarios.saveAndFlush(existente);
                vinculos.garantirVinculoAtual(existente);

                MockHttpSession sessao = new MockHttpSession();
                CsrfToken csrf = obterCsrf("/cadastro", sessao);

                mvc.perform(post("/api/usuarios")
                                .session(sessao)
                                .header(csrf.getHeaderName(), csrf.getToken())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(jsonCadastro(
                                                "Outro Nome",
                                                "enumeravel@biblioteca.test")))
                                .andExpect(status().isConflict())
                                .andExpect(jsonPath("$.mensagem")
                                                .value("Já existe uma conta cadastrada com este e-mail."));

                mvc.perform(post("/api/usuarios")
                                .session(sessao)
                                .header(csrf.getHeaderName(), csrf.getToken())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(jsonCadastro(
                                                "Conta Enumeravel",
                                                "outro-email@biblioteca.test")))
                                .andExpect(status().isConflict())
                                .andExpect(jsonPath("$.mensagem")
                                                .value("Este nome de usuário já está em uso."));
        }

        @Test
        @Transactional
        void payloadSqlNaoDeveExpandirResultadoDaBusca() throws Exception {
                catalogo.cadastrar(new ObraCriacaoRequest(
                                "Obra alfa segura",
                                null,
                                null,
                                TipoObra.LIVRO,
                                List.of(),
                                List.of()));
                catalogo.cadastrar(new ObraCriacaoRequest(
                                "Obra beta segura",
                                null,
                                null,
                                TipoObra.LIVRO,
                                List.of(),
                                List.of()));

                MockHttpSession sessao = sessaoAdministrador();
                mvc.perform(get("/api/admin/acervo/obras-bibliograficas")
                                .session(sessao)
                                .param("termo", "' OR 1=1 --"))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.totalItens").value(0))
                                .andExpect(jsonPath("$.itens").isEmpty());

                mvc.perform(get("/api/admin/acervo/obras-bibliograficas")
                                .session(sessao)
                                .param("termo", "Obra alfa segura"))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.totalItens").value(1))
                                .andExpect(jsonPath("$.itens[0].titulo")
                                                .value("Obra alfa segura"));
        }

        @Test
        @Transactional
        void payloadDropTableDeveSerPersistidoComoTextoSemExecutarSql()
                        throws Exception {
                String payload = "Robert'); DROP TABLE usuarios;--";
                MockHttpSession sessao = new MockHttpSession();
                CsrfToken csrf = obterCsrf("/cadastro", sessao);

                mvc.perform(post("/api/usuarios")
                                .session(sessao)
                                .header(csrf.getHeaderName(), csrf.getToken())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(jsonCadastro(
                                                payload,
                                                "robert-injection@biblioteca.test")))
                                .andExpect(status().isCreated())
                                .andExpect(jsonPath("$.nomeUsuario").value(payload));

                assertTrue(usuarios.existsByNomeUsuarioIgnoreCase(payload));
                assertTrue(jdbc.queryForObject(
                                "select count(*) from usuarios",
                                Integer.class) > 0);
        }

        @Test
        @Transactional
        void payloadXssNaoDeveSerAceitoComoNomeDeUsuario() throws Exception {
                String payload = "<img src=x onerror=alert(1)>";
                MockHttpSession sessao = new MockHttpSession();
                CsrfToken csrf = obterCsrf("/cadastro", sessao);

                mvc.perform(post("/api/usuarios")
                                .session(sessao)
                                .header(csrf.getHeaderName(), csrf.getToken())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(jsonCadastro(
                                                payload,
                                                "xss-injection@biblioteca.test")))
                                .andExpect(status().isBadRequest());

                assertFalse(usuarios.existsByNomeUsuarioIgnoreCase(payload));
        }

        @Test
        void payloadEmPathVariableDeveFalharAntesDoRepositorio() throws Exception {
                mvc.perform(get(
                                "/api/admin/acervo/obras-bibliograficas/{obraId}",
                                "1 OR 1=1")
                                .session(sessaoAdministrador()))
                                .andExpect(status().isBadRequest())
                                .andExpect(jsonPath("$.mensagem")
                                                .value("Parâmetro de URL inválido."));
        }

        private CsrfToken obterCsrf(String caminho, MockHttpSession sessao)
                        throws Exception {
                var resposta = mvc.perform(get(caminho).session(sessao))
                                .andExpect(status().isOk())
                                .andReturn();
                CsrfToken csrf = (CsrfToken) resposta.getRequest().getAttribute("_csrf");
                assertNotNull(csrf);
                return csrf;
        }

        private MockHttpSession sessaoAdministrador() {
                var contexto = SecurityContextHolder.createEmptyContext();
                contexto.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                                "auditor-seguranca@biblioteca.test",
                                "senha",
                                List.of(new SimpleGrantedAuthority("ROLE_ADMINISTRADOR"))));
                var sessao = new MockHttpSession();
                sessao.setAttribute(
                                HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY,
                                contexto);
                return sessao;
        }

        private String jsonCadastro(String nome, String email) {
                return """
                                {
                                  "nomeUsuario": "%s",
                                  "email": "%s",
                                  "senha": "%s",
                                  "telefone": null
                                }
                                """.formatted(escaparJson(nome), escaparJson(email), SENHA_VALIDA);
        }

        private String escaparJson(String valor) {
                return valor.replace("\\", "\\\\").replace("\"", "\\\"");
        }
}
