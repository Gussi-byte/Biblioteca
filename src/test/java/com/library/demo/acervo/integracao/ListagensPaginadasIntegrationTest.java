package com.library.demo.acervo.integracao;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.UUID;
import org.hibernate.SessionFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import com.library.demo.acervo.aplicacao.ConsultaRepositorioService;
import com.library.demo.acervo.compatibilidade.Obra;
import com.library.demo.acervo.compatibilidade.SincronizadorAcervoLegado;
import com.library.demo.acervo.persistencia.RegistroAcervoRepository;
import com.library.demo.biblioteca.dominio.Biblioteca;
import com.library.demo.biblioteca.dominio.VinculoUsuarioBiblioteca;
import com.library.demo.biblioteca.web.sessao.ContextoBibliotecaSessao;
import com.library.demo.catalogo.dominio.Autor;
import com.library.demo.catalogo.dominio.Categoria;
import com.library.demo.reserva.aplicacao.ReservaService;
import com.library.demo.reserva.dominio.Reserva;
import com.library.demo.reserva.dominio.SituacaoReservas;
import com.library.demo.suporte.BancoPostgresTeste;
import com.library.demo.suporte.ContextoAplicacaoHttp;
import com.library.demo.suporte.ContadorConsultasSql;
import com.library.demo.usuario.dominio.PerfilUsuario;
import com.library.demo.usuario.dominio.Usuario;
import jakarta.persistence.EntityManager;

@Transactional
@TestPropertySource(properties = {
    "spring.jpa.properties.hibernate.session_factory.statement_inspector=com.library.demo.suporte.ContadorConsultasSql",
    "spring.jpa.properties.hibernate.query.fail_on_pagination_over_collection_fetch=true",
    "spring.jpa.properties.hibernate.generate_statistics=true"
})
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class ListagensPaginadasIntegrationTest extends ContextoAplicacaoHttp {
    @DynamicPropertySource
    static void bancoIsolado(DynamicPropertyRegistry p) { BancoPostgresTeste.configurarSeInformado(p); }
    @Autowired EntityManager entidades;
    @Autowired ConsultaRepositorioService consulta;
    @Autowired ReservaService reservas;
    @Autowired ContextoBibliotecaSessao contexto;
    @Autowired SincronizadorAcervoLegado estrutura;
    @Autowired RegistroAcervoRepository registros;
    private Biblioteca biblioteca;
    private MockHttpSession sessao;

    @BeforeEach
    void preparar() {
        biblioteca = biblioteca();
        sessao = new MockHttpSession();
        var request = new MockHttpServletRequest(); request.setSession(sessao);
        contexto.selecionar(sessao, biblioteca.getSlug());
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
    }
    @AfterEach
    void limpar() { RequestContextHolder.resetRequestAttributes(); }

    @ParameterizedTest
    @ValueSource(ints = {25, 125})
    void repositorioLimitaSqlEEntidadesMesmoComMuitasObras(int quantidade) {
        for (int i=0; i<quantidade; i++) obra(biblioteca, i);
        obra(biblioteca(), 999);
        entidades.flush(); entidades.clear();
        long antes = estatisticas().getEntityLoadCount();
        try (var sql = ContadorConsultasSql.iniciar()) {
            var pagina = consulta.consultar(1, 12, "", "titulo");
            assertEquals(quantidade, pagina.getTotalElements());
            assertEquals(12, pagina.getNumberOfElements());
            assertEquals("Obra 0012", pagina.getContent().getFirst().getTitulo());
            pagina.forEach(o -> { assertEquals(1, o.getAutores().size()); assertEquals(1, o.getCategorias().size()); });
            assertTrue(sql.consultas().size() <= 6, () -> sql.consultas().toString());
            assertTrue(sql.consultas().stream().anyMatch(s -> s.contains("fetch first") || s.contains("limit")));
        }
        System.out.printf("C1_REPOSITORIO entrada=%d pagina=12 entidades=%d%n", quantidade, estatisticas().getEntityLoadCount()-antes);
        assertTrue(estatisticas().getEntityLoadCount()-antes <= 60, "Consulta materializou dados além da página");
    }

    @Test
    void filtrosGlobaisDoRepositorioNaoSeLimitamAPrimeiraPagina() {
        for (int i=0; i<30; i++) obra(biblioteca, i);
        var especial = obra(biblioteca, 40); especial.setTitulo("História 100%_!"); especial.setAnoPublicacao(1999);
        var armadilha = obra(biblioteca, 41); armadilha.setTitulo("1999 no título"); armadilha.setAnoPublicacao(2024);
        entidades.flush(); entidades.clear();
        assertEquals(especial.getId(), consulta.consultar(0, 12, "historia 100%_!", "titulo").getContent().getFirst().getId());
        assertEquals(1, consulta.consultar(0, 12, "1999", "data").getTotalElements());
        assertEquals(especial.getId(), consulta.consultar(0, 12, "Autor 40", "autores").getContent().getFirst().getId());
        assertEquals(especial.getId(), consulta.consultar(0, 12, "Categoria 40", "tag").getContent().getFirst().getId());
        assertEquals(2, consulta.consultar(999, 12, "", "titulo").getNumber());
    }

    @ParameterizedTest
    @ValueSource(ints = {25, 125})
    void reservasPaginadasNaoMaterializamTodoOHistoricoNemFazemCollectionFetch(int quantidade) {
        var conta = usuario(PerfilUsuario.LEITOR);
        for (int i=0; i<quantidade; i++) reserva(conta, obra(biblioteca, i), true);
        var outra = usuario(PerfilUsuario.LEITOR); reserva(outra, obra(biblioteca, 999), true);
        entidades.flush(); entidades.clear();
        long antes = estatisticas().getEntityLoadCount();
        try (var sql = ContadorConsultasSql.iniciar()) {
            var pagina = reservas.listarDoUsuario(conta.getId(), 0, 20, SituacaoReservas.ENCERRADAS);
            assertEquals(quantidade, pagina.totalItens()); assertEquals(20, pagina.itens().size());
            assertTrue(pagina.itens().stream().allMatch(r -> r.usuario().id().equals(conta.getId()) && !r.podeCancelar()));
            assertTrue(sql.consultas().size() <= 6, () -> sql.consultas().toString());
            assertTrue(sql.consultas().stream().anyMatch(s -> s.contains("fetch first") || s.contains("limit")));
            assertTrue(sql.consultas().stream().noneMatch(s -> s.startsWith("update") || s.startsWith("delete")));
        }
        System.out.printf("C1_RESERVAS entrada=%d pagina=20 entidades=%d%n", quantidade, estatisticas().getEntityLoadCount()-antes);
        assertTrue(estatisticas().getEntityLoadCount()-antes <= 110, "Reservas materializadas além do recorte");
    }

    @Test
    void paginasDeReservasMantemEmpateTotalFiltroEReajusteAposCancelamento() {
        var conta = usuario(PerfilUsuario.LEITOR);
        for (int i=0;i<23;i++) reserva(conta, obra(biblioteca,i), i<2);
        entidades.flush(); entidades.clear();
        var primeira = reservas.listarDoUsuario(conta.getId(),0,20,SituacaoReservas.ATIVAS);
        var segunda = reservas.listarDoUsuario(conta.getId(),1,20,SituacaoReservas.ATIVAS);
        assertEquals(21,primeira.totalItens()); assertEquals(1,segunda.itens().size());
        var ids = new HashSet<Long>(); primeira.itens().forEach(r -> ids.add(r.id()));
        assertTrue(segunda.itens().stream().noneMatch(r -> ids.contains(r.id())));
        assertTrue(primeira.itens().getFirst().id() > segunda.itens().getFirst().id());
        assertEquals(2,reservas.listarDoUsuario(conta.getId(),0,20,SituacaoReservas.ENCERRADAS).totalItens());
        reservas.cancelarDoUsuario(segunda.itens().getFirst().id(),conta.getId());
        var reajustada=reservas.listarDoUsuario(conta.getId(),1,20,SituacaoReservas.ATIVAS);
        assertEquals(0,reajustada.pagina()); assertEquals(20,reajustada.totalItens());
        assertEquals(3,reservas.listarDoUsuario(conta.getId(),0,20,SituacaoReservas.ENCERRADAS).totalItens());
        assertEquals(23,reservas.listarDoUsuario(conta.getId(),0,50,SituacaoReservas.TODAS).totalItens());
    }

    @Test
    void httpPreservaContaContextoPermissoesERenderizacaoEscapada() throws Exception {
        var conta=usuario(PerfilUsuario.LEITOR);
        var propria=obra(biblioteca,0); propria.setTitulo("<script>nome</script>"); reserva(conta,propria,false);
        reserva(usuario(PerfilUsuario.LEITOR),obra(biblioteca,1),false);
        reserva(conta,obra(biblioteca(),2),false);
        entidades.flush();
        var leitor=sessao(conta,PerfilUsuario.LEITOR);
        mvc.perform(get("/api/reservas/minhas").session(leitor).param("usuarioId","999"))
            .andExpect(status().isOk()).andExpect(header().string("Cache-Control","no-store"))
            .andExpect(jsonPath("$.itens.length()").value(1)).andExpect(jsonPath("$.totalItens").value(1))
            .andExpect(jsonPath("$.itens[0].usuario.id").value(conta.getId()));
        mvc.perform(get("/repositorio").session(leitor)).andExpect(status().isForbidden());
        var admin=usuario(PerfilUsuario.ADMINISTRADOR); entidades.flush();
        mvc.perform(get("/repositorio").session(sessao(admin,PerfilUsuario.ADMINISTRADOR)))
            .andExpect(status().isOk()).andExpect(content().string(org.hamcrest.Matchers.containsString("&lt;script&gt;nome&lt;/script&gt;")))
            .andExpect(content().string(org.hamcrest.Matchers.containsString("Páginas do acervo")));
        for (String query : java.util.List.of("pagina=-1","tamanho=0","tamanho=51","pagina=2147483647&tamanho=20","situacao=INVENTADA"))
            mvc.perform(get("/api/reservas/minhas?"+query).session(leitor)).andExpect(status().isBadRequest());
        for (String query : java.util.List.of("pagina=-1","tamanho=37","campo=inventado","termo="+"a".repeat(121)))
            mvc.perform(get("/repositorio?"+query).session(sessao(admin,PerfilUsuario.ADMINISTRADOR))).andExpect(status().isBadRequest());
    }

    @Test
    void leituraVaziaEParametrosInvalidosNaoDisparamVarreduras() {
        var conta=usuario(PerfilUsuario.LEITOR); entidades.flush(); entidades.clear();
        assertEquals(0,reservas.listarDoUsuario(conta.getId(),999,20,SituacaoReservas.TODAS).totalItens());
        assertEquals(0,consulta.consultar(999,12,"","titulo").getTotalElements());
        assertThrows(IllegalArgumentException.class,()->reservas.listarDoUsuario(conta.getId(),-1,20,SituacaoReservas.TODAS));
        assertThrows(IllegalArgumentException.class,()->reservas.listarDoUsuario(conta.getId(),0,51,SituacaoReservas.TODAS));
    }

    private SessionFactory estatisticasFactory() { return entidades.getEntityManagerFactory().unwrap(SessionFactory.class); }
    private org.hibernate.stat.Statistics estatisticas() { return estatisticasFactory().getStatistics(); }
    private Biblioteca biblioteca() { var b=new Biblioteca("Biblioteca sintética","pagina-"+UUID.randomUUID()); b.publicar(); entidades.persist(b); return b; }
    private Usuario usuario(PerfilUsuario perfil) {
        var u=new Usuario(); u.setNomeUsuario("Pessoa "+UUID.randomUUID()); u.setEmail(UUID.randomUUID()+"@biblioteca.test"); u.setSenha("hash-sintetico"); u.setPerfil(perfil); entidades.persist(u);
        entidades.persist(new VinculoUsuarioBiblioteca(u,biblioteca,perfil)); return u;
    }
    private MockHttpSession sessao(Usuario u,PerfilUsuario perfil) {
        var s=sessaoComPapel(u.getEmail(),"ROLE_"+perfil.name()); contexto.selecionar(s,biblioteca.getSlug()); return s;
    }
    private Obra obra(Biblioteca b,int numero) {
        var autor=new Autor("Autor "+numero); entidades.persist(autor);
        var categoria=new Categoria(); categoria.setNome("Categoria "+numero+" "+UUID.randomUUID()); entidades.persist(categoria);
        var obra=new Obra(); obra.associarBiblioteca(b); obra.setTitulo("Obra "+String.format("%04d",numero)); obra.setAnoPublicacao(2024);
        obra.getAutores().add(autor); obra.getCategorias().add(categoria); entidades.persist(obra); return obra;
    }
    private Reserva reserva(Usuario u,Obra o,boolean encerrada) {
        estrutura.criarPara(o);
        var registro=registros.findByObraLegadaIdAndBibliotecaId(o.getId(),o.getBiblioteca().getId()).orElseThrow();
        var r=Reserva.builder().obra(o).registroAcervo(registro).usuario(u).criadoEm(LocalDateTime.of(2026,1,1,10,0)).build();
        if (encerrada) r.cancelar(LocalDateTime.of(2026,1,1,11,0)); entidades.persist(r); return r;
    }
}
