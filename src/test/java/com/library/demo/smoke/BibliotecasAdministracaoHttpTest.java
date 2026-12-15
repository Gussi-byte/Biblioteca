package com.library.demo.smoke;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.HashSet;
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
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.library.demo.biblioteca.aplicacao.ConsultaBibliotecasAdministracaoService;
import com.library.demo.biblioteca.aplicacao.dto.OrdenacaoBibliotecas;
import com.library.demo.biblioteca.dominio.Biblioteca;
import com.library.demo.biblioteca.dominio.VisibilidadeBiblioteca;
import com.library.demo.biblioteca.persistencia.BibliotecaRepository;
import com.library.demo.suporte.BancoPostgresTeste;
import com.library.demo.suporte.ContadorConsultasSql;
import jakarta.persistence.EntityManager;

/** Mesmos casos em H2 ou PostgreSQL descartável; sem credenciais nem mensagens reais. */
@SpringBootTest(properties = {
    "spring.config.import=",
    "spring.datasource.url=jdbc:h2:mem:admin_bibliotecas;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
    "spring.datasource.driver-class-name=org.h2.Driver", "spring.datasource.username=sa",
    "spring.datasource.password=", "spring.jpa.hibernate.ddl-auto=validate",
    "spring.jpa.show-sql=false", "logging.level.root=WARN", "spring.main.banner-mode=off", "debug=false",
    "PORTAL_ADMIN_IDS=910001", "biblioteca.suporte.habilitado=false",
    "biblioteca.engajamento.habilitado=false",
    "spring.jpa.properties.hibernate.session_factory.statement_inspector=com.library.demo.suporte.ContadorConsultasSql",
    "spring.security.oauth2.client.registration.google.client-id=test-client-id",
    "spring.security.oauth2.client.registration.google.client-secret=test-client-secret"
})
@AutoConfigureMockMvc
@Transactional
@DirtiesContext
class BibliotecasAdministracaoHttpTest {
    private static final String ROTA = "/portal/administracao/bibliotecas/dados";
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired EntityManager entidades;
    @Autowired BibliotecaRepository bibliotecas;
    @Autowired ConsultaBibliotecasAdministracaoService consulta;
    private Biblioteca publica, privada;

    @DynamicPropertySource
    static void postgres(DynamicPropertyRegistry registro) {
        BancoPostgresTeste.configurarSeInformado(registro);
    }

    @BeforeEach
    void preparar() {
        for (long id : List.of(910001L, 910002L)) {
            jdbc.update("""
                insert into usuarios (id, nome_usuario, email, senha, perfil, ativo, criado_em, atualizado_em)
                values (?, ?, ?, 'senha-sintetica', 'ADMINISTRADOR', true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
                """, id, "Conta sintética " + id, "conta" + id + "@teste.local");
        }
        publica = new Biblioteca("Mesmo nome", "admin-publica-teste");
        publica.publicar();
        publica.atualizarDadosPublicos("Descrição não exposta na lista", "Rua não exposta", "Recife", "Brasil");
        privada = new Biblioteca("Mesmo nome", "admin-privada-teste");
        privada.desativar();
        entidades.persist(publica);
        entidades.persist(privada);
        entidades.flush();
    }

    @Test
    void exigeAutorizacaoGlobalMesmoParaAdministradorInstitucional() throws Exception {
        mvc.perform(get(ROTA)).andExpect(status().is3xxRedirection());
        mvc.perform(get(ROTA).session(sessao(910002))).andExpect(status().isForbidden());
        mvc.perform(get(ROTA).session(sessao(910001))).andExpect(status().isOk())
            .andExpect(header().string("Cache-Control", "no-store"))
            .andExpect(jsonPath("$.itens").isArray())
            .andExpect(jsonPath("$.itens[0].email").doesNotExist())
            .andExpect(jsonPath("$.resumo.total").isNumber());
        jdbc.update("update usuarios set ativo = false where id = 910001");
        entidades.clear();
        mvc.perform(get(ROTA).session(sessao(910001))).andExpect(status().isForbidden());
    }

    @Test
    void filtraInstituicoesPrivadasInativasSemPublicarOuCriarVinculos() throws Exception {
        long vinculos = jdbc.queryForObject("select count(*) from usuario_biblioteca", Long.class);
        mvc.perform(get(ROTA).session(sessao(910001)).param("visibilidade", "PRIVADA").param("ativa", "false"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.total").value(1))
            .andExpect(jsonPath("$.itens[0].id").value(privada.getId()))
            .andExpect(jsonPath("$.itens[0].visibilidade").value("PRIVADA"))
            .andExpect(jsonPath("$.itens[0].ativa").value(false));
        assertEquals(vinculos, jdbc.queryForObject("select count(*) from usuario_biblioteca", Long.class));
        assertEquals(VisibilidadeBiblioteca.PRIVADA, privada.getVisibilidade());
    }

    @Test
    void paginacaoTemDesempatePorIdETotalReal() {
        var autenticacao = autenticacao(910001);
        var ids = new HashSet<Long>();
        long total = bibliotecas.count();
        for (int pagina = 0; pagina < total; pagina++) {
            var resultado = consulta.consultar(autenticacao, pagina, 1, null, null, "", OrdenacaoBibliotecas.NOME_ASC);
            assertEquals(total, resultado.total());
            assertEquals(total, resultado.paginas());
            assertEquals(1, resultado.itens().size());
            assertTrue(ids.add(resultado.itens().getFirst().id()), "Uma instituição apareceu em duas páginas.");
        }
        assertEquals(total, ids.size());
        assertEquals(0, consulta.consultar(autenticacao, (int) total, 1, null, null, "", OrdenacaoBibliotecas.NOME_ASC).itens().size());
    }

    @Test
    void consultasDeListagemNaoCrescemComNumeroDeBibliotecas() {
        for (int i = 0; i < 25; i++) entidades.persist(new Biblioteca("Instituição " + i, "instituicao-admin-" + i));
        entidades.flush();
        entidades.clear();
        try (var captura = ContadorConsultasSql.iniciar()) {
            var pagina = consulta.consultar(autenticacao(910001), 0, 12, null, null, "", OrdenacaoBibliotecas.NOME_ASC);
            assertEquals(12, pagina.itens().size());
            var leituras = captura.consultas().stream().filter(sql -> sql.contains(" from bibliotecas ")).toList();
            assertEquals(3, leituras.size(), "Uma consulta paginada, uma contagem e um resumo; sem N+1.");
            assertTrue(leituras.stream().anyMatch(sql -> sql.contains("fetch first") || sql.contains("limit")));
        }
    }

    @Test
    void parametrosInvalidosNaoAmpliamConsulta() throws Exception {
        for (String[] caso : List.of(new String[]{"pagina", "-1"}, new String[]{"pagina", "2147483647"},
                new String[]{"tamanho", "0"}, new String[]{"tamanho", "25"},
                new String[]{"visibilidade", "PUBLICA' OR 1=1"}, new String[]{"ativa", "desconhecida"}, new String[]{"ordem", "nome;delete"},
                new String[]{"busca", "x".repeat(121)})) {
            mvc.perform(get(ROTA).session(sessao(910001)).param(caso[0], caso[1]))
                .andExpect(status().isBadRequest());
        }
    }

    @Test
    void resultadoVazioPreservaMetadadosDePaginacao() {
        publica.desativar();
        entidades.flush();
        var resultado = consulta.consultar(autenticacao(910001), 0, 12, VisibilidadeBiblioteca.PRIVADA, true, "", OrdenacaoBibliotecas.NOME_ASC);
        assertEquals(0, resultado.total());
        assertEquals(1, resultado.paginas());
        assertTrue(resultado.itens().isEmpty());
    }

    @Test
    void abaRenderizaContratoDeLeituraSemPrometerAcoesAindaNaoImplementadas() throws Exception {
        var html = mvc.perform(get("/portal/administracao").session(sessao(910001)))
            .andExpect(status().isOk()).andReturn().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
        assertTrue(html.contains("data-admin-libraries"));
        assertTrue(html.contains("data-libraries-refresh"));
        assertTrue(html.contains("data-libraries-pagination"));
        assertFalse(html.contains("admin-status-bibliotecas"));
        assertFalse(html.contains("conta910002@teste.local"));
    }


    @Test
    void buscaPorCidadeOuNomeSemInterpretarCuringas() throws Exception {
        publica.atualizarDadosPublicos("Acervo de estudo", "Rua de teste", "Recife", "Brasil");
        publica.alterarNome("Biblioteca 100%_!");
        entidades.flush();
        mvc.perform(get(ROTA).session(sessao(910001)).param("busca", "  RECIFE  "))
            .andExpect(status().isOk()).andExpect(jsonPath("$.total").value(1))
            .andExpect(jsonPath("$.itens[0].id").value(publica.getId()))
            .andExpect(jsonPath("$.itens[0].descricao").value("Acervo de estudo"))
            .andExpect(jsonPath("$.itens[0].localizacao").value("Rua de teste"));
        mvc.perform(get(ROTA).session(sessao(910001)).param("busca", "%_!"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.total").value(1));
        mvc.perform(get(ROTA).session(sessao(910001)).param("busca", "' OR 1=1 --"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.total").value(0));
    }

    @Test
    void resumoDaRedeNaoMudaComFiltroOuPaginaVazia() {
        var completo = consulta.consultar(autenticacao(910001), 0, 12, null, null, "", OrdenacaoBibliotecas.NOME_ASC);
        var filtrado = consulta.consultar(autenticacao(910001), 0, 1, VisibilidadeBiblioteca.PRIVADA, false, "", OrdenacaoBibliotecas.NOME_ASC);
        var vazio = consulta.consultar(autenticacao(910001), 0, 12, null, null, "sem-resultados-xx", OrdenacaoBibliotecas.RECENTES);
        assertEquals(completo.resumo(), filtrado.resumo());
        assertEquals(completo.resumo(), vazio.resumo());
        assertEquals(0, vazio.total());
        assertTrue(completo.resumo().total() >= 3);
        assertEquals(completo.resumo().total(), completo.resumo().publicas() + completo.resumo().privadas());
        assertEquals(completo.resumo().total(), completo.resumo().ativas() + completo.resumo().inativas());
        assertEquals(1, filtrado.total());
    }

    @Test
    void ordenacoesUsamCamposPermitidosEDesempateEstavel() {
        publica.alterarNome("ZZZ Biblioteca");
        privada.alterarNome("AAA Biblioteca");
        entidades.flush();
        var asc = consulta.consultar(autenticacao(910001), 0, 1, null, null, "", OrdenacaoBibliotecas.NOME_ASC);
        var desc = consulta.consultar(autenticacao(910001), 0, 1, null, null, "", OrdenacaoBibliotecas.NOME_DESC);
        assertEquals(privada.getId(), asc.itens().getFirst().id());
        assertEquals(publica.getId(), desc.itens().getFirst().id());
        jdbc.update("update bibliotecas set atualizado_em = ? where id = ?", java.time.LocalDateTime.of(2099, 1, 1, 12, 0), privada.getId());
        entidades.clear();
        var recente = consulta.consultar(autenticacao(910001), 0, 1, null, null, "", OrdenacaoBibliotecas.RECENTES);
        assertEquals(privada.getId(), recente.itens().getFirst().id());
    }

    private UsernamePasswordAuthenticationToken autenticacao(long id) {
        return UsernamePasswordAuthenticationToken.authenticated("conta" + id + "@teste.local", null,
                List.of(new SimpleGrantedAuthority("ROLE_ADMINISTRADOR")));
    }

    private MockHttpSession sessao(long id) {
        var contexto = SecurityContextHolder.createEmptyContext();
        contexto.setAuthentication(autenticacao(id));
        var sessao = new MockHttpSession();
        sessao.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, contexto);
        return sessao;
    }
}
