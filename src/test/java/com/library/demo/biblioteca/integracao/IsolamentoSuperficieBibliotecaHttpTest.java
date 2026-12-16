package com.library.demo.biblioteca.integracao;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.web.csrf.CsrfToken;
import com.library.demo.suporte.ContextoAplicacaoHttp;
import com.library.demo.acervo.compatibilidade.Obra;
import com.library.demo.biblioteca.dominio.Biblioteca;
import com.library.demo.biblioteca.dominio.VinculoUsuarioBiblioteca;
import com.library.demo.biblioteca.web.sessao.ContextoBibliotecaSessao;
import com.library.demo.preferencia.dominio.ImagemMarca;
import com.library.demo.usuario.dominio.PerfilUsuario;
import com.library.demo.usuario.dominio.Usuario;

/** URLs conhecidas, cargos locais e sessões antigas não atravessam a fronteira institucional. */
@Transactional
@CenarioSolicitacoesBiblioteca
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class IsolamentoSuperficieBibliotecaHttpTest extends ContextoAplicacaoHttp {
    @TempDir static Path uploads;
    @Autowired JdbcTemplate jdbc;
    @Autowired EntityManager entidades;
    @Autowired ContextoBibliotecaSessao contexto;
    private ApoioSolicitacoesBiblioteca cenario;
    private Biblioteca privada;
    private Biblioteca publica;
    private VinculoUsuarioBiblioteca vinculo;

    @DynamicPropertySource static void arquivosIsolados(DynamicPropertyRegistry p) {
        p.add("biblioteca.upload.diretorio", () -> uploads.toString());
    }
    @BeforeEach void preparar() {
        cenario = new ApoioSolicitacoesBiblioteca(jdbc, mvc, IsolamentoSuperficieBibliotecaHttpTest::sessaoComPapel);
        privada = new Biblioteca("Biblioteca privada sintética", "privada-" + UUID.randomUUID());
        publica = new Biblioteca("Biblioteca pública sintética", "publica-" + UUID.randomUUID());
        publica.publicar();
        entidades.persist(privada); entidades.persist(publica);
        vinculo = new VinculoUsuarioBiblioteca(entidades.find(Usuario.class, cenario.donoId), privada, PerfilUsuario.ADMINISTRADOR);
        entidades.persist(vinculo); entidades.flush();
    }
    @Test void administradorInstitucionalNaoAcessaActuator() throws Exception {
        mvc.perform(get("/actuator").session(cenario.terceiro)).andExpect(status().isForbidden());
        mvc.perform(get("/actuator").session(cenario.moderador)).andExpect(status().isOk());
        jdbc.update("update usuarios set ativo = false where id = ?", ApoioSolicitacoesBiblioteca.MODERADOR);
        entidades.clear();
        mvc.perform(get("/actuator").session(cenario.moderador)).andExpect(status().isForbidden());
    }
    @Test void capaPrivadaExigeVinculoAtualMesmoComUrlConhecida() throws Exception {
        String nome = capa(privada);
        mvc.perform(get("/uploads/" + nome)).andExpect(status().isNotFound());
        mvc.perform(head("/uploads/" + nome).session(cenario.terceiro)).andExpect(status().isNotFound());
        mvc.perform(get("/uploads/" + nome).session(cenario.dono)).andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "no-store"));
        vinculo.desativar(); entidades.flush();
        mvc.perform(get("/uploads/" + nome).session(cenario.dono).header("If-Modified-Since", "Wed, 01 Jan 2031 00:00:00 GMT"))
                .andExpect(status().isNotFound());
    }
    @Test void marcaPrivadaTambemNaoPodeSerLidaPeloCaminhoEstatico() throws Exception {
        String nome = "branding/" + privada.getId() + "/" + UUID.randomUUID() + ".png";
        arquivo(nome);
        ImagemMarca marca = new ImagemMarca(privada, "logo-teste");
        marca.atualizar("Marca sintética", "/uploads/" + nome, null, "Teste", "none", "free", null,
                true, "standard", "standard", "standard", "standard");
        entidades.persist(marca); entidades.flush();
        mvc.perform(get("/uploads/" + nome)).andExpect(status().isNotFound());
        mvc.perform(get("/uploads/" + nome).session(cenario.dono)).andExpect(status().isOk());
        privada.desativar(); entidades.flush();
        mvc.perform(get("/uploads/" + nome).session(cenario.dono)).andExpect(status().isNotFound());
    }
    @Test void capaPublicaContinuaDisponivelMasArquivoOrfaoNao() throws Exception {
        mvc.perform(get("/uploads/" + capa(publica))).andExpect(status().isOk());
        String orfao = UUID.randomUUID() + ".png"; arquivo(orfao);
        mvc.perform(get("/uploads/" + orfao)).andExpect(status().isNotFound());
    }
    @Test void cargoAntigoNaSessaoNaoAutorizaAlterarTemaDeOutraBiblioteca() throws Exception {
        contexto.selecionar(cenario.terceiro, publica.getSlug());
        var pagina = mvc.perform(get("/portal/bibliotecas/criar").session(cenario.terceiro)).andReturn();
        CsrfToken csrf = (CsrfToken) pagina.getRequest().getAttribute("_csrf");
        mvc.perform(put("/api/preferencias/tema").session(cenario.terceiro)
                .header(csrf.getHeaderName(), csrf.getToken()).contentType("application/json").content("{\"tema\":\"azul\"}"))
                .andExpect(status().isForbidden());
        assertEquals(0L, jdbc.queryForObject("select count(*) from configuracao_visual where biblioteca_id = ?", Long.class, publica.getId()));
    }
    @Test void perfilEVinculoSaoRevalidadosSemDependerDeNovoLogin() throws Exception {
        var sessao = sessaoComPapel(cenario.emailDono, "ROLE_ADMINISTRADOR");
        contexto.selecionar(sessao, privada.getSlug());
        mvc.perform(get("/repositorio").session(sessao)).andExpect(status().isOk());
        vinculo.alterarPerfil(PerfilUsuario.LEITOR); entidades.flush();
        mvc.perform(get("/repositorio").session(sessao)).andExpect(status().isForbidden());
        vinculo.alterarPerfil(PerfilUsuario.ADMINISTRADOR); entidades.flush();
        jdbc.update("update usuarios set ativo = false where id = ?", cenario.donoId); entidades.clear();
        mvc.perform(get("/repositorio").session(sessao)).andExpect(status().isForbidden());
    }
    @Test void csrfProtegeCancelamentoEDecisaoSemAlterarOPedido() throws Exception {
        String id = cenario.enviar("PUBLICA", null);
        mvc.perform(post(ApoioSolicitacoesBiblioteca.API + "/" + id + "/cancelar").session(cenario.dono))
                .andExpect(status().isForbidden());
        mvc.perform(post(ApoioSolicitacoesBiblioteca.ADMIN + "/" + id + "/decisao").session(cenario.moderador)
                .contentType("application/json").content("{\"aprovar\":true,\"classificacao\":\"COMUNITARIA\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(cenario.comando(ApoioSolicitacoesBiblioteca.API + "/" + id + "/cancelar", cenario.terceiro, null))
                .andExpect(status().isNotFound());
        assertEquals("PENDENTE", jdbc.queryForObject("select estado from solicitacoes_criacao_biblioteca where id = ?", String.class, UUID.fromString(id)));
    }
    @Test void textoDeFormularioEhLiteralNoBancoEEscapadoNaGaleria() throws Exception {
        String payload = "<script>alert(1)</script> ' OR '1'='1";
        var dados = cenario.dados(UUID.randomUUID(), "PUBLICA", null); dados.put("nome", payload);
        var resposta = mvc.perform(cenario.comando(ApoioSolicitacoesBiblioteca.API, cenario.dono, dados))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String id = com.jayway.jsonpath.JsonPath.read(resposta, "$.id");
        mvc.perform(cenario.comando(ApoioSolicitacoesBiblioteca.ADMIN + "/" + id + "/decisao", cenario.moderador, cenario.decisao(true)))
                .andExpect(status().isOk());
        assertEquals(payload, jdbc.queryForObject("select nome from bibliotecas where proprietario_id = ?", String.class, cenario.donoId));
        String html = mvc.perform(get("/portal/bibliotecas")).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertFalse(html.contains("<script>alert(1)</script>"));
        assertTrue(html.contains("&lt;script&gt;alert(1)&lt;/script&gt;"));
    }
    private String capa(Biblioteca biblioteca) throws Exception {
        String nome = UUID.randomUUID() + ".png"; arquivo(nome);
        Obra obra = new Obra(); obra.setTitulo("Obra sintética"); obra.associarBiblioteca(biblioteca); obra.setNomeArquivoCapa(nome);
        entidades.persist(obra); entidades.flush(); return nome;
    }
    private void arquivo(String nome) throws Exception {
        Path destino = uploads.resolve(nome); Files.createDirectories(destino.getParent());
        Files.write(destino, new byte[]{(byte)137, 80, 78, 71, 13, 10, 26, 10});
    }
}
