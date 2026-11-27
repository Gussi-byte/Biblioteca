package com.library.demo.usuario.integracao;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextImpl;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.library.demo.usuario.aplicacao.PreferenciaTemaPortalService;
import com.library.demo.usuario.dominio.PerfilUsuario;
import com.library.demo.usuario.dominio.Usuario;
import com.library.demo.usuario.persistencia.PreferenciaPortalUsuarioRepository;
import com.library.demo.usuario.persistencia.UsuarioRepository;

/**
 * Confere persistência do tema por conta, autorização e isolamento entre
 * sessões.
 */
@AutoConfigureMockMvc
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:tema_portal;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver", "spring.datasource.username=sa",
        "spring.datasource.password=", "spring.jpa.hibernate.ddl-auto=validate",
        "debug=false", "logging.level.root=WARN", "spring.main.banner-mode=off",
        "spring.security.oauth2.client.registration.google.client-id=test-client-id",
        "spring.security.oauth2.client.registration.google.client-secret=test-client-secret"
})
@Transactional
class TemaPortalContaTest {
    private static final String URL = "/api/usuarios/me/tema-portal";
    @Autowired
    private MockMvc mvc;
    @Autowired
    private UsuarioRepository usuarios;
    @Autowired
    private PreferenciaPortalUsuarioRepository preferencias;
    @Autowired
    private PreferenciaTemaPortalService temas;
    @Autowired
    private org.springframework.jdbc.core.JdbcTemplate jdbc;
    @Autowired
    private org.springframework.security.crypto.password.PasswordEncoder senhas;

    @Test
    void doisLoginsReaisMantemSessoesSeparadasELogoutLocalNaoEncerraOutroDispositivo() throws Exception {
        var conta = conta();
        conta.setSenha(senhas.encode("Senha-de-teste-2026"));
        usuarios.saveAndFlush(conta);
        var computador = new MockHttpSession();
        var celular = new MockHttpSession();
        for (var sessao : java.util.List.of(computador, celular)) {
            var csrf = csrf(sessao);
            mvc.perform(post("/login").session(sessao).header(csrf.getHeaderName(), csrf.getToken())
                    .param("username", conta.getEmail()).param("password", "Senha-de-teste-2026"))
                    .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/portal"));
        }
        salvar(computador, conta.getId(), "dark");
        var csrf = csrf(computador);
        mvc.perform(post("/logout").session(computador).header(csrf.getHeaderName(), csrf.getToken()))
                .andExpect(status().is3xxRedirection());
        mvc.perform(get(URL).session(celular)).andExpect(status().isOk())
                .andExpect(jsonPath("$.tema").value("dark"));
    }

    @Test
    void duasSessoesDaMesmaContaDevemConsultarAMesmaPreferencia() throws Exception {
        var conta = conta();
        var computador = sessao(conta, false);
        var celular = sessao(conta, false);
        salvar(computador, conta.getId(), "dark");
        mvc.perform(get(URL).session(celular)).andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(jsonPath("$.tema").value("dark"));
        salvar(celular, conta.getId(), "light");
        mvc.perform(get(URL).session(computador)).andExpect(jsonPath("$.tema").value("light"));
        assertNotSame(computador, celular);
        assertNotNull(computador.getAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY));
        assertEquals(PerfilUsuario.LEITOR, usuarios.findById(conta.getId()).orElseThrow().getPerfil());
    }

    @Test
    void contasDiferentesNaoDevemCompartilharPreferenciaEGoogleUsaMesmaContaGlobal() throws Exception {
        var local = conta();
        var google = conta();
        google.setGoogleSubject("google-" + UUID.randomUUID());
        usuarios.saveAndFlush(google);
        salvar(sessao(local, false), local.getId(), "dark");
        mvc.perform(get(URL).session(sessao(google, true)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.tema").isEmpty());
        salvar(sessao(google, true), google.getId(), "light");
        assertEquals("dark", temas.consultar(local));
        assertEquals("light", temas.consultar(google));
    }

    @Test
    void abaDeOutraContaDeveSerRecusadaSemAlterarPreferencia() throws Exception {
        var primeira = conta();
        var segunda = conta();
        var sessao = sessao(segunda, false);
        var csrf = csrf(sessao);
        mvc.perform(put(URL).session(sessao).header(csrf.getHeaderName(), csrf.getToken())
                .header("X-Portal-Conta", primeira.getId()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"tema\":\"dark\"}"))
                .andExpect(status().isForbidden());
        assertTrue(preferencias.findById(primeira.getId()).isEmpty());
        assertTrue(preferencias.findById(segunda.getId()).isEmpty());
    }

    @Test
    void escritaExigeCsrfEEntradaValida() throws Exception {
        var conta = conta();
        var sessao = sessao(conta, false);
        mvc.perform(put(URL).session(sessao).header("X-Portal-Conta", conta.getId())
                .contentType(MediaType.APPLICATION_JSON).content("{\"tema\":\"dark\"}"))
                .andExpect(status().isForbidden());
        var csrf = csrf(sessao);
        for (String invalido : new String[] { "escuro", "<script>", "" }) {
            mvc.perform(put(URL).session(sessao).header(csrf.getHeaderName(), csrf.getToken())
                    .header("X-Portal-Conta", conta.getId()).contentType(MediaType.APPLICATION_JSON)
                    .content("{\"tema\":\"" + invalido + "\"}"))
                    .andExpect(status().isBadRequest());
        }
        assertTrue(preferencias.findById(conta.getId()).isEmpty());
    }

    @Test
    void visitanteOuContaDesativadaNaoDevemConsultarPreferencia() throws Exception {
        mvc.perform(get(URL)).andExpect(status().is3xxRedirection());
        var conta = conta();
        var sessao = sessao(conta, false);
        conta.setAtivo(false);
        usuarios.saveAndFlush(conta);
        mvc.perform(get(URL).session(sessao)).andExpect(status().isForbidden());
    }

    @Test
    void preferenciaDaContaDeveVirNoHtmlAntesDoBootstrapSemDadosSensiveis() throws Exception {
        var conta = conta();
        var sessao = sessao(conta, false);
        // A mesma conta deve receber sua escolha em cada tela, antes do primeiro desenho.
        for (String tema : java.util.List.of("dark", "light")) {
            salvar(sessao, conta.getId(), tema);
            for (String rota : java.util.List.of("/portal", "/portal/bibliotecas", "/portal/suporte")) {
                mvc.perform(get(rota).session(sessao))
                        .andExpect(status().isOk())
                        .andExpect(model().attribute("temaPortalConta", tema))
                        .andExpect(content().string(org.hamcrest.Matchers.containsString(
                                "data-portal-theme-preference=\"" + tema + "\"")))
                        .andExpect(content().string(org.hamcrest.Matchers.containsString(
                                "data-portal-theme-owner=\"" + conta.getId() + "\"")));
            }
        }
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void criacaoConcorrenteDePreferenciaNaoDeveDuplicarLinhaNemAlterarPerfil() throws Exception {
        var conta = conta();
        try (var executor = Executors.newFixedThreadPool(2)) {
            var a = executor.submit(() -> temas.salvar(conta, conta.getId(), "dark"));
            var b = executor.submit(() -> temas.salvar(conta, conta.getId(), "light"));
            assertEquals("dark", a.get(10, TimeUnit.SECONDS));
            assertEquals("light", b.get(10, TimeUnit.SECONDS));
            assertEquals(1, jdbc.queryForObject(
                    "select count(*) from preferencias_portal_usuario where usuario_id = ?", Integer.class,
                    conta.getId()));
            assertEquals(PerfilUsuario.LEITOR, usuarios.findById(conta.getId()).orElseThrow().getPerfil());
        } finally {
            preferencias.deleteById(conta.getId());
            usuarios.deleteById(conta.getId());
        }
    }

    private Usuario conta() {
        var conta = new Usuario();
        String id = UUID.randomUUID().toString();
        conta.setNomeUsuario("Teste " + id);
        conta.setEmail(id + "@biblioteca.test");
        conta.setSenha("senha-nao-utilizada-no-teste");
        return usuarios.saveAndFlush(conta);
    }

    private MockHttpSession sessao(Usuario conta, boolean google) {
        var sessao = new MockHttpSession();
        var auth = new UsernamePasswordAuthenticationToken(google ? conta.getGoogleSubject() : conta.getEmail(),
                null, java.util.List.of(new SimpleGrantedAuthority("ROLE_PORTAL")));
        sessao.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY,
                new SecurityContextImpl(auth));
        return sessao;
    }

    private CsrfToken csrf(MockHttpSession sessao) throws Exception {
        return (CsrfToken) mvc.perform(get("/portal").session(sessao)).andReturn().getRequest().getAttribute("_csrf");
    }

    private void salvar(MockHttpSession sessao, Long contaId, String tema) throws Exception {
        var csrf = csrf(sessao);
        mvc.perform(put(URL).session(sessao).header(csrf.getHeaderName(), csrf.getToken())
                .header("X-Portal-Conta", contaId).contentType(MediaType.APPLICATION_JSON)
                .content("{\"tema\":\"" + tema + "\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.tema").value(tema));
    }
}
