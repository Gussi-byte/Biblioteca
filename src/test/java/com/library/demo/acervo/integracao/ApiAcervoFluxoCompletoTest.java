package com.library.demo.acervo.integracao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.library.demo.catalogo.dominio.ObraBibliografica;
import com.library.demo.catalogo.persistencia.ObraBibliograficaRepository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

/** Comprova o fluxo HTTP, de aplicacao e de persistencia da API do acervo. */
@AutoConfigureMockMvc
@SpringBootTest(properties = {
                "spring.datasource.url=jdbc:h2:mem:api_acervo_comprovante;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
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
class ApiAcervoFluxoCompletoTest {
        @org.springframework.beans.factory.annotation.Autowired org.springframework.jdbc.core.JdbcTemplate jdbcOperadorSintetico;
        @org.junit.jupiter.api.BeforeEach void garantirOperadorInstitucional() {
            com.library.demo.suporte.OperadorInstitucionalTeste.garantir(jdbcOperadorSintetico, "admin@biblioteca.test", "ADMINISTRADOR");
        }


        private static final String ENDPOINT = "/api/admin/acervo/obras-bibliograficas";

        @Autowired
        private MockMvc mvc;

        @Autowired
        private ObraBibliograficaRepository obras;

        @PersistenceContext
        private EntityManager entityManager;

        @Test
        @Transactional
        void deveCadastrarConsultarEConfirmarObraNoBanco() throws Exception {
                MockHttpSession sessao = sessaoAdministrativa();
                CsrfToken csrf = obterCsrf(sessao);
                String corpo = """
                                {
                                  "titulo": "Dom Casmurro - comprovante API",
                                  "subtitulo": "Fluxo completo",
                                  "descricao": "Registro criado pelo teste de integracao.",
                                  "tipo": "LIVRO",
                                  "autores": ["Machado de Assis"],
                                  "categorias": ["Romance"]
                                }
                                """;

                String localizacao = mvc.perform(post(ENDPOINT)
                                .session(sessao)
                                .header(csrf.getHeaderName(), csrf.getToken())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(corpo))
                                .andExpect(status().isCreated())
                                .andExpect(header().string("Location", org.hamcrest.Matchers
                                                .startsWith(ENDPOINT + "/")))
                                .andExpect(jsonPath("$.titulo")
                                                .value("Dom Casmurro - comprovante API"))
                                .andExpect(jsonPath("$.autores[0]").value("Machado de Assis"))
                                .andExpect(jsonPath("$.categorias[0]").value("Romance"))
                                .andReturn()
                                .getResponse()
                                .getHeader("Location");

                Long obraId = extrairId(localizacao);
                entityManager.flush();
                entityManager.clear();

                ObraBibliografica persistida = obras.findById(obraId)
                                .orElseThrow(() -> new AssertionError(
                                                "A obra criada pela API nao foi encontrada no banco."));
                assertEquals("Dom Casmurro - comprovante API", persistida.getTitulo());
                assertTrue(persistida.getAutores().stream()
                                .anyMatch(autor -> autor.getNome().equals("Machado de Assis")));
                assertTrue(persistida.getCategorias().stream()
                                .anyMatch(categoria -> categoria.getNome().equals("Romance")));

                mvc.perform(get(localizacao).session(sessao))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.id").value(obraId))
                                .andExpect(jsonPath("$.titulo")
                                                .value("Dom Casmurro - comprovante API"));
        }

        private MockHttpSession sessaoAdministrativa() {
                var contexto = SecurityContextHolder.createEmptyContext();
                contexto.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                                "admin@biblioteca.test",
                                "senha",
                                List.of(new SimpleGrantedAuthority("ROLE_ADMINISTRADOR"))));
                var sessao = new MockHttpSession();
                sessao.setAttribute(
                                HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY,
                                contexto);
                return sessao;
        }

        private CsrfToken obterCsrf(MockHttpSession sessao) throws Exception {
                var carregamento = mvc.perform(get("/repositorio").session(sessao))
                                .andExpect(status().isOk())
                                .andReturn();
                Object token = carregamento.getRequest().getAttribute("_csrf");
                if (token instanceof CsrfToken csrf) {
                        return csrf;
                }
                throw new AssertionError("O token CSRF nao foi disponibilizado.");
        }

        private Long extrairId(String localizacao) {
                if (localizacao == null || !localizacao.startsWith(ENDPOINT + "/")) {
                        throw new AssertionError(
                                        "O cabecalho Location da obra criada e invalido: "
                                                        + localizacao);
                }
                return Long.valueOf(localizacao.substring(localizacao.lastIndexOf('/') + 1));
        }
}
