package com.library.demo.usuario.integracao;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.List;
import java.util.UUID;
import jakarta.persistence.EntityManager;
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
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import com.library.demo.suporte.BancoPostgresTeste;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import com.library.demo.biblioteca.aplicacao.ServicoBibliotecaAtual;
import com.library.demo.biblioteca.dominio.Biblioteca;
import com.library.demo.biblioteca.dominio.VinculoUsuarioBiblioteca;
import com.library.demo.usuario.dominio.PerfilUsuario;
import com.library.demo.usuario.dominio.Usuario;

/** Testa envio, caixa do destinatário e recusas sem contas, mensagens ou banco operacionais. */
@SpringBootTest(properties = {
    "spring.config.import=",
    "spring.datasource.url=jdbc:h2:mem:gestao_mensagens;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
    "spring.datasource.driver-class-name=org.h2.Driver",
    "spring.datasource.username=sa", "spring.datasource.password=",
    "spring.jpa.hibernate.ddl-auto=validate", "biblioteca.suporte.habilitado=false",
    "spring.security.oauth2.client.registration.google.client-id=test-client-id",
    "spring.security.oauth2.client.registration.google.client-secret=test-client-secret",
    "logging.level.root=WARN", "spring.main.banner-mode=off", "debug=false"
})
@AutoConfigureMockMvc
@Transactional
@DirtiesContext
class GestaoMensagensHttpTest {
    @Autowired MockMvc mvc;
    @Autowired EntityManager entidades;
    @Autowired JdbcTemplate jdbc;
    @Autowired ServicoBibliotecaAtual bibliotecaAtual;
    private Usuario operador;
    private Usuario leitor;
    private Usuario outro;
    private Biblioteca biblioteca;
    private MockHttpSession sessao;
    private CsrfToken csrf;

    @DynamicPropertySource
    static void postgresDescartavel(DynamicPropertyRegistry propriedades) {
        BancoPostgresTeste.configurarSeInformado(propriedades);
    }

    @BeforeEach void preparar() throws Exception {
        biblioteca = bibliotecaAtual.obter();
        operador = criar("Equipe", PerfilUsuario.ADMINISTRADOR, biblioteca);
        leitor = criar("Leitor", PerfilUsuario.LEITOR, biblioteca);
        outro = criar("Outro", PerfilUsuario.LEITOR, biblioteca);
        entidades.flush();
        sessao = sessao(operador, "ADMINISTRADOR");
        var pagina = mvc.perform(get("/api/notificacoes").session(sessao)).andExpect(status().isOk()).andReturn();
        csrf = (CsrfToken) pagina.getRequest().getAttribute("_csrf");
    }

    /** Só o destinatário recebe a mensagem; marcação permanece texto literal no contrato. */
    @Test void mensagemChegaSomenteACaixaDoDestinatario() throws Exception {
        String texto = "<img src=x onerror=alert(1)> Aviso de leitura";
        enviar(leitor, texto).andExpect(status().isCreated())
                .andExpect(jsonPath("$.mensagem").value(texto));
        entidades.flush();
        mvc.perform(get("/api/notificacoes").session(sessao(leitor, "LEITOR")))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].mensagem").value(texto));
        mvc.perform(get("/api/notificacoes").session(sessao(outro, "LEITOR")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
    }

    /** CSRF e papel institucional são exigidos mesmo que o cliente conheça o endpoint. */
    @Test void semCsrfOuPapelDeEquipeNaoGravaMensagem() throws Exception {
        mvc.perform(post("/api/gestao/usuarios/{id}/notificacoes", leitor.getId()).session(sessao)
                .contentType("application/json").content("{\"mensagem\":\"Teste\"}"))
                .andExpect(status().isForbidden());
        var sessaoLeitor = sessao(leitor, "LEITOR");
        var paginaLeitor = mvc.perform(get("/api/notificacoes").session(sessaoLeitor)).andReturn();
        var csrfLeitor = (CsrfToken) paginaLeitor.getRequest().getAttribute("_csrf");
        mvc.perform(post("/api/gestao/usuarios/{id}/notificacoes", outro.getId())
                .session(sessaoLeitor).header(csrfLeitor.getHeaderName(), csrfLeitor.getToken())
                .contentType("application/json").content("{\"mensagem\":\"Teste\"}"))
                .andExpect(status().isForbidden());
        assertEquals(0L, quantidade());
    }

    @Test void destinatarioDeOutraBibliotecaNaoPodeSerAlcancadoPeloId() throws Exception {
        var outra = new Biblioteca("Unidade sintética", "unidade-" + UUID.randomUUID());
        entidades.persist(outra);
        var externo = criar("Externo", PerfilUsuario.LEITOR, outra);
        entidades.flush();
        enviar(externo, "Aviso").andExpect(status().isNotFound());
        assertEquals(0L, quantidade());
    }

    @Test void textoVazioOuAcimaDoLimiteNaoGravaMensagem() throws Exception {
        for (String texto : List.of("  ", "x".repeat(241))) enviar(leitor, texto).andExpect(status().isBadRequest());
        assertEquals(0L, quantidade());
    }

    /** A aba antiga é recusada; o marcador atualizado mantém a autorização e permite o envio. */
    @Test void contextoDeOutraAbaRetorna409SemEnviarEAtualizacaoPermiteEnviar() throws Exception {
        String anterior = com.library.demo.usuario.seguranca.ContextoNavegacao.obter(sessao);
        String atual = com.library.demo.usuario.seguranca.ContextoNavegacao.renovar(sessao);
        mvc.perform(post("/api/gestao/usuarios/{id}/notificacoes", leitor.getId()).session(sessao)
                .header(csrf.getHeaderName(), csrf.getToken()).header("X-Contexto-Navegacao", anterior)
                .contentType("application/json").content("{\"mensagem\":\"Aviso\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("NAVIGATION_CONTEXT_CHANGED"));
        assertEquals(0L, quantidade());
        mvc.perform(post("/api/gestao/usuarios/{id}/notificacoes", leitor.getId()).session(sessao)
                .header(csrf.getHeaderName(), csrf.getToken()).header("X-Contexto-Navegacao", atual)
                .contentType("application/json").content("{\"mensagem\":\"Aviso\"}"))
                .andExpect(status().isCreated());
        assertEquals(1L, quantidade());
    }

    @Test void contaGlobalDesativadaRetorna409SemEnviar() throws Exception {
        leitor.setAtivo(false);
        entidades.flush();
        enviar(leitor, "Aviso").andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("CONFLITO_NEGOCIO"));
        assertEquals(0L, quantidade());
    }
    private org.springframework.test.web.servlet.ResultActions enviar(Usuario destino, String texto) throws Exception {
        return mvc.perform(post("/api/gestao/usuarios/{id}/notificacoes", destino.getId()).session(sessao)
                .header(csrf.getHeaderName(), csrf.getToken()).contentType("application/json")
                .content("{\"mensagem\":\"" + texto + "\"}"));
    }
    private long quantidade() {
        return jdbc.queryForObject("SELECT COUNT(*) FROM notificacoes WHERE usuario_id IN (?,?)",
                Long.class, leitor.getId(), outro.getId());
    }
    private Usuario criar(String nome, PerfilUsuario perfil, Biblioteca unidade) {
        var usuario = new Usuario();
        usuario.setNomeUsuario(nome);
        usuario.setEmail(UUID.randomUUID() + "@biblioteca.test");
        usuario.setSenha("hash-sintetico");
        usuario.setPerfil(perfil);
        usuario.setAtivo(true);
        entidades.persist(usuario);
        entidades.persist(new VinculoUsuarioBiblioteca(usuario, unidade, perfil));
        return usuario;
    }
    private MockHttpSession sessao(Usuario usuario, String papel) {
        var sessao = new MockHttpSession();
        var contexto = SecurityContextHolder.createEmptyContext();
        contexto.setAuthentication(new UsernamePasswordAuthenticationToken(usuario.getEmail(), "teste",
                List.of(new SimpleGrantedAuthority("ROLE_" + papel))));
        sessao.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, contexto);
        return sessao;
    }
}
