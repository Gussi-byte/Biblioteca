package com.library.demo.biblioteca.integracao;

import com.library.demo.suporte.ContextoAplicacaoHttp;
import static com.library.demo.biblioteca.integracao.ApoioSolicitacoesBiblioteca.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import java.time.Duration;
import java.time.Instant;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import com.library.demo.biblioteca.aplicacao.RetencaoSolicitacoesBiblioteca;
import com.library.demo.biblioteca.web.sessao.ContextoBibliotecaSessao;

@Transactional
@CenarioSolicitacoesBiblioteca
class FluxoSolicitacoesBibliotecaHttpTest extends ContextoAplicacaoHttp {
    @Autowired org.springframework.jdbc.core.JdbcTemplate jdbc;
    private ApoioSolicitacoesBiblioteca cenario;
    @org.junit.jupiter.api.BeforeEach void prepararCenario() {
        cenario = new ApoioSolicitacoesBiblioteca(jdbc, mvc, FluxoSolicitacoesBibliotecaHttpTest::sessaoComPapel);
    }
    @Autowired RetencaoSolicitacoesBiblioteca retencao;
    @Autowired ContextoBibliotecaSessao contexto;

    @Test void envioERepeticaoNaoCriamBibliotecaNemPromovemConta() throws Exception {
        long antes = jdbc.queryForObject("select count(*) from bibliotecas", Long.class);
        var corpo = cenario.dados(UUID.randomUUID(), "PUBLICA", null);
        var primeiro = mvc.perform(cenario.comando(API, cenario.dono, corpo)).andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("PENDENTE"))
                .andExpect(header().string("Cache-Control", "no-store")).andReturn().getResponse().getContentAsString();
        var id = com.jayway.jsonpath.JsonPath.<String>read(primeiro, "$.id");
        mvc.perform(cenario.comando(API, cenario.dono, corpo)).andExpect(status().isOk()).andExpect(jsonPath("$.id").value(id));
        assertEquals(1L, jdbc.queryForObject("select count(*) from solicitacoes_criacao_biblioteca where solicitante_id = ?", Long.class, cenario.donoId));
        assertEquals(antes, jdbc.queryForObject("select count(*) from bibliotecas", Long.class));
        assertEquals("LEITOR", jdbc.queryForObject("select perfil from usuarios where id = ?", String.class, cenario.donoId));
        assertEquals(0L, jdbc.queryForObject("select count(*) from usuario_biblioteca where usuario_id = ?", Long.class, cenario.donoId));
        corpo.put("cidade", "Outra cidade");
        mvc.perform(cenario.comando(API, cenario.dono, corpo)).andExpect(status().isConflict());
        mvc.perform(cenario.comando(API, cenario.dono, cenario.dados(UUID.randomUUID(), "PUBLICA", null)))
                .andExpect(status().isTooManyRequests());
    }

    @Test void aprovacaoAtribuiGestorSomenteNaBibliotecaCriada() throws Exception {
        String id = cenario.enviar("PUBLICA", null);
        var r = mvc.perform(cenario.comando(ADMIN + "/" + id + "/decisao", cenario.moderador, cenario.decisao(true)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.estado").value("APROVADA"))
                .andReturn().getResponse().getContentAsString();
        long biblioteca = com.jayway.jsonpath.JsonPath.<Number>read(r, "$.bibliotecaId").longValue();
        String slug = com.jayway.jsonpath.JsonPath.read(r, "$.bibliotecaSlug");
        assertEquals(cenario.donoId, jdbc.queryForObject("select proprietario_id from bibliotecas where id = ?", Long.class, biblioteca));
        assertEquals("GESTOR", jdbc.queryForObject("select perfil from usuario_biblioteca where usuario_id = ? and biblioteca_id = ?", String.class, cenario.donoId, biblioteca));
        assertEquals("LEITOR", jdbc.queryForObject("select perfil from usuarios where id = ?", String.class, cenario.donoId));
        mvc.perform(get("/portal/bibliotecas")).andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Biblioteca sintética " + cenario.donoId)));
        mvc.perform(cenario.comando("/bibliotecas/" + slug + "/acessar", cenario.dono, null)).andExpect(status().is3xxRedirection());
        mvc.perform(get("/portal/administracao").session(cenario.dono)).andExpect(status().isForbidden());
        mvc.perform(cenario.comando(ADMIN + "/" + id + "/decisao", cenario.moderador, cenario.decisao(true)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.bibliotecaId").value(biblioteca));
        assertEquals(1L, jdbc.queryForObject("select count(*) from bibliotecas where proprietario_id = ?", Long.class, cenario.donoId));
        mvc.perform(cenario.comando(API, cenario.dono, cenario.dados(UUID.randomUUID(), "PUBLICA", null)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.estado").value("PENDENTE"));
    }

    @Test void mesmaPessoaPodeTerVariasBibliotecasComSomenteUmPedidoPendente() throws Exception {
        for (int i = 0; i < 3; i++) {
            String id = cenario.enviar("PUBLICA", null);
            mvc.perform(cenario.comando(ADMIN + "/" + id + "/decisao", cenario.moderador, cenario.decisao(true)))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.estado").value("APROVADA"));
            mvc.perform(get(API + "/atual").session(cenario.dono)).andExpect(status().isOk())
                    .andExpect(jsonPath("$.podeSolicitar").value(true)).andExpect(jsonPath("$.pedido").doesNotExist())
                    .andExpect(jsonPath("$.limiteBibliotecas").doesNotExist());
        }
        assertEquals(3L, jdbc.queryForObject("select count(*) from bibliotecas where proprietario_id = ?", Long.class, cenario.donoId));
        assertEquals(3L, jdbc.queryForObject("select count(*) from usuario_biblioteca where usuario_id = ? and perfil = 'GESTOR'", Long.class, cenario.donoId));
        // O limite de frequência continua independente da quantidade de bibliotecas aprovadas.
        mvc.perform(cenario.comando(API, cenario.dono, cenario.dados(UUID.randomUUID(), "PUBLICA", null)))
                .andExpect(status().isTooManyRequests());
    }

    @Test void pendenciaBloqueiaNovoEnvioEARecusaLiberaSemExibirHistorico() throws Exception {
        String id = cenario.enviar("PUBLICA", null);
        mvc.perform(cenario.comando(API, cenario.dono, cenario.dados(UUID.randomUUID(), "PUBLICA", null)))
                .andExpect(status().isTooManyRequests());
        mvc.perform(get(API + "/atual").session(cenario.dono)).andExpect(status().isOk())
                .andExpect(jsonPath("$.podeSolicitar").value(false)).andExpect(jsonPath("$.pedido.id").value(id));
        mvc.perform(cenario.comando(ADMIN + "/" + id + "/decisao", cenario.moderador, cenario.decisao(false)))
                .andExpect(status().isOk());
        mvc.perform(get(API + "/atual").session(cenario.dono)).andExpect(status().isOk())
                .andExpect(jsonPath("$.podeSolicitar").value(true)).andExpect(jsonPath("$.pedido").doesNotExist());
        assertNotEquals(id, cenario.enviar("PUBLICA", null));
        mvc.perform(cenario.comando(API, cenario.dono, cenario.dados(UUID.randomUUID(), "PUBLICA", null)))
                .andExpect(status().isTooManyRequests());
    }

    @Test void telaDeCriacaoNaoApresentaCotaDeBibliotecasAprovadas() throws Exception {
        String html = mvc.perform(get("/portal/bibliotecas/criar").session(cenario.dono)).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
        assertFalse(html.contains("data-create-approved-limit"));
        assertFalse(html.contains("As bibliotecas aprovadas"));
        assertTrue(html.contains("Você só pode enviar um formulário por vez."));
        if (Boolean.getBoolean("biblioteca.teste.salvar-previas")) {
            var pasta = java.nio.file.Path.of("target/criacao-livre-previa");
            java.nio.file.Files.createDirectories(pasta);
            java.nio.file.Files.writeString(pasta.resolve("criar.html"), html);
        }
    }

    @Test void bibliotecaPrivadaNaoApareceNemPermiteEntradaDeOutraConta() throws Exception {
        String id = cenario.enviar("PRIVADA", null);
        var r = mvc.perform(cenario.comando(ADMIN + "/" + id + "/decisao", cenario.moderador, cenario.decisao(true)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String slug = com.jayway.jsonpath.JsonPath.read(r, "$.bibliotecaSlug");
        String nome = "Biblioteca sintética " + cenario.donoId;
        mvc.perform(get("/portal/bibliotecas")).andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString(nome))));
        mvc.perform(get("/portal/bibliotecas").session(cenario.terceiro)).andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString(nome))));
        mvc.perform(get("/portal/bibliotecas").session(cenario.dono)).andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString(nome)));
        mvc.perform(cenario.comando("/bibliotecas/" + slug + "/acessar", cenario.terceiro, null)).andExpect(status().isNotFound());
        mvc.perform(get("/api/acervo").session(cenario.terceiro)).andExpect(status().isOk());
        assertEquals(0L, jdbc.queryForObject("select count(*) from usuario_biblioteca where usuario_id = ?", Long.class, cenario.terceiroId));
        contexto.selecionar(cenario.terceiro, slug);
        mvc.perform(get("/api/acervo").session(cenario.terceiro)).andExpect(status().isForbidden());
        mvc.perform(cenario.comando("/bibliotecas/" + slug + "/acessar", cenario.dono, null)).andExpect(status().is3xxRedirection());
        mvc.perform(get("/api/acervo").session(cenario.dono)).andExpect(status().isOk());
    }

    @Test void somenteTitularVeSeuPedidoESomenteModeradorGlobalDecide() throws Exception {
        String id = cenario.enviar("PUBLICA", null);
        mvc.perform(get(API + "/" + id).session(cenario.terceiro)).andExpect(status().isNotFound());
        mvc.perform(get(ADMIN).session(cenario.terceiro)).andExpect(status().isForbidden());
        mvc.perform(cenario.comando(ADMIN + "/" + id + "/decisao", cenario.terceiro, cenario.decisao(true))).andExpect(status().isForbidden());
        mvc.perform(cenario.comando(API + "/" + id + "/cancelar", cenario.terceiro, null)).andExpect(status().isNotFound());
        mvc.perform(cenario.comando(ADMIN + "/" + id + "/decisao", cenario.moderador, Map.of("aprovar", false, "motivo", "")))
                .andExpect(status().isBadRequest());
        assertEquals("PENDENTE", jdbc.queryForObject("select estado from solicitacoes_criacao_biblioteca where id = ?", String.class, UUID.fromString(id)));
        mvc.perform(cenario.comando(ADMIN + "/" + id + "/decisao", cenario.moderador, cenario.decisao(false)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.estado").value("RECUSADA"));
        mvc.perform(get(API + "/atual").session(cenario.dono)).andExpect(status().isOk())
                .andExpect(jsonPath("$.pedido").doesNotExist());
        mvc.perform(get(API + "/" + id).session(cenario.dono)).andExpect(status().isOk())
                .andExpect(jsonPath("$.motivo").value("Pedido sintético recusado."));
        mvc.perform(cenario.comando(ADMIN + "/" + id + "/decisao", cenario.moderador, cenario.decisao(true))).andExpect(status().isConflict());
    }

    @Test void expiraNaSemanaEApagaDadosQuatorzeDiasDepoisDoEncerramento() throws Exception {
        String id = cenario.enviar("PUBLICA", null);
        jdbc.update("update solicitacoes_criacao_biblioteca set criado_em = ? where id = ?",
                java.sql.Timestamp.from(Instant.now().minus(Duration.ofDays(8))), UUID.fromString(id));
        retencao.executar();
        assertEquals("EXPIRADA", jdbc.queryForObject("select estado from solicitacoes_criacao_biblioteca where id = ?", String.class, UUID.fromString(id)));
        jdbc.update("update solicitacoes_criacao_biblioteca set decidido_em = ? where id = ?",
                java.sql.Timestamp.from(Instant.now().minus(Duration.ofDays(15))), UUID.fromString(id));
        retencao.executar();
        assertEquals(0L, jdbc.queryForObject("select count(*) from solicitacoes_criacao_biblioteca where id = ?", Long.class, UUID.fromString(id)));
        assertEquals(0L, jdbc.queryForObject("select count(*) from solicitacao_biblioteca_horarios where solicitacao_id = ?", Long.class, UUID.fromString(id)));
    }

    @Test void csrfContextoECamposPrivilegiadosNaoPodemSerContornados() throws Exception {
        mvc.perform(post(API).session(cenario.dono).contentType("application/json").content("{}")).andExpect(status().isForbidden());
        var adulterado = cenario.dados(UUID.randomUUID(), "PUBLICA", null);
        adulterado.put("proprietarioId", cenario.terceiroId);
        mvc.perform(cenario.comando(API, cenario.dono, adulterado)).andExpect(status().isBadRequest());
        var r = cenario.comando(API, cenario.dono, cenario.dados(UUID.randomUUID(), "PUBLICA", null));
        r.with(requisicao -> { requisicao.removeHeader("X-Contexto-Navegacao"); requisicao.addHeader("X-Contexto-Navegacao", UUID.randomUUID().toString()); return requisicao; });
        mvc.perform(r).andExpect(status().isConflict());
        assertEquals(0L, jdbc.queryForObject("select count(*) from solicitacoes_criacao_biblioteca where solicitante_id = ?", Long.class, cenario.donoId));
    }

    @Test void cancelamentoEhIdempotenteEPermiteNovoPedidoSemReutilizarChave() throws Exception {
        String id = cenario.enviar("PUBLICA", null);
        mvc.perform(cenario.comando(API + "/" + id + "/cancelar", cenario.dono, null)).andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("CANCELADA"));
        mvc.perform(cenario.comando(API + "/" + id + "/cancelar", cenario.dono, null)).andExpect(status().isOk());
        String novo = cenario.enviar("PRIVADA", null);
        assertNotEquals(id, novo);
        assertEquals(1L, jdbc.queryForObject("select count(*) from solicitacoes_criacao_biblioteca where solicitante_id = ? and estado = 'PENDENTE'", Long.class, cenario.donoId));
    }
}
