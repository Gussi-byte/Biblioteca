package com.library.demo.biblioteca.integracao;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import java.util.List;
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
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

/** Confere a fronteira HTTP do protótipo sem criar bibliotecas nem usar banco operacional. */
@SpringBootTest(properties = {
    "spring.config.import=",
    "spring.datasource.url=jdbc:h2:mem:cadastro_biblioteca_seguranca;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
    "spring.datasource.driver-class-name=org.h2.Driver",
    "spring.datasource.username=sa", "spring.datasource.password=",
    "spring.jpa.hibernate.ddl-auto=validate", "biblioteca.suporte.habilitado=false",
    "spring.security.oauth2.client.registration.google.client-id=test-client-id",
    "spring.security.oauth2.client.registration.google.client-secret=test-client-secret",
    "logging.level.root=WARN", "spring.main.banner-mode=off", "debug=false"
})
@AutoConfigureMockMvc
@DirtiesContext
class CadastroBibliotecaSegurancaHttpTest {
    private static final String ROTA = "/portal/bibliotecas/criar";
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;

    @Test void formularioPublicoTemCsrfCspECachePrivado() throws Exception {
        var r = mvc.perform(get(ROTA)).andExpect(status().isOk())
                .andExpect(view().name("portal/bibliotecas/criar"))
                .andExpect(header().string("Cache-Control", "no-cache, no-store, max-age=0, must-revalidate"))
                .andExpect(header().string("X-Content-Type-Options", "nosniff")).andReturn();
        assertTrue(r.getResponse().getHeader("Content-Security-Policy").contains("script-src 'self'"));
        assertTrue(r.getResponse().getContentAsString().contains("name=\"_csrf\""));
        assertTrue(r.getResponse().getContentAsString().contains("Revisão local: nenhuma biblioteca ou solicitação foi criada."));
    }

    @Test void parametroDaUrlNaoInjetaConteudoNoFormulario() throws Exception {
        String ataque = "<img src=x onerror=alert(1)>";
        var r = mvc.perform(get(ROTA).param("nome", ataque).param("descricao", "'; DROP TABLE bibliotecas;--"))
                .andExpect(status().isOk()).andReturn();
        assertFalse(r.getResponse().getContentAsString().contains(ataque));
        assertFalse(r.getResponse().getContentAsString().contains("DROP TABLE"));
    }

    @Test void tentativaDeSubmissaoAnonimaSemCsrfNaoCriaBiblioteca() throws Exception {
        long antes = total();
        mvc.perform(post(ROTA).contentType("application/json")
                .content("{\"nome\":\"Biblioteca indevida\",\"perfil\":\"ADMINISTRADOR\"}"))
                .andExpect(status().isForbidden());
        assertEquals(antes, total());
    }

    @Test void contaAutenticadaComCsrfTambemNaoTemEndpointDeCriacao() throws Exception {
        jdbc.update("INSERT INTO usuarios(id,nome_usuario,email,senha,perfil,ativo,criado_em,atualizado_em) VALUES (9100001,'Conta sintética','cadastro-sintetico@biblioteca.test','hash-sintetico','LEITOR',true,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP)");
        var sessao = new MockHttpSession();
        var contexto = SecurityContextHolder.createEmptyContext();
        contexto.setAuthentication(new UsernamePasswordAuthenticationToken("cadastro-sintetico@biblioteca.test", "teste",
                List.of(new SimpleGrantedAuthority("ROLE_LEITOR"))));
        sessao.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, contexto);
        var pedido = mvc.perform(get(ROTA).session(sessao)).andExpect(status().isOk()).andReturn().getRequest();
        var csrf = (CsrfToken) pedido.getAttribute("_csrf");
        long antes = total();
        mvc.perform(post(ROTA).session(sessao).header(csrf.getHeaderName(), csrf.getToken())
                .contentType("application/json").content("{\"nome\":\"Biblioteca indevida\"}"))
                .andExpect(status().isMethodNotAllowed());
        assertEquals(antes, total());
    }
    private long total() { return jdbc.queryForObject("SELECT COUNT(*) FROM bibliotecas", Long.class); }
}
