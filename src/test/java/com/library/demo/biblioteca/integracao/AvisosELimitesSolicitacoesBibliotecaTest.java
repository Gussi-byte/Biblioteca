package com.library.demo.biblioteca.integracao;

import com.library.demo.suporte.ContextoAplicacaoHttp;
import static com.library.demo.biblioteca.integracao.ApoioSolicitacoesBiblioteca.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import jakarta.persistence.EntityManager;
import com.library.demo.biblioteca.aplicacao.ReservaAvisoBiblioteca;
import com.library.demo.biblioteca.aplicacao.RetencaoSolicitacoesBiblioteca;
import com.library.demo.biblioteca.configuracao.PropriedadesCriacaoBiblioteca;

/** Usa somente contas/dados sintéticos. Reserva avisos sem abrir qualquer conexão SMTP. */
@Transactional
@CenarioSolicitacoesBiblioteca
class AvisosELimitesSolicitacoesBibliotecaTest extends ContextoAplicacaoHttp {
    @Autowired org.springframework.jdbc.core.JdbcTemplate jdbc;
    private ApoioSolicitacoesBiblioteca cenario;
    @org.junit.jupiter.api.BeforeEach void prepararCenario() {
        cenario = new ApoioSolicitacoesBiblioteca(jdbc, mvc, AvisosELimitesSolicitacoesBibliotecaTest::sessaoComPapel);
    }
    @Autowired ReservaAvisoBiblioteca avisos;
    @Autowired RetencaoSolicitacoesBiblioteca retencao;
    @Autowired PropriedadesCriacaoBiblioteca regras;
    @Autowired EntityManager entidades;

    @Test void cadaAvisoEhReservadoUmaVezEUsaDestinosControlados() throws Exception {
        UUID id = UUID.fromString(cenario.enviar("PUBLICA", null));
        var suporte = avisos.reservar(id, "suporte@biblioteca.test");
        assertEquals("suporte@biblioteca.test", suporte.destinatario());
        assertTrue(suporte.texto().contains("Recife"));
        assertTrue(suporte.texto().contains("09:00"));
        assertTrue(suporte.texto().contains("Texto <b>literal</b>"));
        assertTrue(suporte.html().contains("Texto &lt;b&gt;literal&lt;/b&gt;"));
        assertNull(avisos.reservar(id, "suporte@biblioteca.test"));
        mvc.perform(cenario.comando(ADMIN + "/" + id + "/decisao", cenario.moderador, cenario.decisao(false))).andExpect(status().isOk());
        var resultado = avisos.reservar(id, "suporte@biblioteca.test");
        assertEquals(cenario.emailDono, resultado.destinatario());
        assertTrue(resultado.texto().contains("Pedido sintético recusado."));
        assertTrue(resultado.texto().contains("Informação incompleta"));
        assertTrue(resultado.html().contains("Informação incompleta"));
        assertFalse(resultado.html().contains("Texto <b>literal</b>"));
        assertNull(avisos.reservar(id, "suporte@biblioteca.test"));
    }

    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.ValueSource(strings = {"PUBLICA", "PRIVADA"})
    void aprovacaoComunicaPublicacaoRespeitandoVisibilidade(String visibilidade) throws Exception {
        UUID id = UUID.fromString(cenario.enviar(visibilidade, null));
        avisos.reservar(id, "suporte@biblioteca.test");
        mvc.perform(cenario.comando(ADMIN + "/" + id + "/decisao", cenario.moderador, cenario.decisao(true)))
                .andExpect(status().isOk());
        var resultado = avisos.reservar(id, "suporte@biblioteca.test");
        assertEquals(cenario.emailDono, resultado.destinatario());
        assertTrue(resultado.assunto().startsWith("Biblioteca aprovada"));
        assertTrue(resultado.texto().contains("foi aprovada e está publicada"));
        assertTrue(resultado.html().contains("<!doctype html>"));
        assertEquals(visibilidade.equals("PRIVADA"), resultado.texto().contains("contas autorizadas"));
        assertEquals(visibilidade.equals("PUBLICA"), resultado.texto().contains("galeria do Pórtico"));
        assertNull(avisos.reservar(id, "suporte@biblioteca.test"));
    }

    @Test void recusaExigeCategoriaUnicaEJustificativaPersistidasSemInterpretarHtml() throws Exception {
        String id = cenario.enviar("PUBLICA", null);
        var decisao = new java.util.HashMap<String, Object>(cenario.decisao(false));
        decisao.remove("categoriaRecusa");
        mvc.perform(cenario.comando(ADMIN + "/" + id + "/decisao", cenario.moderador, decisao)).andExpect(status().isBadRequest());
        for (Object invalida : List.of("OUTRA", List.of("INFORMACAO_INCOMPLETA", "DADOS_SENSIVEIS"))) {
            decisao.put("categoriaRecusa", invalida);
            mvc.perform(cenario.comando(ADMIN + "/" + id + "/decisao", cenario.moderador, decisao)).andExpect(status().isBadRequest());
        }
        decisao.put("categoriaRecusa", "DADOS_SENSIVEIS");
        for (String invalido : List.of("  ", "a".repeat(501), "Justificativa\u0001")) {
            decisao.put("motivo", invalido);
            mvc.perform(cenario.comando(ADMIN + "/" + id + "/decisao", cenario.moderador, decisao)).andExpect(status().isBadRequest());
        }
        mvc.perform(get(ADMIN + "/" + id).session(cenario.moderador)).andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("PENDENTE"));
        avisos.reservar(UUID.fromString(id), "suporte@biblioteca.test");
        decisao.put("motivo", "  Revise <b>este campo</b> & envie novamente.  ");
        mvc.perform(cenario.comando(ADMIN + "/" + id + "/decisao", cenario.moderador, decisao)).andExpect(status().isOk())
                .andExpect(jsonPath("$.categoriaRecusa").value("DADOS_SENSIVEIS"));
        entidades.flush(); entidades.clear();
        mvc.perform(get(ADMIN + "/" + id).session(cenario.moderador)).andExpect(status().isOk())
                .andExpect(jsonPath("$.categoriaRecusa").value("DADOS_SENSIVEIS"))
                .andExpect(jsonPath("$.motivo").value("Revise <b>este campo</b> & envie novamente."));
        var resultado = avisos.reservar(UUID.fromString(id), "suporte@biblioteca.test");
        assertTrue(resultado.texto().contains("Dados sensíveis"));
        assertTrue(resultado.texto().contains("<b>este campo</b> &"));
        assertTrue(resultado.html().contains("&lt;b&gt;este campo&lt;/b&gt; &amp;"));
        assertFalse(resultado.html().contains("<b>este campo</b>"));
        assertFalse(resultado.texto().contains("Texto <b>literal</b>"));
    }

    @Test void motivoOutroExigeJustificativaEPertenceAoAvisoDoSolicitante() throws Exception {
        UUID id = UUID.fromString(cenario.enviar("PUBLICA", null));
        var decisao = new java.util.HashMap<String, Object>(cenario.decisao(false));
        decisao.put("categoriaRecusa", "OUTRO");
        decisao.put("motivo", " ");
        mvc.perform(cenario.comando(ADMIN + "/" + id + "/decisao", cenario.moderador, decisao))
                .andExpect(status().isBadRequest());
        avisos.reservar(id, "suporte@biblioteca.test");
        decisao.put("motivo", "Justificativa complementar da administração.");
        mvc.perform(cenario.comando(ADMIN + "/" + id + "/decisao", cenario.moderador, decisao))
                .andExpect(status().isOk()).andExpect(jsonPath("$.categoriaRecusa").value("OUTRO"));
        entidades.flush(); entidades.clear();
        mvc.perform(get(ADMIN + "/" + id).session(cenario.moderador)).andExpect(status().isOk())
                .andExpect(jsonPath("$.categoriaRecusa").value("OUTRO"));
        var resultado = avisos.reservar(id, "suporte@biblioteca.test");
        assertEquals(cenario.emailDono, resultado.destinatario());
        assertTrue(resultado.texto().contains("Categoria: Outro"));
        assertTrue(resultado.html().contains("Categoria: Outro"));
        assertTrue(resultado.html().contains("Justificativa complementar da administração."));
    }

    @Test void prazoLogicoIndependeDaRotinaECancelamentoNaoProlongaRetencao() throws Exception {
        UUID id = UUID.fromString(cenario.enviar("PUBLICA", null));
        jdbc.update("update solicitacoes_criacao_biblioteca set criado_em = ? where id = ?",
                Timestamp.from(Instant.now().minus(Duration.ofDays(8))), id);
        entidades.clear();
        mvc.perform(get(API + "/atual").session(cenario.dono)).andExpect(status().isOk())
                .andExpect(jsonPath("$.pedido").doesNotExist()).andExpect(jsonPath("$.podeSolicitar").value(true));
        mvc.perform(get(ADMIN).session(cenario.moderador)).andExpect(status().isOk()).andExpect(jsonPath("$.pendentes").value(0));
        mvc.perform(cenario.comando(API + "/" + id + "/cancelar", cenario.dono, null)).andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("EXPIRADA"));
        entidades.flush();
        var encerrado = jdbc.queryForObject("select decidido_em from solicitacoes_criacao_biblioteca where id = ?", Timestamp.class, id);
        assertTrue(encerrado.toInstant().isBefore(Instant.now().minus(Duration.ofHours(23))));
        jdbc.update("update solicitacoes_criacao_biblioteca set decidido_em = ? where id = ?",
                Timestamp.from(Instant.now().minus(Duration.ofDays(15))), id);
        entidades.clear();
        mvc.perform(get(API + "/" + id).session(cenario.dono)).andExpect(status().isNotFound());
        assertNull(avisos.reservar(id, "suporte@biblioteca.test"));
        retencao.executar();
        assertEquals(0L, jdbc.queryForObject("select count(*) from solicitacoes_criacao_biblioteca where id = ?", Long.class, id));
    }

    @Test void limpezaRetomaLoteEncerradoRemoveDependenciasEPreservaRecenteMesmoDesabilitada() {
        Instant agora = Instant.now();
        UUID recente = null;
        for (int i = 0; i < 56; i++) {
            UUID id = UUID.randomUUID();
            boolean vencido = i < 55;
            jdbc.update("""
                    insert into solicitacoes_criacao_biblioteca
                        (id,solicitante_id,nome,visibilidade,pais,cidade,criado_em,
                         estado,pendencia,chave_envio,decidido_em)
                    values (?,?,'Retenção sintética','PUBLICA','Brasil','Recife',?,
                            'CANCELADA',null,?,?)
                    """, id, cenario.donoId, Timestamp.from(agora.minus(Duration.ofDays(16))), id,
                    Timestamp.from(vencido ? agora.minus(Duration.ofDays(15)) : agora));
            if (vencido) {
                jdbc.update("insert into imagens_biblioteca(id,solicitacao_id,conteudo) values (?,?,?)",
                        UUID.randomUUID(), id, new byte[]{1});
                jdbc.update("""
                        insert into solicitacao_biblioteca_horarios(solicitacao_id,dia,inicio,fim)
                        values (?,0,'09:00','17:00')
                        """, id);
            } else recente = id;
        }
        entidades.clear();
        boolean anterior = regras.isHabilitada();
        try {
            regras.setHabilitada(false);
            retencao.executar();
            assertEquals(6L, contarPedidosDaConta());
            assertEquals(5L, contarDependenciasDaConta("imagens_biblioteca"));
            assertEquals(5L, contarDependenciasDaConta("solicitacao_biblioteca_horarios"));
            retencao.executar();
            assertEquals(1L, contarPedidosDaConta());
            assertEquals(0L, contarDependenciasDaConta("imagens_biblioteca"));
            assertEquals(0L, contarDependenciasDaConta("solicitacao_biblioteca_horarios"));
            retencao.executar();
            assertEquals(1L, contarPedidosDaConta());
            assertEquals(recente, jdbc.queryForObject(
                    "select id from solicitacoes_criacao_biblioteca where solicitante_id = ?",
                    UUID.class, cenario.donoId));
            assertEquals(1L, jdbc.queryForObject("select count(*) from usuarios where id = ?", Long.class, cenario.donoId));
        } finally { regras.setHabilitada(anterior); }
    }

    private long contarPedidosDaConta() {
        return jdbc.queryForObject("select count(*) from solicitacoes_criacao_biblioteca where solicitante_id = ?",
                Long.class, cenario.donoId);
    }

    private long contarDependenciasDaConta(String tabela) {
        // Somente os dois nomes constantes deste teste; nenhum dado de entrada vira SQL.
        return jdbc.queryForObject("select count(*) from " + tabela
                + " d join solicitacoes_criacao_biblioteca p on p.id = d.solicitacao_id where p.solicitante_id = ?",
                Long.class, cenario.donoId);
    }

    @Test void interruptorRecusaEscritaMasPermiteConsultaECancelamento() throws Exception {
        String id = cenario.enviar("PUBLICA", null);
        boolean anterior = regras.isHabilitada();
        try {
            regras.setHabilitada(false);
            mvc.perform(get(API + "/atual").session(cenario.dono)).andExpect(status().isOk())
                    .andExpect(jsonPath("$.podeSolicitar").value(false));
            mvc.perform(cenario.comando(ADMIN + "/" + id + "/decisao", cenario.moderador, cenario.decisao(true)))
                    .andExpect(status().isServiceUnavailable());
            mvc.perform(cenario.comando(API + "/" + id + "/cancelar", cenario.dono, null)).andExpect(status().isOk());
            mvc.perform(cenario.comando(API, cenario.dono, cenario.dados(UUID.randomUUID(), "PUBLICA", null)))
                    .andExpect(status().isServiceUnavailable());
        } finally { regras.setHabilitada(anterior); }
    }

    @Test void horarioSemDiaOuRepetidoNaoViraDomingoImplicitamente() throws Exception {
        var entrada = cenario.dados(UUID.randomUUID(), "PUBLICA", null);
        entrada.put("horarios", List.of(Map.of("inicio", "09:00", "fim", "17:00")));
        mvc.perform(cenario.comando(API, cenario.dono, entrada)).andExpect(status().isBadRequest());
        entrada.put("horarios", List.of(Map.of("dia", 1, "inicio", "09:00", "fim", "17:00"),
                Map.of("dia", 1, "inicio", "10:00", "fim", "18:00")));
        mvc.perform(cenario.comando(API, cenario.dono, entrada)).andExpect(status().isBadRequest());
        assertEquals(0L, jdbc.queryForObject("select count(*) from solicitacoes_criacao_biblioteca where solicitante_id = ?", Long.class, cenario.donoId));
    }
}
