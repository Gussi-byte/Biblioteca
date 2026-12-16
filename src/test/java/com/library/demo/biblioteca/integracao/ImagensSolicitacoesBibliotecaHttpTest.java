package com.library.demo.biblioteca.integracao;

import com.library.demo.suporte.ContextoAplicacaoHttp;
import static com.library.demo.biblioteca.integracao.ApoioSolicitacoesBiblioteca.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.time.Duration;
import java.time.Instant;
import java.util.*;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import com.library.demo.biblioteca.aplicacao.RetencaoSolicitacoesBiblioteca;

@Transactional
@CenarioSolicitacoesBiblioteca
class ImagensSolicitacoesBibliotecaHttpTest extends ContextoAplicacaoHttp {
    @Autowired org.springframework.jdbc.core.JdbcTemplate jdbc;
    private ApoioSolicitacoesBiblioteca cenario;
    @org.junit.jupiter.api.BeforeEach void prepararCenario() {
        cenario = new ApoioSolicitacoesBiblioteca(jdbc, mvc, ImagensSolicitacoesBibliotecaHttpTest::sessaoComPapel);
    }
    @Autowired RetencaoSolicitacoesBiblioteca retencao;
    private String foto() throws Exception {
        var imagem = new BufferedImage(20, 10, BufferedImage.TYPE_INT_RGB);
        var bytes = new ByteArrayOutputStream();
        ImageIO.write(imagem, "png", bytes);
        return Base64.getEncoder().encodeToString(bytes.toByteArray());
    }
    @Test void imagemPendenteEhPrivadaENaoEhDuplicadaAoAprovar() throws Exception {
        String id = cenario.enviar("PRIVADA", foto());
        mvc.perform(get(ADMIN + "/" + id + "/imagem").session(cenario.dono)).andExpect(status().isForbidden());
        var conteudo = mvc.perform(get(ADMIN + "/" + id + "/imagem").session(cenario.moderador))
                .andExpect(status().isOk()).andExpect(content().contentType("image/jpeg"))
                .andExpect(header().string("Cache-Control", "no-store")).andReturn().getResponse().getContentAsByteArray();
        assertEquals(255, Byte.toUnsignedInt(conteudo[0])); assertEquals(216, Byte.toUnsignedInt(conteudo[1]));
        var r = mvc.perform(cenario.comando(ADMIN + "/" + id + "/decisao", cenario.moderador, cenario.decisao(true)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        long biblioteca = com.jayway.jsonpath.JsonPath.<Number>read(r, "$.bibliotecaId").longValue();
        assertEquals(1L, jdbc.queryForObject("select count(*) from imagens_biblioteca where biblioteca_id = ?", Long.class, biblioteca));
        assertEquals(0L, jdbc.queryForObject("select count(*) from imagens_biblioteca where solicitacao_id = ?", Long.class, UUID.fromString(id)));
        mvc.perform(get("/portal/bibliotecas/" + biblioteca + "/imagem")).andExpect(status().isNotFound());
        mvc.perform(get("/portal/bibliotecas/" + biblioteca + "/imagem").session(cenario.terceiro)).andExpect(status().isNotFound());
        mvc.perform(get("/portal/bibliotecas/" + biblioteca + "/imagem").session(cenario.dono)).andExpect(status().isOk());
        jdbc.update("update solicitacoes_criacao_biblioteca set decidido_em = ? where id = ?",
                java.sql.Timestamp.from(Instant.now().minus(Duration.ofDays(15))), UUID.fromString(id));
        retencao.executar();
        assertEquals(0L, jdbc.queryForObject("select count(*) from solicitacoes_criacao_biblioteca where id = ?", Long.class, UUID.fromString(id)));
        assertEquals(1L, jdbc.queryForObject("select count(*) from bibliotecas where id = ?", Long.class, biblioteca));
        assertEquals(1L, jdbc.queryForObject("select count(*) from imagens_biblioteca where biblioteca_id = ?", Long.class, biblioteca));
    }
    @Test void cancelarOuRecusarDescartaAImagemDoPedido() throws Exception {
        String id = cenario.enviar("PUBLICA", foto());
        mvc.perform(cenario.comando(ADMIN + "/" + id + "/decisao", cenario.moderador, cenario.decisao(false))).andExpect(status().isOk());
        assertEquals(0L, jdbc.queryForObject("select count(*) from imagens_biblioteca where solicitacao_id = ?", Long.class, UUID.fromString(id)));
        String novo = cenario.enviar("PUBLICA", foto());
        mvc.perform(cenario.comando(API + "/" + novo + "/cancelar", cenario.dono, null)).andExpect(status().isOk());
        assertEquals(0L, jdbc.queryForObject("select count(*) from imagens_biblioteca where solicitacao_id = ?", Long.class, UUID.fromString(novo)));
    }
    @Test void svgOuCorpoAcimaDoLimiteNaoChegamAoArmazenamento() throws Exception {
        var dados = cenario.dados(UUID.randomUUID(), "PUBLICA", Base64.getEncoder().encodeToString("<svg onload='alert(1)'/>".getBytes()));
        mvc.perform(cenario.comando(API, cenario.dono, dados)).andExpect(status().isBadRequest());
        dados.put("imagemBase64", "A".repeat(800000));
        mvc.perform(cenario.comando(API, cenario.dono, dados)).andExpect(status().isBadRequest());
        assertEquals(0L, jdbc.queryForObject("select count(*) from solicitacoes_criacao_biblioteca where solicitante_id = ?", Long.class, cenario.donoId));
    }
}
