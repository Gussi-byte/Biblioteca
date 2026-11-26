package com.library.demo.usuario.integracao;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import javax.sql.DataSource;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;

import com.library.demo.biblioteca.aplicacao.ServicoBibliotecaAtual;
import com.library.demo.biblioteca.dominio.Biblioteca;
import com.library.demo.biblioteca.dominio.VinculoUsuarioBiblioteca;
import com.library.demo.suporte.ContadorConsultasSql;
import com.library.demo.suporte.BancoPostgresTeste;
import com.library.demo.usuario.aplicacao.ConsultaGestaoUsuariosService;
import com.library.demo.usuario.dominio.PerfilUsuario;
import com.library.demo.usuario.dominio.Usuario;

/**
 * Casos iguais em H2 ou no PostgreSQL isolado informado por TEST_POSTGRES_URL.
 */
@SpringBootTest(properties = {
        "spring.config.import=",
        "spring.datasource.url=jdbc:h2:mem:paginacao_usuarios;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa", "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=validate", "spring.jpa.show-sql=false",
        "spring.jpa.properties.hibernate.query.fail_on_pagination_over_collection_fetch=true",
        "spring.jpa.properties.hibernate.session_factory.statement_inspector=com.library.demo.suporte.ContadorConsultasSql",
        "logging.level.root=WARN", "spring.main.banner-mode=off", "debug=false",
        "biblioteca.reserva.verificacao-expiracao-ms=3600000",
        "biblioteca.notificacao.verificacao-lembretes-ms=3600000",
        "spring.security.oauth2.client.registration.google.client-id=test-client-id",
        "spring.security.oauth2.client.registration.google.client-secret=test-client-secret"
})
@AutoConfigureMockMvc
@Transactional
@DirtiesContext
class PaginacaoGestaoUsuariosIntegrationTest {
    @Autowired
    private EntityManager entidades;
    @Autowired
    private ServicoBibliotecaAtual bibliotecaAtual;
    @Autowired
    private ConsultaGestaoUsuariosService consultas;
    @Autowired
    private MockMvc mvc;
    @Autowired
    private DataSource banco;

    private Biblioteca biblioteca;
    private Usuario administrador;
    private String prefixo;

    @DynamicPropertySource
    static void configurarPostgresIsolado(DynamicPropertyRegistry registro) {
        BancoPostgresTeste.configurarSeInformado(registro);
    }

    @BeforeEach
    void preparar() {
        biblioteca = bibliotecaAtual.obter();
        prefixo = "Pag-" + UUID.randomUUID();
        administrador = vincular(biblioteca, "Operador " + UUID.randomUUID(), PerfilUsuario.ADMINISTRADOR).getUsuario();
    }

    @Test
    void deveLimitarSQLOrdenarSemRepeticoesEPreservarTotaisGlobais() throws Exception {
        try (var conexao = banco.getConnection()) {
            var metadados = conexao.getMetaData();
            assertEquals(System.getenv("TEST_POSTGRES_URL") == null ? "H2" : "PostgreSQL",
                    metadados.getDatabaseProductName());
            System.out.println("BANCO_PAGINACAO " + metadados.getDatabaseProductName()
                    + " " + metadados.getDatabaseProductVersion());
        }
        var resumoInicial = consultas.listar(administrador.getId(), 0, 10, prefixo, "", "").resumo();
        List<Usuario> usuarios = new ArrayList<>();
        for (int i = 0; i < 23; i++)
            usuarios.add(vincular(biblioteca,
                    prefixo + String.format(" Pessoa %02d", i), PerfilUsuario.LEITOR).getUsuario());
        entidades.flush();
        entidades.clear();
        var primeira = consultas.listar(administrador.getId(), 0, 10, prefixo, "", "");
        assertEquals(10, primeira.itens().size());
        assertEquals(23, primeira.totalItens());
        assertEquals(3, primeira.totalPaginas());
        assertEquals(resumoInicial.total() + 23, primeira.resumo().total());
        assertEquals(resumoInicial.ativos() + 23, primeira.resumo().ativos());
        assertEquals(resumoInicial.equipe(), primeira.resumo().equipe());

        entidades.clear();
        try (var captura = ContadorConsultasSql.iniciar()) {
            var segunda = consultas.listar(administrador.getId(), 1, 10, prefixo, "", "");
            assertEquals(10, segunda.itens().size());
            assertTrue(captura.consultas().stream().map(sql -> sql.toLowerCase(Locale.ROOT))
                    .anyMatch(
                            sql -> sql.contains("order by") && (sql.contains("fetch first") || sql.contains("limit"))));
            assertTrue(captura.consultas().size() <= 5, "SQL não deve crescer por usuário.");
            assertEquals(primeira.resumo(), segunda.resumo());
            var ultima = consultas.listar(administrador.getId(), 2, 10, prefixo, "", "");
            assertEquals(3, ultima.itens().size());
            List<Long> ids = new ArrayList<>();
            for (var pagina : List.of(primeira, segunda, ultima))
                pagina.itens().forEach(item -> ids.add(item.getId()));
            assertEquals(23, new HashSet<>(ids).size());
            assertEquals(usuarios.stream().sorted(Comparator.comparing((Usuario usuario) -> usuario.getNomeUsuario()))
                    .map(usuario -> usuario.getId()).toList(), ids);
            System.out.println("PAGINACAO_USUARIOS paginas=3 itens=10/10/3 total=23 limiteSQL=confirmado");
        }
    }

    @Test
    void deveFiltrarAcentosPerfilESuspensaoAntesDePaginar() {
        var ativo = vincular(biblioteca, prefixo + " Álvaro", PerfilUsuario.LEITOR);
        var suspenso = vincular(biblioteca, prefixo + " Alvaro suspenso", PerfilUsuario.BIBLIOTECARIO);
        suspenso.desativar();
        vincular(biblioteca, prefixo + " Álvaro global", PerfilUsuario.LEITOR).getUsuario().setAtivo(false);
        entidades.flush();
        var leitores = consultas.listar(administrador.getId(), 0, 1, prefixo + " alvaro", "LEITOR", "ativo");
        assertEquals(1, leitores.totalItens());
        assertEquals(ativo.getUsuario().getId(), leitores.itens().getFirst().getId());
        var suspensos = consultas.listar(administrador.getId(), 0, 1, prefixo + " alvaro", "", "suspenso");
        assertEquals(2, suspensos.totalItens());
        assertEquals(2, suspensos.totalPaginas());
        assertEquals(0, consultas.listar(administrador.getId(), 0, 10, "' OR 1=1 --", "", "").totalItens());
    }

    @Test
    void curingasDevemSerLiteraisENaoAmpliarABusca() {
        var literal = vincular(biblioteca, prefixo + " 100% Usuario_A", PerfilUsuario.LEITOR);
        vincular(biblioteca, prefixo + " 1000 UsuarioBA", PerfilUsuario.LEITOR);
        entidades.flush();
        var pagina = consultas.listar(administrador.getId(), 0, 10, "100% Usuario_A", "", "");
        assertEquals(1, pagina.totalItens());
        assertEquals(literal.getUsuario().getId(), pagina.itens().getFirst().getId());
    }

    @Test
    void deveReajustarPaginaAposRemoverUltimoVinculoERetornarVazioCoerente() {
        VinculoUsuarioBiblioteca ultimo = null;
        for (int i = 0; i < 11; i++)
            ultimo = vincular(biblioteca, prefixo + String.format(" %02d", i), PerfilUsuario.LEITOR);
        entidades.flush();
        assertEquals(1, consultas.listar(administrador.getId(), 1, 10, prefixo, "", "").itens().size());
        entidades.remove(Objects.requireNonNull(ultimo));
        entidades.flush();
        var pagina = consultas.listar(administrador.getId(), 1, 10, prefixo, "", "");
        assertEquals(0, pagina.pagina());
        assertEquals(10, pagina.itens().size());
        var vazio = consultas.listar(administrador.getId(), 99, 10, "inexistente-" + UUID.randomUUID(), "", "");
        assertEquals(0, vazio.pagina());
        assertEquals(0, vazio.totalItens());
        assertEquals(1, vazio.totalPaginas());
        assertTrue(vazio.itens().isEmpty());
    }

    @Test
    void apiDevePreservarIsolamentoPermissoesEExcluirCredenciais() throws Exception {
        var resumoInicial = consultas.listar(administrador.getId(), 0, 10, prefixo, "", "").resumo();
        var local = vincular(biblioteca, prefixo + " Local", PerfilUsuario.LEITOR);
        Biblioteca outra = new Biblioteca("Outra biblioteca", "outra-" + UUID.randomUUID());
        entidades.persist(outra);
        vincular(outra, prefixo + " Externo", PerfilUsuario.ADMINISTRADOR);
        criarUsuario(prefixo + " Portal sem vínculo");
        entidades.flush();
        mvc.perform(get("/api/gestao/usuarios").session(sessao(administrador, "ADMINISTRADOR"))
                .param("busca", prefixo).param("bibliotecaId", outra.getId().toString()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalItens").value(1))
                .andExpect(jsonPath("$.resumo.total").value(resumoInicial.total() + 1))
                .andExpect(jsonPath("$.resumo.equipe").value(resumoInicial.equipe()))
                .andExpect(jsonPath("$.itens[0].id").value(local.getUsuario().getId()))
                .andExpect(jsonPath("$.itens[0].podeAlterarPerfil").value(true))
                .andExpect(jsonPath("$.itens[0].senha").doesNotExist())
                .andExpect(jsonPath("$.itens[0].googleSubject").doesNotExist());
        mvc.perform(get("/api/gestao/usuarios").session(sessao(local.getUsuario(), "LEITOR")))
                .andExpect(status().isForbidden());
    }

    @Test
    void apiDeveRecusarPaginasTamanhosEFiltrosInvalidos() throws Exception {
        for (String[] parametro : List.of(new String[] { "pagina", "-1" }, new String[] { "tamanho", "0" },
                new String[] { "tamanho", "16" }, new String[] { "pagina", "2147483647" },
                new String[] { "perfil", "SUPERADMIN" }, new String[] { "status", "desconhecido" },
                new String[] { "busca", "x".repeat(121) })) {
            mvc.perform(get("/api/gestao/usuarios").session(sessao(administrador, "ADMINISTRADOR"))
                    .param(parametro[0], parametro[1])).andExpect(status().isBadRequest());
        }
    }

    private VinculoUsuarioBiblioteca vincular(Biblioteca unidade, String nome, PerfilUsuario perfil) {
        var vinculo = new VinculoUsuarioBiblioteca(criarUsuario(nome), unidade, perfil);
        entidades.persist(vinculo);
        return vinculo;
    }

    private MockHttpSession sessao(Usuario usuario, String papel) {
        var contexto = SecurityContextHolder.createEmptyContext();
        contexto.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(usuario.getEmail(), null,
                List.of(new SimpleGrantedAuthority("ROLE_" + papel))));
        var sessao = new MockHttpSession();
        sessao.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, contexto);
        return sessao;
    }

    private Usuario criarUsuario(String nome) {
        Usuario usuario = new Usuario();
        usuario.setNomeUsuario(nome);
        usuario.setEmail(UUID.randomUUID() + "@biblioteca.test");
        usuario.setSenha("senha-sintetica-sem-autenticacao");
        entidades.persist(usuario);
        return usuario;
    }
}
