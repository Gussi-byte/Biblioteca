package com.library.demo.engajamento;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import java.time.*;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import com.library.demo.engajamento.configuracao.RotinaEngajamento;
import com.library.demo.engajamento.persistencia.ColetaEngajamentoRepository;
import com.library.demo.engajamento.persistencia.ManutencaoEngajamentoRepository;
import com.library.demo.reserva.aplicacao.ReservaService;

/** Integra MVC, segurança, migration e persistência; nenhum segredo, e-mail ou banco real é utilizado. */
@SpringBootTest(properties = {
    "spring.config.import=optional:classpath:/engajamento-sem-segredos.properties",
    "spring.datasource.url=jdbc:h2:mem:engajamento_http;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
    "spring.datasource.driver-class-name=org.h2.Driver", "spring.datasource.username=sa", "spring.datasource.password=",
    "spring.jpa.hibernate.ddl-auto=validate", "PORTAL_ADMIN_IDS=810001", "biblioteca.suporte.habilitado=false",
    "spring.security.oauth2.client.registration.google.client-id=test-client-id",
    "spring.security.oauth2.client.registration.google.client-secret=test-client-secret",
    "debug=false", "logging.level.root=WARN", "spring.main.banner-mode=off"
})
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@org.springframework.context.annotation.Import(EngajamentoHttpTest.TempoTeste.class)
class EngajamentoHttpTest {
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired RelogioMutavel relogio;
    @Autowired ManutencaoEngajamentoRepository manutencao;
    @MockitoBean RotinaEngajamento rotina;
    @MockitoBean ReservaService reservas;
    @MockitoSpyBean ColetaEngajamentoRepository coleta;
    private static final String PAINEL = "/portal/administracao/engajamento/dados";
    private static final String ATIVIDADE = "/api/engajamento/atividade";

    @BeforeEach void preparar() {
        // O relógio não volta para dentro da pausa provocada por um teste anterior.
        relogio.avancar(120);
        for (String tabela : List.of("engajamento_sessoes", "engajamento_paginas_hora", "engajamento_uso_hora", "engajamento_picos_hora", "engajamento_controle")) jdbc.update("DELETE FROM " + tabela);
        jdbc.update("DELETE FROM usuarios WHERE id IN (810001,810002,810003)");
        for (int i = 1; i <= 2; i++) jdbc.update("INSERT INTO usuarios(id,nome_usuario,email,senha,perfil,ativo,criado_em,atualizado_em) VALUES (?,?,?,'hash-sintetico',?,true,?,?)",
                810000 + i, "Conta sintética " + i, "sintetico" + i + "@biblioteca.test", i == 1 ? "LEITOR" : "ADMINISTRADOR",
                java.sql.Timestamp.from(relogio.instant()), java.sql.Timestamp.from(relogio.instant()));
        manutencao.inicializar(relogio.instant());
    }
    private MockHttpSession sessao(int numero) {
        var contexto = SecurityContextHolder.createEmptyContext();
        contexto.setAuthentication(new UsernamePasswordAuthenticationToken("sintetico" + numero + "@biblioteca.test", "",
                List.of(new SimpleGrantedAuthority("ROLE_" + (numero == 1 ? "LEITOR" : "ADMINISTRADOR")))));
        var sessao = new MockHttpSession();
        sessao.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, contexto);
        return sessao;
    }
    private org.springframework.test.web.servlet.request.RequestPostProcessor csrf(MockHttpSession sessao) throws Exception {
        var pedido = mvc.perform(get(PAINEL).session(sessao)).andReturn().getRequest();
        var token = (org.springframework.security.web.csrf.CsrfToken) pedido.getAttribute("_csrf");
        String valor = token.getToken();
        return requisicao -> { requisicao.addHeader(token.getHeaderName(), valor); return requisicao; };
    }
    private long total(String campo, String tabela) { return jdbc.queryForObject("SELECT COALESCE(" + campo + ",0) FROM " + tabela, Long.class); }

    @Test void painelSomenteGlobalSemDadosPessoaisENoStore() throws Exception {
        mvc.perform(get(PAINEL)).andExpect(status().is3xxRedirection());
        mvc.perform(get(PAINEL).session(sessao(2))).andExpect(status().isForbidden());
        var retorno = mvc.perform(get(PAINEL).session(sessao(1))).andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(jsonPath("$.referencia").value("2026-12-03"))
                .andExpect(jsonPath("$.cadastrosSemana").value(2))
                .andExpect(jsonPath("$.contas").value(0))
                .andExpect(jsonPath("$.paginas.length()").value(16)).andReturn();
        assertFalse(retorno.getResponse().getContentAsString().contains("sintetico1@"));
    }
    @Test void paginaPublicaSoAgregaERecursosApiErroNaoSaoPaginas() throws Exception {
        var resposta = mvc.perform(get("/portal")).andExpect(status().isOk()).andReturn();
        assertFalse(resposta.getResponse().getContentAsString().contains("engajamento-conta"));
        mvc.perform(get("/img/icone-portal-bibliotecas-3d.png")).andExpect(status().isOk());
        mvc.perform(get("/.well-known/appspecific/com.chrome.devtools.json").session(sessao(1))).andExpect(status().isNotFound());
        mvc.perform(get(PAINEL).session(sessao(1))).andExpect(status().isOk());
        assertEquals(1, total("SUM(visualizacoes)", "engajamento_paginas_hora"));
        assertEquals(0, total("COUNT(*)", "engajamento_sessoes"));
    }
    @Test void renderizaSinalUmaVezETrocaDeContaOuCsrfAusenteNaoMede() throws Exception {
        var sessao = sessao(1);
        var resposta = mvc.perform(get("/portal").session(sessao)).andExpect(status().isOk()).andReturn();
        String html = resposta.getResponse().getContentAsString();
        assertEquals(1, html.split("/js/portal/engajamento/atividade.js", -1).length - 1);
        mvc.perform(get(PAINEL).session(sessao)).andExpect(jsonPath("$.uso[0].visitas").value(1))
                .andExpect(jsonPath("$.uso[0].sessoes").value(0));
        relogio.avancar(30);
        mvc.perform(post(ATIVIDADE).session(sessao).header("X-Engajamento-Conta", "810001")
                .contentType("application/json").content("{\"pagina\":\"portal-inicio\"}")).andExpect(status().isForbidden());
        mvc.perform(post(ATIVIDADE).with(csrf(sessao)).session(sessao).header("X-Engajamento-Conta", "810002")
                .contentType("application/json").content("{\"pagina\":\"portal-inicio\"}")).andExpect(status().isConflict());
        for (int i = 0; i < 2; i++) mvc.perform(post(ATIVIDADE).with(csrf(sessao)).session(sessao).header("X-Engajamento-Conta", "810001")
                .contentType("application/json").content("{\"pagina\":\"portal-inicio\"}")).andExpect(status().isNoContent());
        assertEquals(30, total("SUM(segundos)", "engajamento_uso_hora"));
        mvc.perform(post(ATIVIDADE).with(csrf(sessao)).session(sessao).header("X-Engajamento-Conta", "810001")
                .contentType("application/json").content("{\"pagina\":\"/usuarios?email=nao-salvar\"}")).andExpect(status().isBadRequest());
    }
    @Test void retornoExigeOutraVisitaNaoApenasRecarregarOuCriarConta() throws Exception {
        var sessao = sessao(1);
        for (int i = 0; i < 2; i++) mvc.perform(get("/portal").session(sessao)).andExpect(status().isOk());
        mvc.perform(get(PAINEL).session(sessao)).andExpect(jsonPath("$.contas").value(1)).andExpect(jsonPath("$.retornos").value(0));
        relogio.avancar(1801);
        mvc.perform(get("/portal").session(sessao)).andExpect(status().isOk());
        mvc.perform(get(PAINEL).session(sessao)).andExpect(jsonPath("$.retornos").value(1));
    }
    /** Cadastro antigo não exclui a conta; só visitas medidas entram na base de retorno. */
    @Test void retornoIncluiContasAntigasSemVinculoEIgnoraCadastrosSemVisita() throws Exception {
        var antiga = java.sql.Timestamp.from(relogio.instant().minus(Duration.ofDays(365)));
        jdbc.update("UPDATE usuarios SET criado_em=? WHERE id=810001", antiga);
        jdbc.update("INSERT INTO usuarios(id,nome_usuario,email,senha,perfil,ativo,criado_em,atualizado_em) VALUES (810003,'Conta sem visita','sem-visita@biblioteca.test','hash-sintetico','LEITOR',true,?,?)", antiga, antiga);
        var antigaSemVinculo = sessao(1);
        mvc.perform(get("/portal").session(antigaSemVinculo)).andExpect(status().isOk());
        mvc.perform(get("/portal").session(antigaSemVinculo)).andExpect(status().isOk());
        mvc.perform(get("/portal").session(sessao(2))).andExpect(status().isOk());
        mvc.perform(get(PAINEL).session(antigaSemVinculo))
                .andExpect(jsonPath("$.contas").value(2))
                .andExpect(jsonPath("$.retornos").value(0))
                .andExpect(jsonPath("$.cadastrosSemana").value(1));
        relogio.avancar(1801);
        mvc.perform(get("/portal").session(antigaSemVinculo)).andExpect(status().isOk());
        mvc.perform(get(PAINEL).session(antigaSemVinculo))
                .andExpect(jsonPath("$.contas").value(2))
                .andExpect(jsonPath("$.retornos").value(1));
        assertEquals(3, jdbc.queryForObject("SELECT COUNT(*) FROM usuarios WHERE id IN (810001,810002,810003)", Integer.class));
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM usuario_biblioteca WHERE usuario_id IN (810001,810002,810003)", Integer.class));
    }
    @Test void soReservaPropriaConcluidaNoFluxoIncrementaEtapaFinal() throws Exception {
        var sessao = sessao(1);
        mvc.perform(get("/portal/bibliotecas").session(sessao)).andExpect(status().isOk());
        mvc.perform(get("/acervo").session(sessao)).andExpect(status().isOk());
        // Isola o contrato HTTP do serviço de negócio, já coberto pelas suítes de reserva.
        mvc.perform(post("/api/reservas").with(csrf(sessao)).session(sessao).contentType("application/json")
                .content("{\"obraId\":1}")).andExpect(status().isCreated());
        mvc.perform(get(PAINEL).session(sessao)).andExpect(jsonPath("$.funil[3].quantidade").value(1));
        when(reservas.criarParaUsuario(anyLong(), anyLong())).thenThrow(new IllegalArgumentException("Reserva recusada"));
        mvc.perform(post("/api/reservas").with(csrf(sessao)).session(sessao).contentType("application/json")
                .content("{\"obraId\":1}")).andExpect(status().isBadRequest());
        mvc.perform(get(PAINEL).session(sessao)).andExpect(jsonPath("$.funil[3].quantidade").value(1));
    }
    @Test void falhaDeColetaNaoInterrompePaginaNemInventaResultado() throws Exception {
        doThrow(new org.springframework.dao.DataAccessResourceFailureException("falha-sintetica"))
                .when(coleta).paginaPublica(any(), any());
        mvc.perform(get("/portal")).andExpect(status().isOk());
        assertEquals(0, total("SUM(visualizacoes)", "engajamento_paginas_hora"));
        mvc.perform(get(PAINEL).session(sessao(1))).andExpect(status().isOk()).andExpect(jsonPath("$.falhasColeta").isNumber());
    }
    @Test void sinalGrandeSemContentLengthNaoEDesserializadoNemPersistido() throws Exception {
        var sessao = sessao(1);
        mvc.perform(get("/portal").session(sessao)).andExpect(status().isOk());
        clearInvocations(coleta);
        mvc.perform(post(ATIVIDADE).with(csrf(sessao)).session(sessao).header("X-Engajamento-Conta", "810001")
                .contentType("application/json").content("{\"pagina\":\"" + "x".repeat(2048) + "\"}")
                .with(pedido -> { pedido.removeHeader("Content-Length"); return pedido; }))
                .andExpect(status().isBadRequest());
        verify(coleta, never()).atividade(anyLong(), anyString(), any());
    }
    @Test void falhaDeAberturaDaTransacaoNaoDerrubaPaginaERecuperaColeta() throws Exception {
        doThrow(new org.springframework.transaction.CannotCreateTransactionException("falha sintética de conexão"))
                .when(coleta).paginaPublica(any(), any());
        mvc.perform(get("/portal")).andExpect(status().isOk());
        mvc.perform(get("/portal")).andExpect(status().isOk());
        verify(coleta, times(1)).paginaPublica(any(), any());
        doCallRealMethod().when(coleta).paginaPublica(any(), any());
        relogio.avancar(30);
        mvc.perform(get("/portal")).andExpect(status().isOk());
        assertEquals(1, total("SUM(visualizacoes)", "engajamento_paginas_hora"));
    }
    @Test void sinalComFalhaDeTransacaoRetorna503SemRepetirGravacaoDurantePausa() throws Exception {
        var sessao = sessao(1);
        mvc.perform(get("/portal").session(sessao)).andExpect(status().isOk());
        relogio.avancar(30);
        doThrow(new org.springframework.transaction.CannotCreateTransactionException("conexão sintética"))
                .when(coleta).atividade(anyLong(), anyString(), any());
        for (int i = 0; i < 2; i++) mvc.perform(post(ATIVIDADE).with(csrf(sessao)).session(sessao)
                .header("X-Engajamento-Conta", "810001").contentType("application/json").content("{\"pagina\":\"portal-inicio\"}"))
                .andExpect(status().isServiceUnavailable()).andExpect(jsonPath("$.codigo").value("BANCO_INDISPONIVEL"))
                .andExpect(jsonPath("$.mensagem").value("O serviço de dados está temporariamente indisponível. Tente novamente mais tarde."));
        verify(coleta, times(1)).atividade(anyLong(), anyString(), any());
        doCallRealMethod().when(coleta).atividade(anyLong(), anyString(), any());
        relogio.avancar(30);
        mvc.perform(post(ATIVIDADE).with(csrf(sessao)).session(sessao).header("X-Engajamento-Conta", "810001")
                .contentType("application/json").content("{\"pagina\":\"portal-inicio\"}"))
                .andExpect(status().isNoContent());
    }
    @Test void contaDesativadaPerdeConsultaGlobalENaoContinuaSomandoTempo() throws Exception {
        var sessao = sessao(1);
        mvc.perform(get("/portal").session(sessao)).andExpect(status().isOk());
        jdbc.update("UPDATE usuarios SET ativo=false WHERE id=810001");
        mvc.perform(get(PAINEL).session(sessao)).andExpect(status().isForbidden());
        relogio.avancar(30);
        mvc.perform(post(ATIVIDADE).with(csrf(sessao)).session(sessao).header("X-Engajamento-Conta", "810001")
                .contentType("application/json").content("{\"pagina\":\"portal-inicio\"}"))
                .andExpect(status().isConflict());
        verify(coleta, never()).atividade(anyLong(), anyString(), any());
        assertEquals(0, total("SUM(segundos)", "engajamento_uso_hora"));
    }
    @TestConfiguration static class TempoTeste {
        @Bean @Primary RelogioMutavel relogioTeste() { return new RelogioMutavel(); }
    }
    static class RelogioMutavel extends Clock {
        final AtomicReference<Instant> instante = new AtomicReference<>(Instant.parse("2026-12-03T15:00:00Z"));
        void avancar(long segundos) { instante.updateAndGet(i -> i.plusSeconds(segundos)); }
        @Override public ZoneId getZone() { return ZoneId.of("America/Sao_Paulo"); }
        @Override public Clock withZone(ZoneId zona) { return Clock.fixed(instant(), zona); }
        @Override public Instant instant() { return instante.get(); }
    }
}
