package com.library.demo.usuario.integracao;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import com.library.demo.acervo.compatibilidade.Obra;
import com.library.demo.acervo.compatibilidade.SincronizadorAcervoLegado;
import com.library.demo.acervo.compatibilidade.StatusObra;
import com.library.demo.acervo.dominio.Exemplar;
import com.library.demo.acervo.dominio.StatusExemplar;
import com.library.demo.acervo.persistencia.ExemplarRepository;
import com.library.demo.acervo.persistencia.RegistroAcervoRepository;
import com.library.demo.biblioteca.dominio.*;
import com.library.demo.biblioteca.web.sessao.ContextoBibliotecaSessao;
import com.library.demo.emprestimo.dominio.Emprestimo;
import com.library.demo.emprestimo.dominio.SolicitacaoRenovacao;
import com.library.demo.reserva.dominio.Reserva;
import com.library.demo.reserva.dominio.StatusReserva;
import com.library.demo.suporte.BancoPostgresTeste;
import com.library.demo.suporte.ContextoAplicacaoHttp;
import com.library.demo.usuario.dominio.*;
import com.library.demo.usuario.seguranca.ContextoNavegacao;

import jakarta.persistence.EntityManager;

/** Exercita as permissões do gestor e o descarte real, limitado à biblioteca atual. */
@Transactional
class GestaoGestorHttpTest extends ContextoAplicacaoHttp {
    private static final String API = "/api/gestao/usuarios";
    @Autowired EntityManager entidades;
    @Autowired ContextoBibliotecaSessao contexto;
    @Autowired SincronizadorAcervoLegado acervo;
    @Autowired RegistroAcervoRepository registros;
    @Autowired ExemplarRepository exemplares;
    private Usuario gestor, administrador, outroAdmin;
    private Biblioteca biblioteca, externa;

    @DynamicPropertySource
    static void postgresDescartavel(DynamicPropertyRegistry registro) {
        BancoPostgresTeste.configurarSeInformado(registro);
    }

    @BeforeEach
    void preparar() {
        gestor = usuario(); administrador = usuario(); outroAdmin = usuario();
        biblioteca = biblioteca(gestor); externa = biblioteca(outroAdmin);
        vinculo(gestor, biblioteca, PerfilUsuario.GESTOR);
        vinculo(administrador, biblioteca, PerfilUsuario.ADMINISTRADOR);
        vinculo(outroAdmin, biblioteca, PerfilUsuario.ADMINISTRADOR);
        vinculo(gestor, externa, PerfilUsuario.LEITOR);
        vinculo(administrador, externa, PerfilUsuario.BIBLIOTECARIO);
        entidades.flush();
    }

    @Test
    void gestorPodeRebaixarAdministradorEReverterMasNaoAtribuirOutroGestor() throws Exception {
        var sessao = sessao(gestor, PerfilUsuario.GESTOR, biblioteca);
        mvc.perform(get("/usuarios").session(sessao)).andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString(">Gestor</")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("abrirPreferencias")));
        mvc.perform(get(API).param("perfil", "GESTOR").session(sessao)).andExpect(status().isOk())
                .andExpect(jsonPath("$.itens[0].perfil").value("GESTOR"))
                .andExpect(jsonPath("$.itens[0].podeExcluir").value(false))
                .andExpect(jsonPath("$.resumo.equipe").value(3));
        var registro = entidades.find(VinculoUsuarioBiblioteca.class, vinculoId(administrador, biblioteca));
        for (boolean ativo : List.of(false, true)) {
            mvc.perform(comando(patch(API + "/" + administrador.getId() + "/status"), sessao)
                    .contentType("application/json").content("{\"ativo\":" + ativo + "}"))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.vinculoAtivo").value(ativo));
        }
        mvc.perform(comando(patch(API + "/" + administrador.getId() + "/perfil"), sessao)
                .contentType("application/json").content("{\"perfil\":\"LEITOR\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.perfil").value("LEITOR"));
        var alteracao = entidades.createQuery("select h from HistoricoGestaoUsuario h where h.usuario.id = :usuario and h.tipo = :tipo",
                HistoricoGestaoUsuario.class).setParameter("usuario", administrador.getId())
                .setParameter("tipo", TipoAlteracaoGestaoUsuario.PERFIL).getSingleResult();
        mvc.perform(comando(post(API + "/" + administrador.getId() + "/historico/" + alteracao.getId() + "/reverter"), sessao))
                .andExpect(status().isOk()).andExpect(jsonPath("$.perfil").value("ADMINISTRADOR"));
        mvc.perform(comando(patch(API + "/" + administrador.getId() + "/perfil"), sessao)
                .contentType("application/json").content("{\"perfil\":\"GESTOR\"}"))
                .andExpect(status().isConflict());
        assertEquals(PerfilUsuario.ADMINISTRADOR, registro.getPerfil());
        assertEquals(PerfilUsuario.LEITOR, gestor.getPerfil());
    }

    @Test
    void administradorNaoPodeGerenciarParesNemGestor() throws Exception {
        var sessao = sessao(administrador, PerfilUsuario.ADMINISTRADOR, biblioteca);
        for (Usuario alvo : List.of(outroAdmin, gestor)) {
            mvc.perform(comando(patch(API + "/" + alvo.getId() + "/perfil"), sessao)
                    .contentType("application/json").content("{\"perfil\":\"LEITOR\"}"))
                    .andExpect(status().isConflict());
            mvc.perform(comando(patch(API + "/" + alvo.getId() + "/status"), sessao)
                    .contentType("application/json").content("{\"ativo\":false}"))
                    .andExpect(status().isConflict());
            mvc.perform(comando(delete(API + "/" + alvo.getId()), sessao)).andExpect(status().isConflict());
            mvc.perform(get(API).param("busca", alvo.getEmail()).session(sessao))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.itens[0].podeAlterarPerfil").value(false))
                    .andExpect(jsonPath("$.itens[0].podeAlterarStatus").value(false))
                    .andExpect(jsonPath("$.itens[0].podeExcluir").value(false));
        }
    }

    @ParameterizedTest
    @EnumSource(value = PerfilUsuario.class, names = { "LEITOR", "BIBLIOTECARIO", "ADMINISTRADOR" })
    void gestorRemoveQualquerCargoComHistoricoDeGestao(PerfilUsuario perfil) throws Exception {
        Usuario alvo = usuario();
        vinculo(alvo, biblioteca, perfil);
        vinculo(alvo, externa, PerfilUsuario.LEITOR);
        entidades.persist(new HistoricoGestaoUsuario(biblioteca, alvo, administrador,
                TipoAlteracaoGestaoUsuario.STATUS, "false", "true"));
        entidades.flush();
        var sessao = sessao(gestor, PerfilUsuario.GESTOR, biblioteca);
        mvc.perform(get(API + "/" + alvo.getId() + "/exclusao").session(sessao))
                .andExpect(status().isOk()).andExpect(jsonPath("$.permitida").value(true))
                .andExpect(jsonPath("$.encerraPendencias").value(true));
        mvc.perform(comando(delete(API + "/" + alvo.getId()), sessao)).andExpect(status().isNoContent());
        entidades.clear();
        assertNotNull(entidades.find(Usuario.class, alvo.getId()));
        assertEquals(0, contarVinculos(alvo, biblioteca));
        assertEquals(1, contarVinculos(alvo, externa));
        assertEquals(0L, entidades.createQuery("select count(h) from HistoricoGestaoUsuario h where h.usuario.id = :id", Long.class)
                .setParameter("id", alvo.getId()).getSingleResult());
    }

    @Test
    void gestorEncerraReservasDescartaEmprestimosERenovacoesSemAfetarOutrasPessoasOuBibliotecas() throws Exception {
        var pendente = reserva(administrador, biblioteca, false);
        var aprovada = reserva(administrador, biblioteca, true);
        var origem = reserva(administrador, biblioteca, true);
        origem.marcarComoAtendida(LocalDateTime.now());
        origem.getObra().setStatus(StatusObra.EMPRESTADO);
        acervo.sincronizarStatusCom(origem.getObra());
        var emprestimo = emprestimo(administrador, origem.getObra());
        emprestimo.vincularAReserva(origem);
        var renovacao = new SolicitacaoRenovacao(emprestimo, LocalDateTime.now());
        entidades.persist(renovacao);
        var reservaExterna = reserva(administrador, externa, false);
        var emprestimoExterno = emprestimo(administrador, obra(externa, StatusObra.EMPRESTADO));
        var emprestimoDeOutro = emprestimo(outroAdmin, obra(biblioteca, StatusObra.EMPRESTADO));
        entidades.persist(new HistoricoGestaoUsuario(biblioteca, administrador, gestor,
                TipoAlteracaoGestaoUsuario.STATUS, "false", "true"));
        entidades.flush();
        var sessao = sessao(gestor, PerfilUsuario.GESTOR, biblioteca);
        mvc.perform(get(API + "/" + administrador.getId() + "/exclusao").session(sessao))
                .andExpect(status().isOk()).andExpect(jsonPath("$.permitida").value(true));
        mvc.perform(comando(delete(API + "/" + administrador.getId()), sessao)).andExpect(status().isNoContent());
        entidades.clear();
        assertEquals(StatusReserva.REJEITADA, entidades.find(Reserva.class, pendente.getId()).getStatus());
        assertEquals(StatusReserva.CANCELADA, entidades.find(Reserva.class, aprovada.getId()).getStatus());
        assertNull(entidades.find(Emprestimo.class, emprestimo.getId()));
        assertNull(entidades.find(SolicitacaoRenovacao.class, renovacao.getId()));
        for (Obra obra : List.of(pendente.getObra(), aprovada.getObra(), origem.getObra())) {
            assertEquals(StatusObra.DISPONIVEL, entidades.find(Obra.class, obra.getId()).getStatus());
            var registro = registros.findByObraLegadaIdAndBibliotecaId(obra.getId(), biblioteca.getId()).orElseThrow();
            assertEquals(StatusExemplar.DISPONIVEL, exemplares.findFirstByRegistroAcervoIdAndBibliotecaIdOrderByIdAsc(
                    registro.getId(), biblioteca.getId()).orElseThrow().getStatus());
        }
        assertEquals(StatusReserva.PENDENTE, entidades.find(Reserva.class, reservaExterna.getId()).getStatus());
        assertNotNull(entidades.find(Emprestimo.class, emprestimoExterno.getId()));
        assertNotNull(entidades.find(Emprestimo.class, emprestimoDeOutro.getId()));
        assertEquals(0, contarVinculos(administrador, biblioteca));
        assertEquals(1, contarVinculos(administrador, externa));
    }

    @Test
    void gestorNaoRemoveProprioVinculoNemObtemPoderesEmOutraBibliotecaESemCsrf() throws Exception {
        var sessao = sessao(gestor, PerfilUsuario.GESTOR, biblioteca);
        mvc.perform(comando(delete(API + "/" + gestor.getId()), sessao)).andExpect(status().isConflict());
        mvc.perform(delete(API + "/" + administrador.getId()).session(sessao)).andExpect(status().isForbidden());
        contexto.selecionar(sessao, externa.getSlug());
        mvc.perform(get(API).session(sessao)).andExpect(status().isForbidden());
        mvc.perform(comando(delete(API + "/" + administrador.getId()), sessao)).andExpect(status().isForbidden());
    }

    @Test
    void remocaoRevogaSessaoAdministrativaJaAberta() throws Exception {
        var sessaoAdmin = sessao(administrador, PerfilUsuario.ADMINISTRADOR, biblioteca);
        mvc.perform(get(API).session(sessaoAdmin)).andExpect(status().isOk());
        mvc.perform(comando(delete(API + "/" + administrador.getId()), sessao(gestor, PerfilUsuario.GESTOR, biblioteca)))
                .andExpect(status().isNoContent());
        mvc.perform(get(API).session(sessaoAdmin)).andExpect(status().isForbidden());
    }

    private Usuario usuario() {
        var u = new Usuario();
        u.setNomeUsuario("Pessoa " + UUID.randomUUID()); u.setEmail(UUID.randomUUID() + "@biblioteca.test");
        u.setSenha("hash-sintetico"); u.setAtivo(true); u.setPerfil(PerfilUsuario.LEITOR);
        entidades.persist(u); return u;
    }

    private Biblioteca biblioteca(Usuario criador) {
        var b = new Biblioteca("Biblioteca sintética", "gestor-" + UUID.randomUUID());
        b.inaugurar(criador, new DadosBibliotecaSolicitada(b.getNome(), VisibilidadeBiblioteca.PUBLICA,
                null, "Brasil", "Recife", null, null), ClassificacaoBiblioteca.COMUNITARIA, List.of());
        entidades.persist(b); return b;
    }

    private void vinculo(Usuario u, Biblioteca b, PerfilUsuario perfil) {
        entidades.persist(new VinculoUsuarioBiblioteca(u, b, perfil));
    }

    private long vinculoId(Usuario u, Biblioteca b) {
        return entidades.createQuery("select v.id from VinculoUsuarioBiblioteca v where v.usuario.id=:u and v.biblioteca.id=:b", Long.class)
                .setParameter("u", u.getId()).setParameter("b", b.getId()).getSingleResult();
    }

    private long contarVinculos(Usuario u, Biblioteca b) {
        return entidades.createQuery("select count(v) from VinculoUsuarioBiblioteca v where v.usuario.id=:u and v.biblioteca.id=:b", Long.class)
                .setParameter("u", u.getId()).setParameter("b", b.getId()).getSingleResult();
    }

    private MockHttpSession sessao(Usuario u, PerfilUsuario perfil, Biblioteca b) {
        var sessao = sessaoComPapel(u.getEmail(), "ROLE_" + perfil.name());
        contexto.selecionar(sessao, b.getSlug()); return sessao;
    }

    private MockHttpServletRequestBuilder comando(MockHttpServletRequestBuilder comando, MockHttpSession sessao) throws Exception {
        var pagina = mvc.perform(get("/perfil").session(sessao)).andReturn();
        var csrf = (CsrfToken) pagina.getRequest().getAttribute("_csrf");
        return comando.session(sessao).header(csrf.getHeaderName(), csrf.getToken())
                .header("X-Contexto-Navegacao", ContextoNavegacao.obter(sessao));
    }

    private Obra obra(Biblioteca b, StatusObra status) {
        var o = new Obra(); o.setTitulo("Obra sintética " + UUID.randomUUID());
        o.associarBiblioteca(b); o.setStatus(status); entidades.persist(o); acervo.criarPara(o); return o;
    }

    private Reserva reserva(Usuario u, Biblioteca b, boolean aprovada) {
        var o = obra(b, StatusObra.RESERVADO);
        var r = Reserva.builder().obra(o).usuario(u).registroAcervo(
                registros.findByObraLegadaIdAndBibliotecaId(o.getId(), b.getId()).orElseThrow()).build();
        if (aprovada) r.aprovar(LocalDateTime.now(), LocalDateTime.now().plusDays(2));
        entidades.persist(r); return r;
    }

    private Emprestimo emprestimo(Usuario u, Obra o) {
        var registro = registros.findByObraLegadaIdAndBibliotecaId(o.getId(), o.getBiblioteca().getId()).orElseThrow();
        Exemplar exemplar = exemplares.findFirstByRegistroAcervoIdAndBibliotecaIdOrderByIdAsc(
                registro.getId(), o.getBiblioteca().getId()).orElseThrow();
        var e = new Emprestimo(); e.vincularAoAcervo(o, registro, exemplar); e.setUsuario(u);
        e.setDataEmprestimo(LocalDate.now().minusDays(1)); e.setDataDevolucaoPrevista(LocalDate.now().plusDays(7));
        entidades.persist(e); return e;
    }
}
