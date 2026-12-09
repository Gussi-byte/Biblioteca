package com.library.demo.smoke;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.library.demo.biblioteca.aplicacao.RelatorioPortalService;
import com.library.demo.biblioteca.dominio.ResumoPortal;
import com.library.demo.acervo.compatibilidade.Obra;
import com.library.demo.acervo.compatibilidade.ObraService;
import com.library.demo.acervo.dominio.Exemplar;
import com.library.demo.emprestimo.dominio.Emprestimo;
import com.library.demo.emprestimo.dominio.StatusEmprestimo;
import com.library.demo.reserva.dominio.Reserva;
import com.library.demo.usuario.dominio.Usuario;

import jakarta.persistence.EntityManager;

/** Confere relatórios e logs do portal, autorização global e limites de consultas com banco de teste. */
@SpringBootTest(properties = {
                "spring.datasource.url=jdbc:h2:mem:relatorio_portal;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
                "spring.datasource.driver-class-name=org.h2.Driver", "spring.datasource.username=sa",
                "spring.datasource.password=", "spring.jpa.hibernate.ddl-auto=validate",
                "debug=false", "logging.level.root=WARN", "spring.main.banner-mode=off",
                "PORTAL_ADMIN_IDS=900001",
                "spring.jpa.properties.hibernate.session_factory.statement_inspector=com.library.demo.smoke.ContadorConsultasIdentidade",
                "spring.security.oauth2.client.registration.google.client-id=test-client-id",
                "spring.security.oauth2.client.registration.google.client-secret=test-client-secret"
})
@AutoConfigureMockMvc
@Transactional
@org.springframework.context.annotation.Import(RelatorioPortalHttpTest.FalhasSimuladas.class)
class RelatorioPortalHttpTest {
        @Autowired
        MockMvc mvc;
        @Autowired
        JdbcTemplate jdbc;
        @Autowired
        RelatorioPortalService relatorios;
        @Autowired
        ObraService obras;
        @Autowired
        EntityManager entidades;
        @Autowired
        com.library.demo.observabilidade.persistencia.DiarioOperacional diario;

        @BeforeEach
        void contasSinteticas() {
                conta(900001, "Administrador global", "global@teste.local", "LEITOR", "2010-01-01 00:00:00");
                conta(900002, "Administrador local", "local@teste.local", "ADMINISTRADOR", "2010-01-01 00:00:00");
        }

        @Test
        void apenasContaGlobalAutorizadaDeveVerRelatorioELink() throws Exception {
                String rota = "/portal/administracao/relatorios";
                mvc.perform(get(rota)).andExpect(status().is3xxRedirection());
                for (String papel : List.of("LEITOR", "BIBLIOTECARIO", "ADMINISTRADOR", "PORTAL")) {
                        mvc.perform(get(rota).session(sessao("local@teste.local", papel)))
                                        .andExpect(status().isForbidden());
                }
                var resposta = mvc.perform(get(rota).param("mes", "2020-02")
                                .session(sessao("global@teste.local", "PORTAL")))
                                .andExpect(status().isOk()).andExpect(view().name("portal/administracao/relatorios"))
                                .andExpect(header().string("Cache-Control", "no-store"))
                                .andExpect(model().attribute("administradorPortal", true)).andReturn();
                var html = resposta.getResponse().getContentAsString();
                assertTrue(html.contains("report-line"));
                assertTrue(html.contains("report-pie"));
                assertTrue(html.contains("/js/portal/administracao/relatorios.js"));
                assertTrue(html.contains("</html>"));
                assertEquals(2, html.split("data-portal-admin-access", -1).length - 1,
                                "O atalho autorizado deve existir no desktop e no menu mobile.");
                assertTrue(html.contains("portal-menu__administration"));
                // O nome/e-mail do titular aparecem no perfil; dados de outras contas não
                // aparecem.
                assertFalse(html.contains("local@teste.local"));
                assertFalse(html.contains("senha-codificada-sintetica"));
                var paginaLocal = mvc.perform(get("/portal").session(sessao("local@teste.local", "ADMINISTRADOR")))
                                .andExpect(model().attribute("administradorPortal", false)).andReturn();
                assertFalse(paginaLocal.getResponse().getContentAsString().contains("data-portal-admin-access"));
                mvc.perform(get("/portal").session(sessao("global@teste.local", "PORTAL")))
                                .andExpect(model().attribute("administradorPortal", true));
                jdbc.update("update usuarios set ativo = false where id = 900001");
                entidades.clear();
                mvc.perform(get(rota).session(sessao("global@teste.local", "PORTAL")))
                                .andExpect(status().isForbidden());
        }

        @Test
        void centralDeveReunirResumoEAtalhosSemAmpliarPermissoes() throws Exception {
                String rota = "/portal/administracao";
                mvc.perform(get(rota)).andExpect(status().is3xxRedirection());
                for (String papel : List.of("LEITOR", "BIBLIOTECARIO", "ADMINISTRADOR", "PORTAL")) {
                        mvc.perform(get(rota).session(sessao("local@teste.local", papel)))
                                        .andExpect(status().isForbidden());
                }
                var resposta = mvc.perform(get(rota).param("mes", "2020-02")
                                .session(sessao("global@teste.local", "PORTAL")))
                                .andExpect(status().isOk()).andExpect(view().name("portal/administracao/inicio"))
                                .andExpect(header().string("Cache-Control", "no-store"))
                                .andExpect(model().attributeExists("relatorio", "graficos"))
                                .andReturn();
                String html = resposta.getResponse().getContentAsString();
                assertTrue(html.contains("Áreas da administração"));
                assertTrue(html.contains("data-admin-tab=\"usuarios\""));
                assertTrue(html.contains("data-admin-tab=\"bibliotecas\""));
                assertTrue(html.contains("data-admin-tab=\"engajamento\""));
                assertTrue(html.contains("id=\"admin-panel-engajamento\""));
                assertTrue(html.contains("data-engagement-refresh"));
                assertTrue(html.contains("data-engagement-print"));
                assertFalse(html.contains("data-engagement-period"));
                assertTrue(html.contains("data-engagement-heat"));
                assertFalse(html.contains("data-admin-tab=\"feedback\""));
                assertTrue(html.contains("data-admin-open=\"relatorios\""));
                assertTrue(html.contains("aria-controls=\"admin-panel-relatorios\""));
                assertTrue(html.contains("/img/portal-administracao.png"));
                assertTrue(html.contains("report-line"));
                assertTrue(html.contains("report-pie"));
                assertTrue(html.contains("</html>"));
                assertFalse(html.contains("local@teste.local"));
                assertEquals(2, html.split("data-portal-admin-access", -1).length - 1);
                mvc.perform(get(rota).param("mes", "invalido")
                                .session(sessao("global@teste.local", "PORTAL")))
                                .andExpect(status().isBadRequest());
        }

        @Test
        void deveValidarMesSemAceitarConteudoArbitrarioOuFuturo() throws Exception {
                for (String mes : List.of("<script>alert(1)</script>", "2020-13", "1999-12", "9999-01")) {
                        mvc.perform(get("/portal/administracao/relatorios").param("mes", mes)
                                        .session(sessao("global@teste.local", "PORTAL")))
                                        .andExpect(status().isBadRequest());
                }
        }

        @Test
        void deveAgregarMesCompletoComSerieContinuaESemConfundirContasEVinculos() {
                conta(900003, "Inicio do mes", "inicio@teste.local", "LEITOR", "2020-02-01 00:00:00");
                conta(900004, "Fim do mes", "fim@teste.local", "LEITOR", "2020-02-29 23:59:59");
                conta(900005, "Mes seguinte", "seguinte@teste.local", "LEITOR", "2020-03-01 00:00:00");
                ResumoPortal r = relatorios.consultar("2020-02");
                assertEquals(2, r.novasContas());
                assertEquals(0, r.vinculos());
                assertEquals(6, r.evolucaoCadastros().size());
                assertEquals("2019-09", r.evolucaoCadastros().getFirst().mes());
                assertEquals(0, r.evolucaoCadastros().getFirst().quantidade());
                assertEquals(2, r.evolucaoCadastros().getLast().quantidade());
                assertEquals(0, r.emprestimosAtivos());
                assertEquals(0, r.reservasNoMes());
        }

        @Test
        void distribuicaoDeveExcluirInativasESomarVisibilidadesAtivas() {
                var antes = relatorios.consultar("2020-02");
                jdbc.update("""
                                insert into bibliotecas (nome, slug, ativa, visibilidade, criado_em, atualizado_em)
                                values ('Privada de teste', 'privada-relatorio', true, 'PRIVADA', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                  ('Inativa de teste', 'inativa-relatorio', false, 'PUBLICA', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
                                """);
                var depois = relatorios.consultar("2020-02");
                assertEquals(antes.bibliotecas() + 2, depois.bibliotecas());
                assertEquals(antes.bibliotecasAtivas() + 1, depois.bibliotecasAtivas());
                assertEquals(antes.publicasAtivas(), depois.publicasAtivas());
                assertEquals(antes.privadasAtivas() + 1, depois.privadasAtivas());
                assertEquals(depois.bibliotecasAtivas(), depois.publicasAtivas() + depois.privadasAtivas());
        }

        @Test
        void deveContarCirculacaoPorDataETaxaDeAtrasoSomenteEntreAtivos() {
                Obra obra = new Obra();
                obra.setTitulo("Acervo sintetico do relatorio");
                obra = obras.salvarComRelacionamentos(obra, "Autor", "Teste", null);
                Exemplar exemplar = entidades.createQuery(
                                "select e from Exemplar e where e.registroAcervo.obraLegada.id = :id", Exemplar.class)
                                .setParameter("id", obra.getId()).getResultList().getFirst();
                Usuario usuario = entidades.find(Usuario.class, 900001L);
                for (int i = 0; i < 2; i++) {
                        Emprestimo emprestimo = new Emprestimo();
                        emprestimo.vincularAoAcervo(obra, exemplar.getRegistroAcervo(), exemplar);
                        emprestimo.setUsuario(usuario);
                        emprestimo.setDataEmprestimo(LocalDate.of(2020, 2, 1));
                        emprestimo.setDataDevolucaoPrevista(LocalDate.of(2020, 2, 10));
                        if (i == 1) {
                                emprestimo.setStatus(StatusEmprestimo.DEVOLVIDO);
                                emprestimo.setDataDevolucaoReal(LocalDate.of(2020, 3, 1));
                        }
                        entidades.persist(emprestimo);
                }
                Reserva reserva = Reserva.builder().usuario(usuario).obra(obra)
                                .registroAcervo(exemplar.getRegistroAcervo()).build();
                entidades.persist(reserva);
                entidades.flush();
                jdbc.update("update reservas set criado_em = ? where id = ?",
                                LocalDateTime.of(2020, 2, 29, 12, 0), reserva.getId());
                var fevereiro = relatorios.consultar("2020-02");
                assertEquals(2, fevereiro.emprestimosNoMes());
                assertEquals(0, fevereiro.devolucoesNoMes());
                assertEquals(1, fevereiro.emprestimosAtivos());
                assertEquals(1, fevereiro.emprestimosAtrasados());
                assertEquals(1, fevereiro.reservasNoMes());
                assertEquals(1, fevereiro.reservasPendentes());
                assertEquals(1, relatorios.consultar("2020-03").devolucoesNoMes());
        }

        @Test
        void diarioTecnicoDeveExigirAdministradorGlobalEEntregarHtmlCompleto() throws Exception {
                for (String rota : List.of("/portal/administracao/logs", "/portal/administracao/logs/dados",
                                "/portal/administracao/logs/serie")) {
                        mvc.perform(get(rota)).andExpect(status().is3xxRedirection());
                        mvc.perform(get(rota).session(sessao("local@teste.local", "ADMINISTRADOR")))
                                        .andExpect(status().isForbidden());
                }
                var contaGlobal = sessao("global@teste.local", "PORTAL");
                String html = mvc.perform(get("/portal/administracao/logs").session(contaGlobal))
                                .andExpect(status().isOk()).andExpect(header().string("Cache-Control", "no-store"))
                                .andReturn().getResponse().getContentAsString();
                assertTrue(html.contains("data-ops-logs"));
                assertTrue(html.contains("data-serie-endpoint=\"/portal/administracao/logs/serie\""));
                assertTrue(html.contains("</html>"));
                mvc.perform(get("/portal/administracao/logs/dados").session(contaGlobal))
                                .andExpect(status().isOk()).andExpect(header().string("Cache-Control", "no-store"))
                                .andExpect(jsonPath("$.consultadoEm").isString())
                                .andExpect(jsonPath("$.armazenamento.limiteConsulta").value(10000));
                mvc.perform(get("/portal/administracao/logs/dados").session(contaGlobal)
                                .param("de", "2026-01-01T00:00:00Z").param("ate", "2026-02-01T00:00:00Z"))
                                .andExpect(status().isBadRequest());
        }

        @Test
        void serieDoGraficoExigeContaGlobalAtivaEEntregaSomenteAgregados() throws Exception {
                String rota = "/portal/administracao/logs/serie";
                var global = sessao("global@teste.local", "PORTAL");
                mvc.perform(get(rota).session(global).param("de", "2026-11-13T11:00:00Z")
                                .param("ate", "2026-11-13T12:00:00Z"))
                                .andExpect(status().isOk()).andExpect(header().string("Cache-Control", "no-store"))
                                .andExpect(jsonPath("$.consultadoEm").isString())
                                .andExpect(jsonPath("$.serie.length()").value(24))
                                .andExpect(jsonPath("$.requisicoes").isNumber())
                                .andExpect(jsonPath("$.itens").doesNotExist())
                                .andExpect(jsonPath("$.recorrencias").doesNotExist())
                                .andExpect(jsonPath("$.p95Ms").doesNotExist());
                mvc.perform(get(rota).session(global)).andExpect(status().isBadRequest());
                mvc.perform(get(rota).session(global).param("de", "invalido").param("ate", "2026-11-13T12:00:00Z"))
                                .andExpect(status().isBadRequest());
                mvc.perform(get(rota).session(global).param("de", "2026-01-01T00:00:00Z")
                                .param("ate", "2026-02-01T00:00:00Z"))
                                .andExpect(status().isBadRequest());
                jdbc.update("update usuarios set ativo = false where id = 900001");
                entidades.clear();
                mvc.perform(get(rota).session(global).param("de", "2026-11-13T11:00:00Z")
                                .param("ate", "2026-11-13T12:00:00Z"))
                                .andExpect(status().isForbidden());
        }

        @Test
        void medeConsultasDeIdentidadeNaLeituraAdministrativa() throws Exception {
                jdbc.update("update usuarios set google_subject = 'subject-global-sintetico' where id = 900001");
                entidades.clear();
                for (String identidade : List.of("global@teste.local", "subject-global-sintetico")) {
                        try (var captura = ContadorConsultasIdentidade.iniciar()) {
                                mvc.perform(get("/portal/administracao/logs/serie")
                                                .session(sessao(identidade, "PORTAL"))
                                                .param("de", "2026-11-13T11:00:00Z")
                                                .param("ate", "2026-11-13T12:00:00Z"))
                                                .andExpect(status().isOk());
                                int esperado = identidade.contains("@") ? 1 : 2;
                                assertEquals(esperado, captura.consultas().size());
                                System.out.printf("IDENTIDADE_SQL modo=%s consultas=%d%n",
                                                identidade.contains("@") ? "local" : "google_subject",
                                                captura.consultas().size());
                        }
                }
        }

        @Test
        void falhasControladasDevemGerarUmEventoSemVazarSqlOuCredenciais() throws Exception {
                var contaGlobal = sessao("global@teste.local", "PORTAL");
                var ausente = mvc.perform(get("/api/teste-observabilidade/ausente").session(contaGlobal))
                                .andExpect(status().isNotFound())
                                .andExpect(jsonPath("$.codigo").value("RECURSO_NAO_ENCONTRADO"))
                                .andExpect(jsonPath("$.status").value(404)).andReturn();
                assertEquals(1, diario.consultarJanela().stream().filter(item -> item.id().equals(
                                ausente.getResponse().getHeader("X-Request-Id"))).count());
                mvc.perform(get("/api/teste-observabilidade/conflito").session(contaGlobal))
                                .andExpect(status().isConflict())
                                .andExpect(jsonPath("$.codigo").value("CONFLITO_NEGOCIO"));
                var banco = mvc.perform(get("/api/teste-observabilidade/banco").session(contaGlobal))
                                .andExpect(status().isServiceUnavailable())
                                .andExpect(jsonPath("$.codigo").value("BANCO_INDISPONIVEL"))
                                .andExpect(jsonPath("$.eventoId").exists()).andReturn();
                assertFalse(banco.getResponse().getContentAsString().contains("password="));
                var evento = diario.consultarJanela().stream().filter(item -> item.id().equals(
                                banco.getResponse().getHeader("X-Request-Id"))).findFirst().orElseThrow();
                assertEquals(com.library.demo.observabilidade.dominio.NivelLog.ERROR, evento.nivel());
                assertFalse(evento.toString().contains("segredo-sintetico"));
                mvc.perform(get("/api/teste-observabilidade/inesperado").session(contaGlobal))
                                .andExpect(status().isInternalServerError())
                                .andExpect(jsonPath("$.codigo").value("FALHA_INTERNA"))
                                .andExpect(jsonPath("$.detail").value(
                                                "Não foi possível concluir a operação. Tente novamente mais tarde."));
        }

        @Test
        void identifica404DeRecursoFixoSemExporParametrosEEntregaGrupoDetalhado() throws Exception {
                var global = sessao("global@teste.local", "PORTAL");
                var resposta = mvc.perform(get("/.well-known/appspecific/com.chrome.devtools.json")
                                .param("token", "segredo-sintetico").session(global))
                                .andExpect(status().isNotFound())
                                .andExpect(jsonPath("$.codigo").value("RECURSO_ESTATICO_NAO_ENCONTRADO")).andReturn();
                var id = resposta.getResponse().getHeader("X-Request-Id");
                var evento = diario.consultarJanela().stream().filter(item -> item.id().equals(id)).findFirst()
                                .orElseThrow();
                assertEquals("/.well-known/appspecific/com.chrome.devtools.json", evento.rota());
                assertEquals("org.springframework.web.servlet.resource.NoResourceFoundException", evento.origem());
                assertEquals("Recurso estático não encontrado.", evento.descricao());
                assertFalse(evento.toString().contains("segredo-sintetico"));
                mvc.perform(get("/portal/administracao/logs/dados").session(global))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath(
                                                "$.recorrencias[?(@.codigo == 'RECURSO_ESTATICO_NAO_ENCONTRADO')].ultimaOcorrencia")
                                                .isNotEmpty());
        }

        /** A resposta pública permanece genérica; somente o diário privado recebe o SQLState permitido. */
        @Test
        void conflitoDeDadosTemDiagnosticoPrivadoSemExporSqlOuDadosNaResposta() throws Exception {
                var global = sessao("global@teste.local", "PORTAL");
                var resposta = mvc.perform(get("/api/teste-observabilidade/conflito-dados").session(global))
                        .andExpect(status().isConflict()).andExpect(jsonPath("$.codigo").value("CONFLITO_DADOS"))
                        .andReturn();
                String publico = resposta.getResponse().getContentAsString();
                assertFalse(publico.contains("23514"));
                assertFalse(publico.contains("password"));
                assertFalse(publico.contains("SELECT"));
                var id = resposta.getResponse().getHeader("X-Request-Id");
                var evento = diario.consultarJanela().stream().filter(e -> e.id().equals(id)).findFirst().orElseThrow();
                assertTrue(evento.descricao().contains("SQLState 23514"));
                assertEquals("CONFLITO_DADOS", evento.codigo());
                assertEquals("org.springframework.dao.DataIntegrityViolationException", evento.origem());
                assertFalse(evento.toString().contains("segredo-sintetico"));
                mvc.perform(get("/portal/administracao/logs/dados").session(global).param("busca", "SQLState 23514"))
                        .andExpect(status().isOk()).andExpect(header().string("Cache-Control", "no-store"))
                        .andExpect(jsonPath("$.itens[0].descricao").value(evento.descricao()));
                mvc.perform(get("/portal/administracao/logs/dados").session(sessao("local@teste.local", "ADMINISTRADOR")))
                        .andExpect(status().isForbidden());
        }
        /** Simula falhas apenas no contexto importado por esta suíte de testes. */
        @org.springframework.boot.test.context.TestComponent
        @org.springframework.web.bind.annotation.RestController
        @org.springframework.web.bind.annotation.RequestMapping("/api/teste-observabilidade")
        static class FalhasSimuladas {
                @org.springframework.web.bind.annotation.GetMapping("/ausente")
                public void ausente() {
                        throw new com.library.demo.compartilhado.excecao.ExcecaoRecursoNaoEncontrado(
                                        "Obra não encontrada.");
                }

                @org.springframework.web.bind.annotation.GetMapping("/conflito")
                public void conflito() {
                        throw new com.library.demo.compartilhado.excecao.ExcecaoConflitoNegocio("Conflito de teste.");
                }

                @org.springframework.web.bind.annotation.GetMapping("/conflito-dados")
                public void conflitoDados() {
                        throw new org.springframework.dao.DataIntegrityViolationException(
                                "password=segredo-sintetico SELECT usuarios",
                                new java.sql.SQLException("email=segredo-sintetico", "23514"));
                }
                @org.springframework.web.bind.annotation.GetMapping("/banco")
                public void banco() {
                        throw new org.springframework.dao.DataAccessResourceFailureException(
                                        "password=segredo-sintetico SELECT usuarios");
                }

                @org.springframework.web.bind.annotation.GetMapping("/inesperado")
                public void inesperado() {
                        throw new IllegalStateException("token=segredo-sintetico");
                }
        }

        @Test
        void consultaDeLogsCombinaMetodoNivelEBuscaERejeitaMetodoInvalido() throws Exception {
                var global = sessao("global@teste.local", "PORTAL");
                mvc.perform(get("/api/teste-observabilidade/ausente").session(global)).andExpect(status().isNotFound());
                mvc.perform(get("/portal/administracao/logs/dados").session(global)
                                .param("metodo", "GET").param("nivel", "WARN").param("busca", "RECURSO_NAO_ENCONTRADO"))
                                .andExpect(status().isOk()).andExpect(jsonPath("$.itens[0].metodo").value("GET"))
                                .andExpect(jsonPath("$.itens[0].codigo").value("RECURSO_NAO_ENCONTRADO"));
                mvc.perform(get("/portal/administracao/logs/dados").session(global)
                                .param("metodo", "POST").param("busca", "RECURSO_NAO_ENCONTRADO"))
                                .andExpect(status().isOk()).andExpect(jsonPath("$.total").value(0));
                mvc.perform(get("/portal/administracao/logs/dados").session(global).param("metodo", "GET.*"))
                                .andExpect(status().isBadRequest());
        }

        private void conta(long id, String nome, String email, String perfil, String criado) {
                jdbc.update("""
                                insert into usuarios (id, nome_usuario, email, senha, perfil, ativo, criado_em, atualizado_em)
                                values (?, ?, ?, 'senha-codificada-sintetica', ?, true, ?, ?)
                                """,
                                id, nome, email, perfil, java.sql.Timestamp.valueOf(criado),
                                java.sql.Timestamp.valueOf(criado));
        }

        private MockHttpSession sessao(String email, String papel) {
                var contexto = SecurityContextHolder.createEmptyContext();
                contexto.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(email, null,
                                List.of(new SimpleGrantedAuthority("ROLE_" + papel))));
                var sessao = new MockHttpSession();
                sessao.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, contexto);
                return sessao;
        }
}
