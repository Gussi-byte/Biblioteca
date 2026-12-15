package com.library.demo.smoke;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.library.demo.biblioteca.dominio.Biblioteca;
import com.library.demo.biblioteca.dominio.VinculoUsuarioBiblioteca;
import com.library.demo.biblioteca.web.sessao.ContextoBibliotecaSessao;
import com.library.demo.usuario.dominio.PerfilUsuario;
import com.library.demo.usuario.dominio.Usuario;
import jakarta.persistence.EntityManager;

/** Atalhos do leitor usam páginas pessoais e preservam a instituição da sessão. */
@SpringBootTest(properties = {
    "spring.config.import=",
    "spring.datasource.url=jdbc:h2:mem:navegacao_biblioteca;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
    "spring.datasource.driver-class-name=org.h2.Driver", "spring.datasource.username=sa",
    "spring.datasource.password=", "spring.jpa.hibernate.ddl-auto=validate", "spring.jpa.show-sql=false",
    "logging.level.root=WARN", "spring.main.banner-mode=off", "debug=false",
    "biblioteca.suporte.habilitado=false", "biblioteca.engajamento.habilitado=false",
    "spring.security.oauth2.client.registration.google.client-id=test-client-id",
    "spring.security.oauth2.client.registration.google.client-secret=test-client-secret"
})
@AutoConfigureMockMvc
@Transactional
@DirtiesContext
class NavegacaoBibliotecaHttpTest {
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired EntityManager entidades;
    @Autowired ContextoBibliotecaSessao contexto;

    @BeforeEach
    void preparar() {
        jdbc.update("""
            insert into usuarios (id, nome_usuario, email, senha, perfil, ativo, criado_em, atualizado_em)
            values (920001, 'Leitor sintético de navegação', 'leitor-navegacao@teste.local',
                'senha-sintetica', 'LEITOR', true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
            """);
        var biblioteca = new Biblioteca("Biblioteca de navegação", "biblioteca-navegacao-teste");
        biblioteca.publicar();
        entidades.persist(biblioteca);
        entidades.persist(new VinculoUsuarioBiblioteca(entidades.find(Usuario.class, 920001L), biblioteca, PerfilUsuario.LEITOR));
        entidades.flush();
    }

    @Test
    void atalhosDoLeitorLevamAoPerfilEAcervoSemTrocarBiblioteca() throws Exception {
        for (String slug : List.of(Biblioteca.SLUG_PADRAO, "biblioteca-navegacao-teste")) {
            var sessao = sessao(slug);
            var inicio = mvc.perform(get("/inicio").session(sessao)).andExpect(status().isOk())
                .andExpect(view().name("biblioteca/inicio")).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
            assertTrue(inicio.contains("href=\"/perfil#emprestimos\""));
            assertFalse(inicio.contains("href=\"/emprestimos\""), "Leitor não deve receber atalho para gestão institucional.");
            var perfil = mvc.perform(get("/perfil").session(sessao)).andExpect(status().isOk())
                .andExpect(view().name("biblioteca/usuario/perfil/pagina")).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
            assertTrue(perfil.contains("href=\"/acervo\""));
            assertTrue(perfil.contains("href=\"/perfil#dados-pessoais\""));
            assertTrue(perfil.contains("data-profile-panel=\"emprestimos\""));
            assertTrue(perfil.contains("data-profile-panel=\"dados-pessoais\""));
            mvc.perform(get("/acervo").session(sessao)).andExpect(status().isOk())
                .andExpect(view().name("biblioteca/acervo/catalogo"));
            assertEquals(slug, sessao.getAttribute(ContextoBibliotecaSessao.class.getName() + ".BIBLIOTECA_SELECIONADA"));
            mvc.perform(get("/emprestimos").session(sessao)).andExpect(status().isForbidden());
        }
    }

    @Test
    void paginaPublicaTemIndicacaoDeRecursosPendentesSemAtalhosVazios() throws Exception {
        var html = mvc.perform(get("/inicio").session(sessao(Biblioteca.SLUG_PADRAO)))
            .andExpect(status().isOk()).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertFalse(html.contains("href=\"#\""));
        assertTrue(html.contains("library-soon"));
        assertTrue(html.contains("aria-disabled=\"true\""));
        assertTrue(html.contains("href=\"#biblioteca\""));
        assertTrue(html.contains("href=\"#localizacao\""));
    }

    private MockHttpSession sessao(String slug) {
        var seguranca = SecurityContextHolder.createEmptyContext();
        seguranca.setAuthentication(UsernamePasswordAuthenticationToken.authenticated("leitor-navegacao@teste.local", null,
            List.of(new SimpleGrantedAuthority("ROLE_LEITOR"))));
        var sessao = new MockHttpSession();
        sessao.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, seguranca);
        contexto.selecionar(sessao, slug);
        return sessao;
    }
}
