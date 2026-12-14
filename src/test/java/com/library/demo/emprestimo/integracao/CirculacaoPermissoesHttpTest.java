package com.library.demo.emprestimo.integracao;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.regex.Pattern;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.jayway.jsonpath.JsonPath;
import com.library.demo.acervo.compatibilidade.Obra;
import com.library.demo.acervo.compatibilidade.SincronizadorAcervoLegado;
import com.library.demo.acervo.compatibilidade.StatusObra;
import com.library.demo.acervo.persistencia.ExemplarRepository;
import com.library.demo.acervo.persistencia.RegistroAcervoRepository;
import com.library.demo.biblioteca.dominio.Biblioteca;
import com.library.demo.biblioteca.dominio.VinculoUsuarioBiblioteca;
import com.library.demo.biblioteca.web.sessao.ContextoBibliotecaSessao;
import com.library.demo.emprestimo.dominio.Emprestimo;
import com.library.demo.reserva.dominio.Reserva;
import com.library.demo.suporte.BancoPostgresTeste;
import com.library.demo.usuario.dominio.PerfilUsuario;
import com.library.demo.usuario.dominio.Usuario;

/**
 * HTTP, segurança e commits reais: a classe não participa de uma transação de
 * teste.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
                "server.address=127.0.0.1", "spring.config.import=",
                "spring.datasource.url=jdbc:h2:mem:circulacao_http;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
                "spring.datasource.driver-class-name=org.h2.Driver",
                "spring.datasource.username=sa", "spring.datasource.password=",
                "spring.jpa.hibernate.ddl-auto=validate", "spring.jpa.show-sql=false",
                "logging.level.root=WARN", "spring.main.banner-mode=off", "debug=false",
                "biblioteca.logs.persistir=false",
                "biblioteca.reserva.verificacao-expiracao-ms=3600000",
                "biblioteca.notificacao.verificacao-lembretes-ms=3600000",
                "spring.security.oauth2.client.registration.google.client-id=test-client-id",
                "spring.security.oauth2.client.registration.google.client-secret=test-client-secret"
})
@AutoConfigureMockMvc
@Import(CirculacaoPermissoesHttpTest.RelogioTeste.class)
@DirtiesContext
class CirculacaoPermissoesHttpTest {
        private static final Instant INSTANTE = Instant.parse("2026-11-24T12:00:00Z");
        private static final LocalDate HOJE = LocalDate.ofInstant(INSTANTE, ZoneOffset.UTC);
        private static final String SENHA = "Senha-fixture-2026!";

        @Autowired
        private EntityManager entidades;
        @Autowired
        private PlatformTransactionManager transacoes;
        @Autowired
        private SincronizadorAcervoLegado acervo;
        @Autowired
        private RegistroAcervoRepository registros;
        @Autowired
        private ExemplarRepository exemplares;
        @Autowired
        private ContextoBibliotecaSessao contextoBiblioteca;
        @Autowired
        private PasswordEncoder senhas;
        @Autowired
        private JdbcTemplate jdbc;
        @Autowired
        private MockMvc mvc;
        @Value("${local.server.port}")
        private int porta;
        private Cenario c;
        private String senhaCodificada;

        @DynamicPropertySource
        static void postgresDescartavel(DynamicPropertyRegistry registro) {
                // Usa PostgreSQL somente quando o ambiente fornece um banco de teste
                // descartável.
                BancoPostgresTeste.configurarSeInformado(registro);
        }

        @BeforeEach
        void prepararDadosCommitados() {
                // Cada caso recebe pessoas e obras próprias em duas bibliotecas diferentes.
                if (senhaCodificada == null)
                        senhaCodificada = senhas.encode(SENHA);
                // O commit ocorre antes da requisição: a resposta será conferida no banco real.
                c = Objects.requireNonNull(new TransactionTemplate(transacoes).execute(status -> {
                        var local = biblioteca();
                        var externa = biblioteca();
                        var admin = usuario(local, PerfilUsuario.ADMINISTRADOR);
                        var bibliotecario = usuario(local, PerfilUsuario.BIBLIOTECARIO);
                        var leitor = usuario(local, PerfilUsuario.LEITOR);
                        var outro = usuario(local, PerfilUsuario.LEITOR);
                        var externo = usuario(externa, PerfilUsuario.LEITOR);
                        return new Cenario(local, admin, bibliotecario, leitor, outro,
                                        obra(local, StatusObra.DISPONIVEL), reserva(local, leitor),
                                        emprestimo(local, leitor),
                                        reserva(externa, externo), emprestimo(externa, externo));
                }));
        }

        @Test
        void loginReservaRetiradaRenovacaoEDevolucaoDevemFuncionarEmHttpReal() throws Exception {
                // Abre duas sessões independentes por login real, com cookies e CSRF.
                var leitor = entrarPeloServidor(c.leitor());
                var equipe = entrarPeloServidor(c.admin());
                // O leitor solicita; a reserva precisa existir no banco como pendente.
                var criada = enviar(leitor, "POST", "/api/reservas", "{\"obraId\":" + c.livre().getId() + "}");
                assertEquals(201, criada.statusCode(), criada.body());
                long reserva = numero(criada.body(), "$.id");
                assertEquals("PENDENTE", texto("select status from reservas where id = ?", reserva));

                // A equipe aprova e atende a reserva, gerando um único empréstimo.
                assertEquals(200, enviar(equipe, "PATCH", "/api/admin/reservas/" + reserva + "/aprovar", "")
                                .statusCode());
                var retirada = enviar(equipe, "POST", "/api/emprestimos/reservas/" + reserva + "/atender", datas());
                assertEquals(201, retirada.statusCode(), retirada.body());
                long emprestimo = numero(retirada.body(), "$.emprestimoId");
                assertEquals("ATENDIDA", texto("select status from reservas where id = ?", reserva));
                assertEquals(1, quantidade("select count(*) from emprestimos where reserva_id = ?", reserva));

                // Uma devolução encerra também a renovação que ainda aguardava decisão.
                var renovacao = enviar(leitor, "POST", "/api/renovacoes/emprestimos/" + emprestimo, "");
                assertEquals(201, renovacao.statusCode(), renovacao.body());
                long pedido = numero(renovacao.body(), "$.id");
                assertEquals(200, enviar(equipe, "PATCH", "/api/emprestimos/" + emprestimo + "/devolver", "")
                                .statusCode());

                // Confere os efeitos persistidos, além dos códigos HTTP recebidos.
                assertEquals("DEVOLVIDO", texto("select status from emprestimos where id = ?", emprestimo));
                assertEquals(HOJE, jdbc.queryForObject("select data_devolucao_real from emprestimos where id = ?",
                                LocalDate.class, emprestimo));
                assertEquals("REJEITADA", texto("select status from solicitacoes_renovacao where id = ?", pedido));
                assertEquals("DISPONIVEL", texto("select status from exemplares where id = ?",
                                numero(retirada.body(), "$.exemplarId")));

                // Repetir a devolução não gera nova decisão nem notificação duplicada.
                int notificacoes = notificacoes(c.leitor());
                assertEquals(200, enviar(equipe, "PATCH", "/api/emprestimos/" + emprestimo + "/devolver", "")
                                .statusCode());
                assertEquals(notificacoes, notificacoes(c.leitor()));
                assertEquals(1, quantidade("select count(*) from emprestimos where reserva_id = ?", reserva));
                assertEquals(409, enviar(equipe, "POST", "/api/emprestimos/reservas/" + reserva + "/atender", datas())
                                .statusCode());
        }

        @ParameterizedTest(name = "gestão de reserva permitida para {0}")
        @EnumSource(value = PerfilUsuario.class, names = { "ADMINISTRADOR", "BIBLIOTECARIO" })
        void equipeDeveCriarListarEDecidirReservasComPersistencia(PerfilUsuario perfil) throws Exception {
                // Repete o fluxo para os dois cargos que podem administrar a circulação.
                var operador = perfil == PerfilUsuario.ADMINISTRADOR ? c.admin() : c.bibliotecario();
                executar("POST", "/api/admin/reservas", operador,
                                "{\"obraId\":" + c.livre().getId() + ",\"usuarioId\":" + c.leitor().getId() + "}", true)
                                .andExpect(status().isCreated()).andExpect(jsonPath("$.status").value("PENDENTE"));
                long id = Objects.requireNonNull(jdbc.queryForObject("select id from reservas where obra_id = ?",
                                Long.class, c.livre().getId()));
                executar("GET", "/api/admin/reservas", operador, "", false)
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$[?(@.id == " + id + ")]").isNotEmpty());
                executar("PATCH", "/api/admin/reservas/" + id + "/aprovar", operador, "", true)
                                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("APROVADA"));
                executar("PATCH", "/api/admin/reservas/" + id + "/cancelar", operador, "", true)
                                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CANCELADA"));
                executar("PATCH", "/api/admin/reservas/" + c.reserva().getId() + "/rejeitar", operador, "", true)
                                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("REJEITADA"));
                // A decisão deve liberar a obra e permanecer gravada no banco.
                assertEquals("CANCELADA", texto("select status from reservas where id = ?", id));
                assertEquals("DISPONIVEL", texto("select status from obras where id = ?", c.livre().getId()));
                assertEquals("REJEITADA", texto("select status from reservas where id = ?", c.reserva().getId()));
        }

        @ParameterizedTest(name = "leitor não pode executar {0}")
        @ValueSource(strings = { "listar", "criar", "aprovar", "rejeitar", "cancelar", "emprestar", "atender",
                        "devolver", "excluir" })
        void leitorNaoDeveExecutarOperacoesAdministrativas(String acao) throws Exception {
                // Usa um leitor autenticado com CSRF válido para isolar a falta de permissão.
                String metodo = switch (acao) {
                        case "listar" -> "GET";
                        case "criar", "emprestar", "atender" -> "POST";
                        case "excluir" -> "DELETE";
                        default -> "PATCH";
                };
                String rota = rota(acao, c.reserva().getId(), c.emprestimo().getId());
                executar(metodo, rota, c.leitor(), "{}", true).andExpect(status().isForbidden());
                // A recusa não pode mudar empréstimos, reservas ou notificações.
                verificarEstadosIniciais();
                assertEquals(0, notificacoes(c.leitor()));
        }

        @ParameterizedTest(name = "CSRF obrigatório para {0}")
        @ValueSource(strings = { "criar", "aprovar", "rejeitar", "cancelar", "devolver", "excluir" })
        void mutacoesAdministrativasSemCsrfNaoDevemAlterarDados(String acao) throws Exception {
                // O administrador tem o cargo correto, mas a requisição não envia CSRF.
                String metodo = acao.equals("criar") ? "POST" : acao.equals("excluir") ? "DELETE" : "PATCH";
                executar(metodo, rota(acao, c.reserva().getId(), c.emprestimo().getId()), c.admin(), "{}", false)
                                .andExpect(status().isForbidden());
                verificarEstadosIniciais();
                assertEquals(0, notificacoes(c.leitor()));
        }

        @ParameterizedTest(name = "ID externo não pode executar {0}")
        @ValueSource(strings = { "aprovar", "rejeitar", "cancelar", "devolver", "excluir" })
        void administradorLocalNaoDeveAlterarDadosDeOutraBiblioteca(String acao) throws Exception {
                // Mantém a sessão na biblioteca local e tenta usar um ID da outra instituição.
                String metodo = acao.equals("excluir") ? "DELETE" : "PATCH";
                executar(metodo, rota(acao, c.reservaExterna().getId(), c.emprestimoExterno().getId()), c.admin(), "",
                                true)
                                .andExpect(status().isBadRequest())
                                .andExpect(jsonPath("$.codigo").value("REQUISICAO_INVALIDA"));
                // O contrato atual retorna 400 e preserva os dados das duas bibliotecas.
                assertEquals("PENDENTE", texto("select status from reservas where id = ?", c.reservaExterna().getId()));
                assertEquals("ATIVO",
                                texto("select status from emprestimos where id = ?", c.emprestimoExterno().getId()));
                verificarEstadosIniciais();
        }

        @Test
        void leitorSoPodeConsultarECancelarAsPropriasReservas() throws Exception {
                // Compara a visão do titular com a de outro leitor da mesma biblioteca.
                executar("GET", "/api/reservas/minhas", c.leitor(), "", false)
                                .andExpect(status().isOk()).andExpect(jsonPath("$.itens[0].id").value(c.reserva().getId()));
                executar("GET", "/api/reservas/minhas", c.outroLeitor(), "", false)
                                .andExpect(status().isOk()).andExpect(jsonPath("$.itens").isEmpty()).andExpect(jsonPath("$.totalItens").value(0));
                // Conhecer o ID da reserva não concede autorização para cancelá-la.
                executar("PATCH", "/api/reservas/" + c.reserva().getId() + "/cancelar", c.outroLeitor(), "", true)
                                .andExpect(status().isBadRequest());
                assertEquals("PENDENTE", texto("select status from reservas where id = ?", c.reserva().getId()));
                // O titular ainda pode cancelar e liberar sua própria obra.
                executar("PATCH", "/api/reservas/" + c.reserva().getId() + "/cancelar", c.leitor(), "", true)
                                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CANCELADA"));
                assertEquals("DISPONIVEL",
                                texto("select status from obras where id = ?", c.reserva().getObra().getId()));
        }

        @ParameterizedTest(name = "segunda decisão incompatível: {0}")
        @ValueSource(strings = { "aprovar", "rejeitar" })
        void reservaAprovadaNaoDeveReceberSegundaDecisaoNemNovaNotificacao(String acao) throws Exception {
                // Guarda a quantidade de avisos após a primeira aprovação válida.
                String base = "/api/admin/reservas/" + c.reserva().getId();
                executar("PATCH", base + "/aprovar", c.admin(), "", true).andExpect(status().isOk());
                int notificacoes = notificacoes(c.leitor());
                // Uma segunda decisão incompatível não deve alterar a reserva nem duplicar
                // avisos.
                executar("PATCH", base + "/" + acao, c.admin(), "", true).andExpect(status().isBadRequest());
                assertEquals("APROVADA", texto("select status from reservas where id = ?", c.reserva().getId()));
                assertEquals(notificacoes, notificacoes(c.leitor()));
                assertEquals("RESERVADO",
                                texto("select status from obras where id = ?", c.reserva().getObra().getId()));
        }

        @Test
        void devolucaoDeveRejeitarRenovacaoPendenteEPreservarHistoricoAuditavel() throws Exception {
                // Cria uma renovação pendente antes de devolver o empréstimo ativo.
                long id = c.emprestimo().getId();
                executar("POST", "/api/renovacoes/emprestimos/" + id, c.leitor(), "", true)
                                .andExpect(status().isCreated());
                executar("PATCH", "/api/emprestimos/" + id + "/devolver", c.bibliotecario(), "", true)
                                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("DEVOLVIDO"));
                // A devolução precisa encerrar a pendência e disponibilizar o exemplar.
                assertEquals("REJEITADA",
                                texto("select status from solicitacoes_renovacao where emprestimo_id = ?", id));
                assertEquals(HOJE, jdbc.queryForObject("select data_devolucao_real from emprestimos where id = ?",
                                LocalDate.class, id));
                assertEquals("DISPONIVEL", texto("select status from exemplares where id = ?",
                                c.emprestimo().getExemplar().getId()));
                int avisos = notificacoes(c.leitor());
                executar("PATCH", "/api/emprestimos/" + id + "/devolver", c.admin(), "", true)
                                .andExpect(status().isOk());
                assertEquals(avisos, notificacoes(c.leitor()));
                // O histórico de renovação impede apagar o empréstimo para esconder essa
                // interação.
                executar("DELETE", "/api/emprestimos/" + id, c.admin(), "", true).andExpect(status().isConflict());
                assertEquals(1, quantidade("select count(*) from emprestimos where id = ?", id));
        }

        @Test
        void retornoDoExemplarDevePermitirUmNovoEmprestimo() throws Exception {
                // Devolve a obra e tenta emprestá-la a outra pessoa.
                long id = c.emprestimo().getId();
                executar("PATCH", "/api/emprestimos/" + id + "/devolver", c.admin(), "", true)
                                .andExpect(status().isOk());
                String corpo = "{\"obraId\":" + c.emprestimo().getObra().getId() + ",\"usuarioId\":"
                                + c.outroLeitor().getId() + "," + datas().substring(1);
                executar("POST", "/api/emprestimos", c.admin(), corpo, true)
                                .andExpect(status().isCreated()).andExpect(jsonPath("$.status").value("EMPRESTADO"));
                // O empréstimo anterior fica devolvido e apenas o novo permanece ativo.
                assertEquals(1, quantidade("select count(*) from emprestimos where obra_id = ? and status = 'ATIVO'",
                                c.emprestimo().getObra().getId()));
                assertEquals("DEVOLVIDO", texto("select status from emprestimos where id = ?", id));
        }

        @Test
        void suspensaoLocalDeveRecusarReservaERenovacaoSemImpedirDevolucao() throws Exception {
                // Suspende somente o vínculo local, mantendo a conta global existente.
                jdbc.update("update usuario_biblioteca set ativo = false where biblioteca_id = ? and usuario_id = ?",
                                c.biblioteca().getId(), c.leitor().getId());
                executar("POST", "/api/reservas", c.leitor(), "{\"obraId\":" + c.livre().getId() + "}", true)
                                .andExpect(status().isForbidden())
                                .andExpect(jsonPath("$.codigo").value("ACESSO_BIBLIOTECA_NEGADO"));
                executar("POST", "/api/renovacoes/emprestimos/" + c.emprestimo().getId(), c.leitor(), "", true)
                                .andExpect(status().isForbidden());
                // Nenhuma solicitação recusada pode deixar registros parciais.
                assertEquals(0, quantidade("select count(*) from reservas where obra_id = ?", c.livre().getId()));
                assertEquals(0, quantidade("select count(*) from solicitacoes_renovacao where emprestimo_id = ?",
                                c.emprestimo().getId()));
                // A suspensão não deve impedir a equipe de receber a obra já emprestada.
                executar("PATCH", "/api/emprestimos/" + c.emprestimo().getId() + "/devolver", c.admin(), "", true)
                                .andExpect(status().isOk());
        }

        @ParameterizedTest(name = "corpo administrativo inválido: {index}")
        @ValueSource(strings = { "null", "{}", "{\"obraId\":-1,\"usuarioId\":-1}", "{\"obraId\":\"texto\"}", "{" })
        void entradaInvalidaDeveRetornar400SemPersistenciaParcial(String corpo) throws Exception {
                // Varia corpo ausente, JSON quebrado e valores incompatíveis com o contrato.
                executar("POST", "/api/admin/reservas", c.admin(), corpo, true).andExpect(status().isBadRequest());
                verificarEstadosIniciais();
                assertEquals(1, quantidade("select count(*) from reservas where biblioteca_id = ?",
                                c.biblioteca().getId()));
                assertEquals(0, notificacoes(c.leitor()));
        }

        @Test
        void consultasDevemRespeitarBibliotecaTitularEFilasDeRetirada() throws Exception {
                // A equipe vê a circulação local; cada leitor vê somente seus empréstimos.
                executar("GET", "/api/emprestimos", c.admin(), "", false)
                                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1))
                                .andExpect(jsonPath("$[0].id").value(c.emprestimo().getId()));
                executar("GET", "/api/emprestimos/opcoes", c.bibliotecario(), "", false)
                                .andExpect(status().isOk()).andExpect(jsonPath("$.obras.length()").value(1))
                                .andExpect(jsonPath("$.obras[0].id").value(c.livre().getId()));
                executar("GET", "/api/emprestimos/me", c.leitor(), "", false)
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$[0].id").value(c.emprestimo().getId()));
                executar("GET", "/api/emprestimos/me", c.outroLeitor(), "", false)
                                .andExpect(status().isOk()).andExpect(jsonPath("$").isEmpty());
                // Somente uma reserva aprovada pode entrar na fila de retirada.
                executar("PATCH", "/api/admin/reservas/" + c.reserva().getId() + "/aprovar", c.admin(), "", true)
                                .andExpect(status().isOk());
                executar("GET", "/api/emprestimos/reservas-aprovadas", c.bibliotecario(), "", false)
                                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1))
                                .andExpect(jsonPath("$[0].id").value(c.reserva().getId()));
        }

        @Test
        void falhaNaLiberacaoDeveReverterDevolucaoRenovacaoENotificacao() throws Exception {
                long id = c.emprestimo().getId();
                executar("POST", "/api/renovacoes/emprestimos/" + id, c.leitor(), "", true)
                                .andExpect(status().isCreated());
                int avisos = notificacoes(c.leitor());
                // Inconsistência exclusiva da fixture: a liberação falhará depois de rejeitar a
                // renovação.
                jdbc.update("update exemplares set status = 'DISPONIVEL' where id = ?",
                                c.emprestimo().getExemplar().getId());
                executar("PATCH", "/api/emprestimos/" + id + "/devolver", c.admin(), "", true)
                                .andExpect(status().isInternalServerError())
                                .andExpect(jsonPath("$.codigo").value("FALHA_INTERNA"));
                // Mesmo após o erro, todos os efeitos da transação devem ter sido revertidos.
                assertEquals("ATIVO", texto("select status from emprestimos where id = ?", id));
                assertNull(jdbc.queryForObject("select data_devolucao_real from emprestimos where id = ?",
                                LocalDate.class, id));
                assertEquals("PENDENTE",
                                texto("select status from solicitacoes_renovacao where emprestimo_id = ?", id));
                assertEquals(avisos, notificacoes(c.leitor()));
        }

        @Test
        void cargoAdministrativoNaoDeveSerTransferidoParaOutraBibliotecaNoHttpReal() throws Exception {
                // Faz login como administrador local e entra em outra biblioteca pelo servidor.
                var admin = entrarPeloServidor(c.admin());
                var outra = c.reservaExterna().getBiblioteca();
                assertEquals(302,
                                enviar(admin, "POST", "/bibliotecas/" + outra.getSlug() + "/acessar", "").statusCode());
                // A nova instituição deve atribuir LEITOR, sem herdar o cargo da anterior.
                assertEquals("LEITOR", jdbc.queryForObject(
                                "select perfil from usuario_biblioteca where biblioteca_id = ? and usuario_id = ?",
                                String.class, outra.getId(), c.admin().getId()));
                assertEquals(403, enviar(admin, "PATCH",
                                "/api/admin/reservas/" + c.reservaExterna().getId() + "/aprovar", "").statusCode());
                assertEquals("PENDENTE", texto("select status from reservas where id = ?", c.reservaExterna().getId()));
        }

        private ResultActions executar(String metodo, String rota, Usuario usuario, String corpo, boolean csrf)
                        throws Exception {
                // Atalho MockMvc para casos dirigidos; não simula os serviços nem os
                // repositórios.
                PerfilUsuario perfil = usuario.getId().equals(c.admin().getId()) ? PerfilUsuario.ADMINISTRADOR
                                : usuario.getId().equals(c.bibliotecario().getId()) ? PerfilUsuario.BIBLIOTECARIO
                                                : PerfilUsuario.LEITOR;
                var contexto = SecurityContextHolder.createEmptyContext();
                contexto.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(usuario.getEmail(), null,
                                List.of(new SimpleGrantedAuthority("ROLE_" + perfil.name()))));
                var sessao = new MockHttpSession();
                sessao.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, contexto);
                contextoBiblioteca.selecionar(sessao, c.biblioteca().getSlug());
                var pedido = request(HttpMethod.valueOf(metodo), rota).session(sessao)
                                .contentType(MediaType.APPLICATION_JSON).content(corpo);
                if (csrf) {
                        // Obtém o token produzido pelo filtro real, sem desativar a proteção.
                        var inicio = mvc.perform(get("/portal").session(sessao)).andExpect(status().isOk()).andReturn();
                        var token = (CsrfToken) inicio.getRequest().getAttribute("_csrf");
                        assertNotNull(token);
                        pedido.header(token.getHeaderName(), token.getToken());
                }
                return mvc.perform(pedido);
        }

        private HttpClient entrarPeloServidor(Usuario usuario) throws Exception {
                // Cada cliente guarda seus cookies e deixa os redirecionamentos visíveis ao
                // teste.
                var cliente = HttpClient.newBuilder().cookieHandler(new CookieManager(null, CookiePolicy.ACCEPT_ALL))
                                .connectTimeout(Duration.ofSeconds(5)).followRedirects(HttpClient.Redirect.NEVER)
                                .build();
                String token = token(cliente, "/login");
                String formulario = "username=" + URLEncoder.encode(usuario.getEmail(), StandardCharsets.UTF_8)
                                + "&password=" + URLEncoder.encode(SENHA, StandardCharsets.UTF_8)
                                + "&_csrf=" + URLEncoder.encode(token, StandardCharsets.UTF_8);
                var login = cliente.send(HttpRequest.newBuilder(endereco("/login")).timeout(Duration.ofSeconds(10))
                                .header("Content-Type", "application/x-www-form-urlencoded")
                                .POST(HttpRequest.BodyPublishers.ofString(formulario)).build(),
                                HttpResponse.BodyHandlers.ofString());
                assertEquals(302, login.statusCode(), login.body());
                assertFalse(login.headers().firstValue("location").orElse("").contains("error"));
                // O login global é seguido da seleção institucional, como na navegação da
                // pessoa.
                var entrada = enviar(cliente, "POST", "/bibliotecas/" + c.biblioteca().getSlug() + "/acessar", "");
                assertEquals(302, entrada.statusCode(), entrada.body());
                return cliente;
        }

        private HttpResponse<String> enviar(HttpClient cliente, String metodo, String rota, String corpo)
                        throws Exception {
                // Mantém os cookies e usa o CSRF atual da sessão em cada requisição real.
                String csrf = token(cliente, "/portal");
                return cliente.send(HttpRequest.newBuilder(endereco(rota)).timeout(Duration.ofSeconds(10))
                                .header("Content-Type", "application/json").header("X-CSRF-TOKEN", csrf)
                                .method(metodo, HttpRequest.BodyPublishers.ofString(corpo)).build(),
                                HttpResponse.BodyHandlers.ofString());
        }

        private String token(HttpClient cliente, String rota) throws Exception {
                // Lê o token do HTML servido pela aplicação, sem inventar um valor no teste.
                var pagina = cliente.send(
                                HttpRequest.newBuilder(endereco(rota)).timeout(Duration.ofSeconds(10)).GET().build(),
                                HttpResponse.BodyHandlers.ofString());
                assertEquals(200, pagina.statusCode(), pagina.body());
                var token = Pattern.compile("<meta\\s+name=\"_csrf\"\\s+content=\"([^\"]+)\"").matcher(pagina.body());
                assertTrue(token.find(), "Página deve fornecer CSRF para o cliente HTTP real.");
                return token.group(1);
        }

        private URI endereco(String rota) {
                return URI.create("http://127.0.0.1:" + porta + rota);
        }

        private long numero(String json, String caminho) {
                return ((Number) JsonPath.read(json, caminho)).longValue();
        }

        private String datas() {
                return "{\"dataEmprestimo\":\"" + HOJE + "\",\"dataDevolucaoPrevista\":\"" + HOJE.plusDays(7) + "\"}";
        }

        private String texto(String sql, Object id) {
                return jdbc.queryForObject(sql, String.class, id);
        }

        private int quantidade(String sql, Object id) {
                return Objects.requireNonNull(jdbc.queryForObject(sql, Integer.class, id));
        }

        private int notificacoes(Usuario usuario) {
                return quantidade("select count(*) from notificacoes where usuario_id = ?", usuario.getId());
        }

        private void verificarEstadosIniciais() {
                // Confere no banco que uma operação recusada não deixou alterações parciais.
                assertEquals("PENDENTE", texto("select status from reservas where id = ?", c.reserva().getId()));
                assertEquals("ATIVO", texto("select status from emprestimos where id = ?", c.emprestimo().getId()));
                assertEquals("RESERVADO",
                                texto("select status from obras where id = ?", c.reserva().getObra().getId()));
                assertEquals("EMPRESTADO", texto("select status from exemplares where id = ?",
                                c.emprestimo().getExemplar().getId()));
        }

        private String rota(String acao, Long reserva, Long emprestimo) {
                return switch (acao) {
                        case "listar", "criar" -> "/api/admin/reservas";
                        case "emprestar" -> "/api/emprestimos";
                        case "atender" -> "/api/emprestimos/reservas/" + reserva + "/atender";
                        case "devolver" -> "/api/emprestimos/" + emprestimo + "/devolver";
                        case "excluir" -> "/api/emprestimos/" + emprestimo;
                        default -> "/api/admin/reservas/" + reserva + "/" + acao;
                };
        }

        private Biblioteca biblioteca() {
                // O slug único impede que um caso reaproveite dados de outro.
                var biblioteca = new Biblioteca("Biblioteca HTTP", "http-" + UUID.randomUUID());
                biblioteca.publicar();
                entidades.persist(biblioteca);
                return biblioteca;
        }

        private Usuario usuario(Biblioteca biblioteca, PerfilUsuario perfil) {
                // A conta global é sempre LEITOR; o cargo pertence apenas ao vínculo local.
                var usuario = new Usuario();
                usuario.setNomeUsuario("Pessoa " + perfil + " " + UUID.randomUUID());
                usuario.setEmail(UUID.randomUUID() + "@biblioteca.test");
                usuario.setSenha(senhaCodificada);
                usuario.setPerfil(PerfilUsuario.LEITOR);
                entidades.persist(usuario);
                entidades.persist(new VinculoUsuarioBiblioteca(usuario, biblioteca, perfil));
                return usuario;
        }

        private Obra obra(Biblioteca biblioteca, StatusObra estado) {
                // Cria também o registro e o exemplar compatíveis com a obra legada.
                var obra = new Obra();
                obra.setTitulo("Obra HTTP " + UUID.randomUUID());
                obra.associarBiblioteca(biblioteca);
                obra.setStatus(estado);
                entidades.persist(obra);
                acervo.criarPara(obra);
                return obra;
        }

        private Reserva reserva(Biblioteca biblioteca, Usuario usuario) {
                // Prepara uma reserva real pendente para os cenários de decisão e cancelamento.
                var obra = obra(biblioteca, StatusObra.RESERVADO);
                var registro = registros.findByObraLegadaIdAndBibliotecaId(obra.getId(), biblioteca.getId())
                                .orElseThrow();
                var reserva = Reserva.builder().obra(obra).registroAcervo(registro).usuario(usuario)
                                .criadoEm(LocalDateTime.ofInstant(INSTANTE.minusSeconds(60), ZoneOffset.UTC)).build();
                entidades.persist(reserva);
                return reserva;
        }

        private Emprestimo emprestimo(Biblioteca biblioteca, Usuario usuario) {
                // Mantém obra, registro, exemplar e empréstimo associados à mesma instituição.
                var obra = obra(biblioteca, StatusObra.EMPRESTADO);
                var registro = registros.findByObraLegadaIdAndBibliotecaId(obra.getId(), biblioteca.getId())
                                .orElseThrow();
                var exemplar = exemplares.findFirstByRegistroAcervoIdAndBibliotecaIdOrderByIdAsc(registro.getId(),
                                biblioteca.getId()).orElseThrow();
                var emprestimo = new Emprestimo();
                emprestimo.vincularAoAcervo(obra, registro, exemplar);
                emprestimo.setUsuario(usuario);
                emprestimo.setDataEmprestimo(HOJE.minusDays(1));
                emprestimo.setDataDevolucaoPrevista(HOJE.plusDays(7));
                entidades.persist(emprestimo);
                return emprestimo;
        }

        private record Cenario(Biblioteca biblioteca, Usuario admin, Usuario bibliotecario, Usuario leitor,
                        Usuario outroLeitor, Obra livre, Reserva reserva, Emprestimo emprestimo,
                        Reserva reservaExterna, Emprestimo emprestimoExterno) {
        }

        @TestConfiguration(proxyBeanMethods = false)
        static class RelogioTeste {
                @Bean
                @Primary
                Clock relogioCirculacao() {
                        return Clock.fixed(INSTANTE, ZoneOffset.UTC);
                }
        }
}
