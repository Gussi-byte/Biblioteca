package com.library.demo.biblioteca.integracao;

import java.util.*;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import com.library.demo.usuario.seguranca.ContextoNavegacao;
import tools.jackson.databind.json.JsonMapper;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

final class ApoioSolicitacoesBiblioteca {
    static final String API = "/api/portal/bibliotecas/solicitacoes";
    static final String ADMIN = "/portal/administracao/bibliotecas/solicitacoes";
    static final long MODERADOR = 950001L;
    private static final AtomicLong IDS = new AtomicLong(951000L);
    private final JdbcTemplate jdbc;
    private final org.springframework.test.web.servlet.MockMvc mvc;
    protected long donoId, terceiroId;
    protected MockHttpSession dono, terceiro, moderador;
    protected String emailDono;
    private final JsonMapper json = JsonMapper.builder().build();
    ApoioSolicitacoesBiblioteca(JdbcTemplate jdbc, org.springframework.test.web.servlet.MockMvc mvc,
            java.util.function.BiFunction<String, String, MockHttpSession> sessoes) {
        this.jdbc = jdbc; this.mvc = mvc;
        donoId = IDS.incrementAndGet(); terceiroId = IDS.incrementAndGet();
        conta(donoId); conta(terceiroId);
        if (jdbc.queryForObject("select count(*) from usuarios where id = ?", Long.class, MODERADOR) == 0) conta(MODERADOR);
        emailDono = email(donoId);
        dono = sessoes.apply(emailDono, "ROLE_PORTAL");
        terceiro = sessoes.apply(email(terceiroId), "ROLE_ADMINISTRADOR");
        moderador = sessoes.apply(email(MODERADOR), "ROLE_PORTAL");
    }
    protected String email(long id) { return "criacao-" + id + "@biblioteca.test"; }
    private void conta(long id) {
        jdbc.update("insert into usuarios(id,nome_usuario,email,senha,perfil,ativo,criado_em,atualizado_em) values (?,?,?,'hash-sintetico','LEITOR',true,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP)",
                id, "Conta sintética " + id, email(id));
    }
    protected MockHttpServletRequestBuilder comando(String url, MockHttpSession sessao, Object corpo) throws Exception {
        var r = mvc.perform(get("/portal/bibliotecas/criar").session(sessao)).andReturn();
        var csrf = (CsrfToken) r.getRequest().getAttribute("_csrf");
        var builder = post(url).session(sessao).header(csrf.getHeaderName(), csrf.getToken())
                .header("X-Contexto-Navegacao", ContextoNavegacao.obter(sessao));
        return corpo == null ? builder : builder.contentType("application/json").content(json.writeValueAsString(corpo));
    }
    protected Map<String,Object> dados(UUID chave, String visibilidade, String foto) {
        var valores = new LinkedHashMap<String,Object>();
        valores.put("chaveEnvio", chave.toString());
        valores.put("nome", "Biblioteca sintética " + donoId);
        valores.put("visibilidade", visibilidade);
        valores.put("descricao", "Acervo de teste. Texto <b>literal</b>.");
        valores.put("pais", "Brasil"); valores.put("cidade", "Recife"); valores.put("regiao", "PE");
        valores.put("endereco", "Rua de teste");
        valores.put("horarios", List.of(Map.of("dia", 0, "inicio", "09:00", "fim", "17:00")));
        valores.put("imagemBase64", foto);
        return valores;
    }
    protected String enviar(String visibilidade, String foto) throws Exception {
        var r = mvc.perform(comando(API, dono, dados(UUID.randomUUID(), visibilidade, foto)))
                .andDo(resultado -> { if (resultado.getResolvedException() != null) throw resultado.getResolvedException(); })
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk()).andReturn();
        return com.jayway.jsonpath.JsonPath.read(r.getResponse().getContentAsString(), "$.id");
    }
    protected Map<String,Object> decisao(boolean aprovar) {
        var dados = new java.util.HashMap<String, Object>();
        dados.put("aprovar", aprovar);
        dados.put("classificacao", "COMUNITARIA");
        dados.put("motivo", aprovar ? "" : "Pedido sintético recusado.");
        if (!aprovar) dados.put("categoriaRecusa", "INFORMACAO_INCOMPLETA");
        return dados;
    }
}
