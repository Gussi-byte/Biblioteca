package com.library.demo.biblioteca.integracao;

import static com.library.demo.biblioteca.integracao.ApoioSolicitacoesBiblioteca.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import com.library.demo.suporte.ContextoAplicacaoHttp;
import tools.jackson.databind.json.JsonMapper;

/** Dados sintéticos e texto inerte: verifica contratos de recusa, literalidade e privacidade. */
@Transactional
@CenarioSolicitacoesBiblioteca
class ValidacaoSolicitacoesSegurancaHttpTest extends ContextoAplicacaoHttp {
    @Autowired JdbcTemplate jdbc;
    @Autowired jakarta.persistence.EntityManager entidades;
    private ApoioSolicitacoesBiblioteca cenario;
    private final JsonMapper json = JsonMapper.builder().build();

    @BeforeEach
    void preparar() {
        cenario = new ApoioSolicitacoesBiblioteca(jdbc, mvc, ValidacaoSolicitacoesSegurancaHttpTest::sessaoComPapel);
    }

    @Test
    void recusaNomeRepetidoSemPersistirPedido() throws Exception {
        String valido = json.writeValueAsString(cenario.dados(UUID.randomUUID(), "PUBLICA", null));
        recusar("{\"nome\":\"Nome alternativo\"," + valido.substring(1));
    }

    @Test
    void recusaCampoRepetidoEmHorarioSemPersistirPedido() throws Exception {
        String valido = json.writeValueAsString(cenario.dados(UUID.randomUUID(), "PUBLICA", null));
        assertTrue(valido.contains("\"dia\":0"));
        recusar(valido.replace("\"dia\":0", "\"dia\":0,\"dia\":1"));
    }

    @Test
    void recusaOutroDocumentoDepoisDoPedido() throws Exception {
        recusar(json.writeValueAsString(cenario.dados(UUID.randomUUID(), "PUBLICA", null)) + " {}");
    }

    @ParameterizedTest
    @ValueSource(strings = { "usuarioId", "bibliotecaId", "proprietarioId", "perfil", "estado", "moderadorId" })
    void camposAlheiosAoContratoNaoEscolhemIdentidadeInstituicaoOuPermissao(String campo) throws Exception {
        var dados = cenario.dados(UUID.randomUUID(), "PUBLICA", null);
        dados.put(campo, "valor-nao-permitido");
        recusar(json.writeValueAsString(dados));
    }

    @Test
    void profundidadeInvalidaECorpoExcessivoSaoRecusadosSemDetalhesInternos() throws Exception {
        String aninhado = "{\"extra\":" + "[".repeat(24) + "0" + "]".repeat(24) + "}";
        recusar(aninhado);
        recusar(json.writeValueAsString(cenario.dados(UUID.randomUUID(), "PUBLICA", null)) + " ".repeat(786432));
    }

    @Test
    void decisaoRepetidaNoMesmoDocumentoNaoAlteraPedido() throws Exception {
        String id = cenario.enviar("PUBLICA", null);
        mvc.perform(cenario.comando(ADMIN + "/" + id + "/decisao", cenario.moderador, cenario.decisao(true))
                .content("{\"aprovar\":false,\"aprovar\":true,\"classificacao\":\"COMUNITARIA\",\"motivo\":\"Texto de teste\"}"))
                .andExpect(status().isBadRequest());
        assertEquals("PENDENTE", jdbc.queryForObject(
                "select estado from solicitacoes_criacao_biblioteca where id=?", String.class, UUID.fromString(id)));
        assertEquals(0L, jdbc.queryForObject("select count(*) from bibliotecas where proprietario_id=?", Long.class, cenario.donoId));
    }

    @Test
    void csrfIncorretoRecusaEnvioECancelamentoEDecisao() throws Exception {
        var envio = cenario.comando(API, cenario.dono, cenario.dados(UUID.randomUUID(), "PUBLICA", null));
        mvc.perform(csrfIncorreto(envio)).andExpect(status().isForbidden());
        semPedido();
        String id = cenario.enviar("PUBLICA", null);
        mvc.perform(csrfIncorreto(cenario.comando(API + "/" + id + "/cancelar", cenario.dono, null)))
                .andExpect(status().isForbidden());
        mvc.perform(csrfIncorreto(cenario.comando(ADMIN + "/" + id + "/decisao", cenario.moderador, cenario.decisao(true))))
                .andExpect(status().isForbidden());
        assertEquals("PENDENTE", jdbc.queryForObject(
                "select estado from solicitacoes_criacao_biblioteca where id=?", String.class, UUID.fromString(id)));
    }

    @Test
    void pedidoDeOutraContaNaoExpoeDadosNemPermiteCancelamento() throws Exception {
        String id = cenario.enviar("PRIVADA", null);
        mvc.perform(get(API + "/" + id).session(cenario.terceiro))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.solicitante").doesNotExist());
        mvc.perform(cenario.comando(API + "/" + id + "/cancelar", cenario.terceiro, null))
                .andExpect(status().isNotFound());
        mvc.perform(get(API + "/" + id).session(cenario.dono))
                .andExpect(status().isOk()).andExpect(jsonPath("$.solicitante").isEmpty())
                .andExpect(jsonPath("$.emailSolicitante").isEmpty())
                .andExpect(header().string("Cache-Control", "no-store"));
    }

    @Test
    void contaDesativadaPerdeAcessoAosPedidosSemNovoLogin() throws Exception {
        String id = cenario.enviar("PUBLICA", null);
        var comando = cenario.comando(API, cenario.dono, cenario.dados(UUID.randomUUID(), "PUBLICA", null));
        jdbc.update("update usuarios set ativo=false where id=?", cenario.donoId);
        entidades.clear();
        mvc.perform(get(API + "/" + id).session(cenario.dono)).andExpect(status().isForbidden());
        mvc.perform(comando).andExpect(status().isForbidden());
        assertEquals(1L, jdbc.queryForObject("select count(*) from solicitacoes_criacao_biblioteca where solicitante_id=?",
                Long.class, cenario.donoId));
    }

    @Test
    void moderadorDesativadoNaoLeNemDecidePedidoPelaSessaoAntiga() throws Exception {
        String id = cenario.enviar("PUBLICA", null);
        var comando = cenario.comando(ADMIN + "/" + id + "/decisao", cenario.moderador, cenario.decisao(true));
        jdbc.update("update usuarios set ativo=false where id=?", MODERADOR);
        entidades.clear();
        mvc.perform(get(ADMIN).session(cenario.moderador)).andExpect(status().isForbidden());
        mvc.perform(comando).andExpect(status().isForbidden());
        assertEquals("PENDENTE", jdbc.queryForObject(
                "select estado from solicitacoes_criacao_biblioteca where id=?", String.class, UUID.fromString(id)));
    }

    @Test
    void nomeComAspasMarcacaoInerteECuringasPermaneceLiteral() throws Exception {
        String nome = "Acervo D'Ávila 25%_ <b>Leituras</b>";
        var dados = cenario.dados(UUID.randomUUID(), "PUBLICA", null);
        dados.put("nome", nome);
        var resposta = mvc.perform(cenario.comando(API, cenario.dono, dados)).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String id = com.jayway.jsonpath.JsonPath.read(resposta, "$.id");
        mvc.perform(cenario.comando(ADMIN + "/" + id + "/decisao", cenario.moderador, cenario.decisao(true)))
                .andExpect(status().isOk());
        assertEquals(nome, jdbc.queryForObject("select nome from bibliotecas where proprietario_id=?", String.class, cenario.donoId));
        jdbc.update("""
                insert into bibliotecas(nome,slug,ativa,visibilidade,criado_em,atualizado_em)
                values (?, ?, true, 'PUBLICA', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
                """, "Acervo D'Ávila 25XX Leituras", "literal-" + UUID.randomUUID());
        mvc.perform(get("/portal/administracao/bibliotecas/dados").session(cenario.moderador).param("busca", "25%_"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.itens[0].nome").value(nome));
        String html = mvc.perform(get("/portal/bibliotecas")).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
        assertFalse(html.contains("<b>Leituras</b>"));
        assertTrue(html.contains("&lt;b&gt;Leituras&lt;/b&gt;"));
    }

    private org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder csrfIncorreto(
            org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder comando) {
        return comando.with(requisicao -> {
            requisicao.removeHeader("X-CSRF-TOKEN");
            requisicao.addHeader("X-CSRF-TOKEN", "token-incorreto");
            return requisicao;
        });
    }

    private void recusar(String corpo) throws Exception {
        var resposta = mvc.perform(cenario.comando(API, cenario.dono, Map.of()).content(corpo))
                .andExpect(status().isBadRequest()).andReturn().getResponse().getContentAsString();
        for (String detalhe : List.of("stackTrace", "org.hibernate", "tools.jackson", "Nome alternativo", "valor-nao-permitido")) {
            assertFalse(resposta.contains(detalhe));
        }
        semPedido();
    }

    private void semPedido() {
        assertEquals(0L, jdbc.queryForObject("select count(*) from solicitacoes_criacao_biblioteca where solicitante_id=?",
                Long.class, cenario.donoId));
    }
}
