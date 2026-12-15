package com.library.demo.acervo.integracao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import com.library.demo.acervo.aplicacao.ConsultaAcervoService;
import com.library.demo.acervo.compatibilidade.Obra;
import com.library.demo.biblioteca.dominio.Biblioteca;
import com.library.demo.biblioteca.web.sessao.ContextoBibliotecaSessao;
import com.library.demo.catalogo.dominio.Autor;
import com.library.demo.catalogo.dominio.Categoria;
import com.library.demo.suporte.BancoPostgresTeste;
import com.library.demo.suporte.ContadorConsultasSql;

import jakarta.persistence.EntityManager;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import com.library.demo.acervo.dominio.ConsultaCatalogo;
import com.library.demo.acervo.aplicacao.dto.PaginaAcervoResponse;
import com.library.demo.catalogo.dominio.TipoObra;
import com.library.demo.reserva.dominio.Reserva;
import com.library.demo.reserva.aplicacao.ReservaService;
import com.library.demo.usuario.dominio.Usuario;
import com.library.demo.acervo.compatibilidade.SincronizadorAcervoLegado;
import com.library.demo.acervo.persistencia.RegistroAcervoRepository;

/** Orçamento de SQL com persistência real, sem cache de primeiro nível aquecido. */
@SpringBootTest(properties = {
        "spring.config.import=",
        "spring.datasource.hikari.maximum-pool-size=2",
        "spring.datasource.hikari.minimum-idle=0",
        "spring.datasource.url=jdbc:h2:mem:consulta_acervo_lotes;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=validate",
        "spring.jpa.show-sql=false",
        "spring.jpa.properties.hibernate.session_factory.statement_inspector=com.library.demo.suporte.ContadorConsultasSql",
        "biblioteca.logs.persistir=false",
        "biblioteca.engajamento.habilitado=false",
        "biblioteca.suporte.habilitado=false",
        "REMEMBER_ME_KEY=chave-sintetica-apenas-para-integracao",
        "logging.level.root=WARN",
        "spring.main.banner-mode=off",
        "debug=false",
        "spring.security.oauth2.client.registration.google.client-id=test-client-id",
        "spring.security.oauth2.client.registration.google.client-secret=test-client-secret"
})
@Transactional
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class ConsultaAcervoJpaTest {

    @DynamicPropertySource
    static void configurarPostgresIsolado(DynamicPropertyRegistry propriedades) {
        BancoPostgresTeste.configurarSeInformado(propriedades);
    }

    @Autowired
    private EntityManager entidades;
    @Autowired
    private ConsultaAcervoService consulta;
    @Autowired
    private ContextoBibliotecaSessao contexto;

    @Autowired private MockMvc mvc;
    @Autowired private ReservaService reservas;
    @Autowired private SincronizadorAcervoLegado estrutura;
    @Autowired private RegistroAcervoRepository registros;
    private MockHttpSession sessao;
    private Biblioteca biblioteca;

    @BeforeEach
    void selecionarBibliotecaIsolada() {
        biblioteca = criarBiblioteca();
        var requisicao = new MockHttpServletRequest();
        sessao = new MockHttpSession();
        requisicao.setSession(sessao);
        contexto.selecionar(sessao, biblioteca.getSlug());
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(requisicao));
    }

    @AfterEach
    void liberarContexto() {
        RequestContextHolder.resetRequestAttributes();
    }

    @ParameterizedTest
    @CsvSource({"1, 5", "30, 5", "120, 5"})
    void listarPreservaRelacionamentosEIsolamentoComConsultasLimitadas(int quantidade, int limiteSql) {
        Map<Long, Obra> esperadas = new HashMap<>();
        for (int indice = 0; indice < quantidade; indice++) {
            Obra obra = criarObra(biblioteca, indice);
            esperadas.put(obra.getId(), obra);
        }
        criarObra(criarBiblioteca(), quantidade);
        entidades.flush();
        entidades.clear();

        try (var captura = ContadorConsultasSql.iniciar()) {
            var pagina = consulta.listarObras(filtro(0, 36, "", "livre", null, null, null, "titulo"));
            var resultado = pagina.itens();

            assertEquals(quantidade, pagina.totalItens());
            assertEquals(Math.min(36, quantidade), resultado.size());
            assertTrue(esperadas.keySet().containsAll(resultado.stream().map(item -> item.getId()).toList()));
            for (var item : resultado) {
                Obra esperada = esperadas.get(item.getId());
                assertEquals(esperada.getTitulo(), item.getTitulo());
                assertEquals(new HashSet<>(esperada.getAutores().stream().map(autor -> autor.getNome()).toList()),
                        new HashSet<>(item.getAutores()));
                assertEquals(new HashSet<>(esperada.getCategorias().stream().map(categoria -> categoria.getNome()).toList()),
                        new HashSet<>(item.getCategorias()));
                assertEquals(2, item.getAutores().size());
                assertEquals(2, item.getCategorias().size());
            }
            assertTrue(captura.consultas().size() <= limiteSql,
                    () -> "Catálogo com " + quantidade + " obras excedeu o orçamento de " + limiteSql
                            + " consultas: " + captura.consultas().size());
            System.out.printf("CATALOGO_SQL obras=%d consultas=%d limite=%d%n",
                    quantidade, captura.consultas().size(), limiteSql);
        }
    }

    @Test
    void catalogoVazioNaoIncluiObrasDeOutraBiblioteca() {
        criarObra(criarBiblioteca(), 0);
        entidades.flush();
        entidades.clear();

        try (var captura = ContadorConsultasSql.iniciar()) {
            assertTrue(consulta.listarObras(filtro(0, 36, "", "livre", null, null, null, "titulo")).itens().isEmpty());
            assertTrue(captura.consultas().size() <= 2);
        }
    }

    @Test
    void obraSemAutoresECategoriasMantemListasVazias() {
        var obra = new Obra();
        obra.associarBiblioteca(biblioteca);
        obra.setTitulo("Obra sem relacionamentos");
        entidades.persist(obra);
        entidades.flush();
        entidades.clear();

        var resultado = consulta.listarObras(filtro(0, 36, "", "livre", null, null, null, "titulo")).itens();
        assertEquals(1, resultado.size());
        assertEquals(obra.getId(), resultado.getFirst().getId());
        assertTrue(resultado.getFirst().getAutores().isEmpty());
        assertTrue(resultado.getFirst().getCategorias().isEmpty());
    }

    private Biblioteca criarBiblioteca() {
        var nova = new Biblioteca("Biblioteca de integração", "catalogo-" + UUID.randomUUID());
        nova.publicar();
        entidades.persist(nova);
        return nova;
    }

    private Obra criarObra(Biblioteca instituicao, int indice) {
        var autor = new Autor("Autor " + indice);
        var coautor = new Autor("Coautor " + indice);
        entidades.persist(autor);
        entidades.persist(coautor);
        var categoria = criarCategoria("Categoria " + indice);
        var outraCategoria = criarCategoria("Outra categoria " + indice);
        var obra = new Obra();
        obra.associarBiblioteca(instituicao);
        obra.setTitulo("Obra " + String.format("%04d", indice));
        obra.getAutores().addAll(List.of(autor, coautor));
        obra.getCategorias().addAll(List.of(categoria, outraCategoria));
        entidades.persist(obra);
        return obra;
    }

    private Categoria criarCategoria(String nome) {
        var categoria = new Categoria();
        categoria.setNome(nome + " " + UUID.randomUUID());
        entidades.persist(categoria);
        return categoria;
    }

    private ConsultaCatalogo filtro(int pagina, int tamanho, String termo, String campo,
            List<TipoObra> tipos, List<String> periodos, List<String> categorias, String ordem) {
        return new ConsultaCatalogo(pagina, tamanho, termo, campo, tipos, periodos, categorias, ordem);
    }

    @Test
    void paginaSemRepeticoesComDesempateEReajusteAposExclusao() {
        var ids = new java.util.ArrayList<Long>();
        for (int i = 0; i < 25; i++) {
            var obra = criarObra(biblioteca, i);
            obra.setTitulo("Título repetido");
            ids.add(obra.getId());
        }
        entidades.flush();
        entidades.clear();
        var recebidos = new java.util.ArrayList<Long>();
        for (int pagina = 0; pagina < 4; pagina++) {
            var resultado = consulta.listarObras(filtro(pagina, 8, "", "livre", null, null, null, "titulo"));
            assertEquals(25, resultado.totalItens());
            assertEquals(4, resultado.totalPaginas());
            recebidos.addAll(resultado.itens().stream().map(item -> item.getId()).toList());
        }
        assertEquals(ids, recebidos);
        entidades.remove(entidades.find(Obra.class, ids.getLast()));
        entidades.flush();
        entidades.clear();
        var ultima = consulta.listarObras(filtro(3, 8, "", "livre", null, null, null, "titulo"));
        assertEquals(2, ultima.pagina());
        assertEquals(24, ultima.totalItens());
        assertEquals(8, ultima.itens().size());
    }

    @Test
    void filtraAntesDePaginarComAcentosCuringasLiteraisEContagensGlobais() {
        var historia = obraNomeada("História do Brasil", "José", TipoObra.LIVRO, 2022, "Histórico");
        var revista = obraNomeada("Revista de Ciências", "Maria", TipoObra.REVISTA, 2018, "Acadêmico");
        var literal = obraNomeada("Livro 100% literal_", "Zena", TipoObra.LIVRO, null, "Romance");
        criarObra(criarBiblioteca(), 500);
        entidades.flush();
        entidades.clear();

        assertEquals(historia.getId(), buscar("historia", "titulo").itens().getFirst().getId());
        assertEquals(historia.getId(), buscar("jose", "autor").itens().getFirst().getId());
        assertEquals(revista.getId(), buscar("academico", "assunto").itens().getFirst().getId());
        assertEquals(revista.getId(), buscar("2018", "livre").itens().getFirst().getId());
        assertEquals(literal.getId(), buscar("%", "titulo").itens().getFirst().getId());
        assertEquals(1, buscar("_", "titulo").totalItens());
        assertEquals(0, buscar("' or 1=1", "livre").totalItens());
        assertEquals(1, consulta.listarObras(filtro(0, 1, "", "livre", List.of(TipoObra.LIVRO),
                List.of("2020+"), List.of("HISTORICO"), "titulo")).totalItens());
        assertEquals(0, consulta.listarObras(filtro(0, 1, "", "livre", List.of(TipoObra.LIVRO),
                List.of("2010-2019"), null, "titulo")).totalItens());
        assertEquals(List.of(revista.getId(), historia.getId(), literal.getId()),
                consulta.listarObras(filtro(0, 36, "", "livre", null, null, null, "antigos"))
                        .itens().stream().map(item -> item.getId()).toList());
        assertEquals(List.of(historia.getId(), revista.getId(), literal.getId()),
                consulta.listarObras(filtro(0, 36, "", "livre", null, null, null, "autor"))
                        .itens().stream().map(item -> item.getId()).toList());

        var contagens = consulta.filtros(0, 1);
        assertEquals(2, contagens.tipos().get("LIVRO"));
        assertEquals(1, contagens.tipos().get("REVISTA"));
        assertEquals(1, contagens.periodos().get("2020+"));
        assertEquals(1, contagens.periodos().get("2010-2019"));
        assertEquals(3, contagens.totalCategorias());
        assertTrue(contagens.haMais());
        assertEquals("Acadêmico", contagens.categorias().getFirst().nome());
    }

    @Test
    void categoriasTambemSaoPaginadasSemEsconderAsUltimas() {
        var obra = obraNomeada("Catálogo extenso", "Autora", TipoObra.LIVRO, 2024, "Categoria 000");
        for (int i = 1; i < 101; i++) {
            var categoria = new Categoria();
            categoria.setNome("Categoria " + String.format("%03d", i));
            entidades.persist(categoria);
            obra.getCategorias().add(categoria);
        }
        entidades.flush();
        entidades.clear();
        var total = new java.util.HashSet<String>();
        for (int pagina = 0; pagina < 4; pagina++) {
            var dados = consulta.filtros(pagina, 30);
            assertEquals(101, dados.totalCategorias());
            assertTrue(dados.categorias().size() <= 30);
            dados.categorias().forEach(c -> total.add(c.nome()));
        }
        assertEquals(101, total.size());
        assertEquals(1, consulta.listarObras(filtro(0, 12, "", "livre", null, null,
                List.of("Categoria 100"), "titulo")).totalItens());
    }

    @Test
    void contratoHttpEParametrosInvalidosNaoLiberamConsultaIntegral() throws Exception {
        for (int i = 0; i < 25; i++) criarObra(biblioteca, i);
        entidades.flush();
        mvc.perform(get("/api/acervo").session(sessao))
                .andExpect(status().isOk()).andExpect(jsonPath("$.itens.length()").value(12))
                .andExpect(jsonPath("$.totalItens").value(25)).andExpect(header().string("Cache-Control", "no-store"));
        for (String consulta : List.of("pagina=-1", "tamanho=0", "tamanho=37", "pagina=2147483647&tamanho=36",
                "campo=injetado", "ordem=injetado", "periodos=invalido", "tipos=invalido")) {
            mvc.perform(get("/api/acervo?" + consulta).session(sessao)).andExpect(status().isBadRequest());
        }
        mvc.perform(get("/api/acervo/filtros?tamanho=101").session(sessao)).andExpect(status().isBadRequest());
    }

    @Test
    void reservasVisiveisNaoCarregamHistoricoNemDadosDeOutrasContasOuBibliotecas() throws Exception {
        var obra = obraNomeada("Obra visível", "Autora", TipoObra.LIVRO, 2024, "Gênero");
        var conta = usuario("leitor");
        var outraConta = usuario("outra");
        estrutura.criarPara(obra);
        var registro = registros.findByObraLegadaIdAndBibliotecaId(obra.getId(), biblioteca.getId()).orElseThrow();
        for (int i = 0; i < 100; i++) {
            var encerrada = Reserva.builder().obra(obra).registroAcervo(registro).usuario(conta).build();
            encerrada.cancelar(java.time.LocalDateTime.now());
            entidades.persist(encerrada);
        }
        var pessoal = Reserva.builder().obra(obra).registroAcervo(registro).usuario(conta).build();
        entidades.persist(pessoal);
        entidades.persist(Reserva.builder().obra(obra).registroAcervo(registro).usuario(outraConta).build());
        var estrangeira = criarObra(criarBiblioteca(), 999);
        entidades.flush();
        entidades.clear();
        try (var sql = ContadorConsultasSql.iniciar()) {
            var resultado = reservas.consultarNoAcervo(conta.getId(), List.of(obra.getId(), estrangeira.getId()));
            assertEquals(1, resultado.size());
            assertEquals(pessoal.getId(), resultado.getFirst().id());
            assertTrue(resultado.getFirst().podeCancelar());
            assertTrue(sql.consultas().size() <= 2);
        }
        var seguranca = SecurityContextHolder.createEmptyContext();
        seguranca.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(conta.getEmail(), null,
                List.of(new SimpleGrantedAuthority("ROLE_LEITOR"))));
        sessao.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, seguranca);
        mvc.perform(get("/api/reservas/minhas/no-acervo").session(sessao).param("obras", obra.getId().toString()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(pessoal.getId()))
                .andExpect(jsonPath("$[0].podeCancelar").value(true))
                .andExpect(jsonPath("$[0].usuario").doesNotExist());
        mvc.perform(get("/api/reservas/minhas/no-acervo").session(sessao).param("obras", "0"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/reservas/minhas/no-acervo").session(sessao)
                .param("obras", java.util.stream.IntStream.rangeClosed(1, 37).mapToObj(String::valueOf).toArray(String[]::new)))
                .andExpect(status().isBadRequest());
    }

    private PaginaAcervoResponse buscar(String termo, String campo) {
        return consulta.listarObras(filtro(0, 1, termo, campo, null, null, null, "titulo"));
    }

    private Obra obraNomeada(String titulo, String autor, TipoObra tipo, Integer ano, String genero) {
        var a = new Autor(autor);
        entidades.persist(a);
        var c = new Categoria();
        c.setNome(genero);
        entidades.persist(c);
        var obra = new Obra();
        obra.associarBiblioteca(biblioteca);
        obra.setTitulo(titulo);
        obra.setTipo(tipo);
        obra.setAnoPublicacao(ano);
        obra.getAutores().add(a);
        obra.getCategorias().add(c);
        entidades.persist(obra);
        return obra;
    }

    private Usuario usuario(String nome) {
        var conta = new Usuario();
        conta.setNomeUsuario(nome + UUID.randomUUID());
        conta.setEmail(UUID.randomUUID() + "@biblioteca.test");
        conta.setSenha("hash-sintetico");
        entidades.persist(conta);
        return conta;
    }

    @Test
    void nomesDeCategoriasComSeparadoresSaoValoresLiteraisNoHttp() throws Exception {
        obraNomeada("Assunto literal", "Autora", TipoObra.LIVRO, 2024, "História, Brasil & 100%_!");
        entidades.flush();
        mvc.perform(get("/api/acervo").session(sessao).param("categorias", "História, Brasil & 100%_!"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalItens").value(1))
                .andExpect(jsonPath("$.itens[0].titulo").value("Assunto literal"));
    }
}
