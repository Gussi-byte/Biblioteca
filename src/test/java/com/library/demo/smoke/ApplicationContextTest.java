package com.library.demo.smoke;

import java.io.IOException;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import javax.swing.text.MutableAttributeSet;
import javax.swing.text.html.HTML;
import javax.swing.text.html.HTMLEditorKit;
import javax.swing.text.html.parser.ParserDelegator;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.library.demo.acervo.model.Obra;
import com.library.demo.acervo.service.ObraService;
import com.library.demo.biblioteca.servico.ServicoVinculoBiblioteca;
import com.library.demo.usuario.model.PerfilUsuario;
import com.library.demo.usuario.model.Usuario;
import com.library.demo.usuario.repository.UsuarioRepository;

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
    private ObraService obras;

    @Autowired
    private JdbcTemplate jdbc;

    @Value("${biblioteca.versao}")
    private String versaoAplicacao;

    @Test
    void flywayDeveAplicarOSchemaInicial() {
        Integer migracoesAplicadas = jdbc.queryForObject(
                "select count(*) from \"flyway_schema_history\" "
                        + "where \"version\" in ('1', '2', '3', '4', '5') and \"success\" = true",
                Integer.class);

        assertEquals(5, migracoesAplicadas);
    }

    @Test
    void paginasComIdentidadeVisualDevemRenderizar() throws Exception {
        mvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(
                        org.hamcrest.Matchers.containsString("/img/logo_generica.png")));
        mvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(content().string(
                        org.hamcrest.Matchers.containsString("/img/logo_generica.png")));
        mvc.perform(get("/cadastro"))
                .andExpect(status().isOk())
                .andExpect(content().string(
                        org.hamcrest.Matchers.containsString("/img/logo_generica.png")));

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
                .andExpect(content().string(org.hamcrest.Matchers.containsString(
                        "id=\"avatarCropModal\"")));
    }

    @Test
    void visitanteDeveSerConvidadoAoCadastroNoCabecalho() throws Exception {
        String html = mvc.perform(get("/"))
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
        assertFalse(links.stream().anyMatch(link ->
                link.href().equals("/login") && link.texto().equals("Entrar")));
    }

    @Test
    void changelogDaVersaoAtualDeveSerRenderizado() throws Exception {
        mvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString(
                        "id=\"releaseChangelog\"")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString(
                        "data-release-version=\"" + versaoAplicacao + "\"")));
    }

    @Test
    void repositorioDeveRenderizarPrimeiraObraComRelacionamentos() throws Exception {
        Obra obra = new Obra();
        obra.setTitulo("Primeira obra oficial");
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
                            "/js/acervo/repositorio.js")));
        } finally {
            obras.deletar(obra.getId());
        }
    }

    @Test
    void deveAtualizarObraSemSerializarEntidadesJpa() throws Exception {
        Obra obra = new Obra();
        obra.setTitulo("Obra antes da edição");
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
            var carregamento = mvc.perform(get("/repositorio").session(sessao))
                    .andExpect(status().isOk())
                    .andReturn();
            var csrf = (CsrfToken) carregamento.getRequest().getAttribute("_csrf");
            assertNotNull(csrf);

            mvc.perform(multipart("/api/obras/{id}", obra.getId())
                            .with(request -> {
                                request.setMethod("PUT");
                                return request;
                            })
                            .session(sessao)
                            .header(csrf.getHeaderName(), csrf.getToken())
                            .param("titulo", "Obra depois da edição")
                            .param("autorNomes", "Machado de Assis")
                            .param("categoriasNomes", "Literatura brasileira"))
                    .andExpect(status().isNoContent());

            Obra atualizada = obras.buscarPorId(obra.getId()).orElseThrow();
            assertEquals("Obra depois da edição", atualizada.getTitulo());
        } finally {
            obras.deletar(obra.getId());
        }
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
                            href = String.valueOf(atributos.getAttribute(HTML.Attribute.HREF));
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
                                    texto.toString().trim().replaceAll("\\s+", " ")));
                            href = null;
                            texto = null;
                        }
                    }
                },
                true);

        return links;
    }

    private record LinkRenderizado(String href, String texto) { }
}
