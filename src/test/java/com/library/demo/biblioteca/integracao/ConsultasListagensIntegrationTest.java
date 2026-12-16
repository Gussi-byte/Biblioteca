package com.library.demo.biblioteca.integracao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import com.library.demo.suporte.BancoPostgresTeste;

import com.library.demo.acervo.compatibilidade.Obra;
import com.library.demo.acervo.compatibilidade.SincronizadorAcervoLegado;
import com.library.demo.acervo.compatibilidade.StatusObra;
import com.library.demo.acervo.dominio.SituacaoRegistroAcervo;
import com.library.demo.acervo.persistencia.ExemplarRepository;
import com.library.demo.acervo.persistencia.RegistroAcervoRepository;
import com.library.demo.biblioteca.aplicacao.PortalBibliotecasService;
import com.library.demo.biblioteca.aplicacao.ServicoBibliotecaAtual;
import com.library.demo.biblioteca.web.sessao.ContextoBibliotecaSessao;
import com.library.demo.biblioteca.dominio.Biblioteca;
import com.library.demo.catalogo.dominio.Autor;
import com.library.demo.emprestimo.aplicacao.EmprestimoService;
import com.library.demo.emprestimo.persistencia.EmprestimoRepository;
import com.library.demo.reserva.persistencia.ReservaRepository;
import com.library.demo.emprestimo.dominio.Emprestimo;
import com.library.demo.emprestimo.dominio.SolicitacaoRenovacao;
import com.library.demo.emprestimo.dominio.StatusEmprestimo;
import com.library.demo.reserva.dominio.Reserva;
import com.library.demo.usuario.dominio.Usuario;
import com.library.demo.suporte.ContadorConsultasSql;

/** Mede SQL real com contexto de persistência limpo, sem caches de fixtures. */
@SpringBootTest(properties = {
                "spring.config.import=",
                "spring.datasource.url=jdbc:h2:mem:consultas_listagens;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
                "spring.datasource.driver-class-name=org.h2.Driver",
                "spring.datasource.username=sa",
                "spring.datasource.password=",
                "spring.jpa.hibernate.ddl-auto=validate",
                "spring.jpa.show-sql=false",
                "spring.jpa.properties.hibernate.query.fail_on_pagination_over_collection_fetch=true",
                "spring.jpa.properties.hibernate.session_factory.statement_inspector="
                                + "com.library.demo.suporte.ContadorConsultasSql",
                "logging.level.root=WARN",
                "spring.main.banner-mode=off",
                "debug=false",
                "biblioteca.reserva.verificacao-expiracao-ms=3600000",
                "biblioteca.notificacao.verificacao-lembretes-ms=3600000",
                "spring.security.oauth2.client.registration.google.client-id=test-client-id",
                "spring.security.oauth2.client.registration.google.client-secret=test-client-secret"
})
@Transactional
@DirtiesContext
class ConsultasListagensIntegrationTest {

        @Autowired
        private EntityManager entidades;
        @Autowired
        private SincronizadorAcervoLegado acervoLegado;
        @Autowired
        private RegistroAcervoRepository registros;
        @Autowired
        private ExemplarRepository exemplares;
        @Autowired
        private PortalBibliotecasService portal;
        @Autowired
        private EmprestimoRepository repositorioEmprestimos;
        @Autowired
        private ReservaRepository repositorioReservas;

        @DynamicPropertySource
        static void configurarPostgresDescartavel(DynamicPropertyRegistry registro) {
                BancoPostgresTeste.configurarSeInformado(registro);
        }
        @Autowired
        private ServicoBibliotecaAtual bibliotecaAtual;
        @Autowired
        private EmprestimoService emprestimos;
        @Autowired
        private Clock clock;
        @Autowired
        private ContextoBibliotecaSessao contexto;

        @BeforeEach
        void selecionarBibliotecaExclusivaDoCaso() {
                // Outras suítes podem manter dados no PostgreSQL: cada caso usa sua própria unidade.
                Biblioteca unidade = criarBiblioteca("Unidade do caso", true);
                var requisicao = new MockHttpServletRequest();
                RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(requisicao));
                contexto.selecionar(requisicao.getSession(), unidade.getSlug());
        }

        @AfterEach
        void limparContextoDaRequisicao() {
                RequestContextHolder.resetRequestAttributes();
        }

        @ParameterizedTest
        @ValueSource(ints = { 5, 125 })
        void galeriaDeveUsarTresConsultasMesmoComMaisBibliotecas(int adicionais) {
                Biblioteca publica = criarBiblioteca("Publica", true);
                criarObra(publica, StatusObra.DISPONIVEL);
                criarObra(publica, StatusObra.DISPONIVEL);
                Obra rascunho = criarObra(publica, StatusObra.DISPONIVEL);
                registros.findByObraLegadaIdAndBibliotecaId(rascunho.getId(), publica.getId())
                                .orElseThrow().alterarSituacao(SituacaoRegistroAcervo.RASCUNHO);
                Biblioteca privada = criarBiblioteca("Privada", false);
                criarObra(privada, StatusObra.DISPONIVEL);
                Biblioteca inativa = criarBiblioteca("Inativa", true);
                criarObra(inativa, StatusObra.DISPONIVEL);
                inativa.desativar();

                var menor = medir(portal::listarPublicas);

                List<String> semAcervo = new ArrayList<>();
                for (int i = 0; i < adicionais; i++)
                        semAcervo.add(criarBiblioteca("Vazia " + i, true).getSlug());
                var maior = medir(portal::listarPublicas);

                assertEquals(menor.resultado().size() + adicionais, maior.resultado().size());
                assertEquals(2L, maior.resultado().stream().filter(item -> item.slug().equals(publica.getSlug()))
                                .findFirst().orElseThrow().quantidadeObras());
                assertTrue(maior.resultado().stream().filter(item -> semAcervo.contains(item.slug()))
                                .allMatch(item -> item.quantidadeObras() == 0));
                assertTrue(maior.resultado().stream().noneMatch(item -> item.slug().equals(privada.getSlug())
                                || item.slug().equals(inativa.getSlug())));
                var nomes = maior.resultado().stream().map(item -> item.nome()).toList();
                assertEquals(nomes.stream().sorted().toList(), nomes);
                System.out.printf("SQL_GALERIA bibliotecas=%d/%d consultas=%d/%d%n",
                                menor.resultado().size(), maior.resultado().size(), menor.consultas(),
                                maior.consultas());
                // Instituições/horários, presença de imagem e totais do acervo: sem consulta por card.
                assertEquals(3, menor.consultas());
                assertEquals(menor.consultas(), maior.consultas());
        }

        @ParameterizedTest
        @ValueSource(ints = { 5, 125 })
        void filaAdministrativaNaoDeveConsultarRelacoesPorEmprestimo(int adicionais) {
                Biblioteca biblioteca = bibliotecaAtual.obter();
                Emprestimo primeiro = criarEmprestimo(biblioteca, true);
                entidades.persist(new SolicitacaoRenovacao(primeiro, LocalDateTime.now(clock)));
                Long primeiroId = primeiro.getId();
                Long reservaId = primeiro.getReservaOrigem().getId();
                var menor = medir(emprestimos::listar);

                for (int i = 0; i < adicionais; i++)
                        criarEmprestimo(biblioteca, false);
                Emprestimo devolvido = criarEmprestimo(biblioteca, false);
                devolvido.setStatus(StatusEmprestimo.DEVOLVIDO);
                devolvido.setDataDevolucaoReal(LocalDate.now(clock).withDayOfMonth(1));
                Emprestimo antigo = criarEmprestimo(biblioteca, false);
                antigo.setStatus(StatusEmprestimo.DEVOLVIDO);
                antigo.setDataDevolucaoReal(LocalDate.now(clock).withDayOfMonth(1).minusDays(1));
                Emprestimo outraBiblioteca = criarEmprestimo(criarBiblioteca("Outra", true), false);
                var maior = medir(emprestimos::listar);

                assertEquals(1, menor.resultado().size());
                assertEquals(adicionais + 2, maior.resultado().size());
                assertEquals(adicionais + 2, maior.resultado().stream().map(item -> item.get("id")).distinct().count());
                var ids = maior.resultado().stream().map(item -> (Long) item.get("id")).toList();
                assertEquals(ids.stream().sorted(Comparator.reverseOrder()).toList(), ids);
                assertTrue(maior.resultado().stream().noneMatch(item -> item.get("id").equals(antigo.getId())
                                || item.get("id").equals(outraBiblioteca.getId())));
                Map<String, Object> item = maior.resultado().stream()
                                .filter(linha -> linha.get("id").equals(primeiroId)).findFirst().orElseThrow();
                assertFalse((boolean) item.get("podeExcluir"));
                assertTrue(item.containsKey("restricaoExclusao"));
                assertEquals(reservaId, item.get("reservaId"));
                assertEquals(primeiro.getExemplar().getId(), item.get("exemplarId"));
                assertEquals(primeiro.getExemplar().getCodigoTombo(), item.get("codigoTombo"));
                Map<?, ?> obra = (Map<?, ?>) item.get("obra");
                Map<?, ?> usuario = (Map<?, ?>) item.get("usuario");
                assertEquals(primeiro.getObra().getTitulo(), obra.get("titulo"));
                assertTrue(primeiro.getObra().getAutores().stream()
                                .anyMatch(autor -> autor.getNome().equals(obra.get("autor"))));
                assertEquals(primeiro.getUsuario().getId(), usuario.get("id"));
                assertEquals(primeiro.getUsuario().getEmail(), usuario.get("email"));
                System.out.printf("SQL_EMPRESTIMOS registros=%d/%d consultas=%d/%d%n",
                                menor.resultado().size(), maior.resultado().size(), menor.consultas(),
                                maior.consultas());
                assertEquals(3, menor.consultas());
                assertEquals(menor.consultas(), maior.consultas());
        }


        @ParameterizedTest
        @ValueSource(ints = { 5, 125 })
        @SuppressWarnings("unchecked")
        void opcoesDeEmprestimoDevemFiltrarNoBancoSemConsultaPorAutor(int adicionais) {
                // Cria autores distintos, uma obra indisponível e outra de uma biblioteca alheia.
                Biblioteca biblioteca = bibliotecaAtual.obter();
                Obra primeira = criarObra(biblioteca, StatusObra.DISPONIVEL);
                Long primeiraId = primeira.getId();
                criarObra(biblioteca, StatusObra.EMPRESTADO);
                criarObra(criarBiblioteca("Outra unidade", true), StatusObra.DISPONIVEL);

                var menor = medir(emprestimos::opcoes);
                var obrasMenor = (List<Map<String, Object>>) menor.resultado().get("obras");
                assertEquals(List.of(primeiraId), obrasMenor.stream().map(item -> item.get("id")).toList());

                // Inclui mais obras e uma sem autor; o custo SQL deve ficar estável sem perder opções.
                for (int indice = 0; indice < adicionais; indice++) {
                        Obra adicional = criarObra(biblioteca, StatusObra.DISPONIVEL);
                        if (indice == 0) adicional.setAutores(new ArrayList<>());
                }
                var maior = medir(emprestimos::opcoes);
                var obrasMaior = (List<Map<String, Object>>) maior.resultado().get("obras");
                assertEquals(adicionais + 1, obrasMaior.size());
                assertEquals(adicionais + 1L, obrasMaior.stream().map(item -> item.get("id")).distinct().count());
                assertTrue(obrasMaior.stream().allMatch(item -> item.get("autor") instanceof String autor
                                && (autor.startsWith("Primeiro ") || autor.startsWith("Segundo ")
                                                || autor.equals("Autor não informado"))));
                assertEquals(1L, obrasMaior.stream()
                                .filter(item -> "Autor não informado".equals(item.get("autor"))).count());
                assertEquals(menor.resultado().get("usuarios"), maior.resultado().get("usuarios"));
                System.out.printf("SQL_OPCOES obras=%d/%d consultas=%d/%d%n",
                                obrasMenor.size(), obrasMaior.size(), menor.consultas(), maior.consultas());
                assertEquals(menor.consultas(), maior.consultas(),
                                "Adicionar obras não deve criar uma consulta de autores por item.");
        }


        @ParameterizedTest(name = "Histórico de reservas: {0}")
        @ValueSource(booleans = { false, true })
        void historicosDevemAplicarLimiteNoBancoEPreservarIsolamento(boolean consultarReservas) {
                // Mais de vinte registros e dois autores por obra reproduzem o fetch de coleção paginado.
                Biblioteca biblioteca = bibliotecaAtual.obter();
                Emprestimo primeiro = criarEmprestimo(biblioteca, false);
                Usuario usuario = primeiro.getUsuario();
                List<Long> ids = new ArrayList<>();
                for (int indice = 0; indice < 25; indice++) {
                        Emprestimo emprestimo = indice == 0 ? primeiro : criarEmprestimo(biblioteca, false);
                        emprestimo.setUsuario(usuario);
                        emprestimo.setDataEmprestimo(LocalDate.of(2026, 1, 1).plusDays(indice));
                        if (consultarReservas) {
                                Reserva reserva = Reserva.builder().obra(emprestimo.getObra())
                                                .registroAcervo(emprestimo.getRegistroAcervo()).usuario(usuario)
                                                .criadoEm(LocalDateTime.of(2026, 1, 1, 12, 0).plusDays(indice)).build();
                                entidades.persist(reserva);
                                ids.add(reserva.getId());
                        } else {
                                ids.add(emprestimo.getId());
                        }
                }
                // Um registro do mesmo usuário em outra unidade nunca pode entrar no recorte.
                Emprestimo externo = criarEmprestimo(criarBiblioteca("Histórico externo", true), false);
                externo.setUsuario(usuario);
                if (consultarReservas) {
                        entidades.persist(Reserva.builder().obra(externo.getObra())
                                        .registroAcervo(externo.getRegistroAcervo()).usuario(usuario)
                                        .criadoEm(LocalDateTime.of(2026, 12, 1, 12, 0)).build());
                }
                Long usuarioId = usuario.getId();
                Long bibliotecaId = biblioteca.getId();
                entidades.flush();
                entidades.clear();

                try (var captura = ContadorConsultasSql.iniciar()) {
                        List<Long> encontrados;
                        if (consultarReservas) {
                                var itens = repositorioReservas
                                                .findTop20ByUsuarioIdAndBibliotecaIdOrderByCriadoEmDesc(usuarioId, bibliotecaId);
                                assertTrue(itens.stream().allMatch(item -> item.getObra().getTitulo() != null));
                                encontrados = itens.stream().map(item -> item.getId()).toList();
                        } else {
                                var itens = repositorioEmprestimos
                                                .findTop20DistinctByUsuarioIdAndBibliotecaIdOrderByDataEmprestimoDescIdDesc(
                                                                usuarioId, bibliotecaId);
                                assertTrue(itens.stream().allMatch(item -> item.getObra().getTitulo() != null));
                                encontrados = itens.stream().map(item -> item.getId()).toList();
                        }
                        List<Long> esperados = ids.reversed().stream().limit(20).toList();
                        assertEquals(esperados, encontrados);
                        assertEquals(1, captura.consultas().size(), "O título da obra não deve gerar N+1.");
                        assertTrue(captura.consultas().getFirst().toLowerCase(java.util.Locale.ROOT)
                                        .matches("(?s).*(fetch first|fetch next|limit).*"),
                                        "O limite deve constar no SQL, não apenas no resultado em memória.");
                        System.out.printf("SQL_HISTORICO tipo=%s total=25 retornados=%d consultas=%d limiteSql=true%n",
                                        consultarReservas ? "reservas" : "emprestimos",
                                        encontrados.size(), captura.consultas().size());
                }
        }

        private <T> Medicao<T> medir(Supplier<T> consulta) {
                entidades.flush();
                entidades.clear();
                try (var captura = ContadorConsultasSql.iniciar()) {
                        long inicio = System.nanoTime();
                        T resultado = consulta.get();
                        System.out.printf("ESCALA_LISTAGEM resultadoTipo=%s consultas=%d duracaoMs=%.3f%n",
                                        resultado instanceof java.util.Collection<?> itens ? "lista-" + itens.size() : "opcoes",
                                        captura.consultas().size(), (System.nanoTime() - inicio) / 1_000_000.0);
                        return new Medicao<>(resultado, captura.consultas().size());
                }
        }

        private Biblioteca criarBiblioteca(String nome, boolean publica) {
                Biblioteca biblioteca = new Biblioteca(nome, "consulta-" + UUID.randomUUID());
                if (publica)
                        biblioteca.publicar();
                entidades.persist(biblioteca);
                return biblioteca;
        }

        private Obra criarObra(Biblioteca biblioteca, StatusObra status) {
                Obra obra = new Obra();
                obra.associarBiblioteca(biblioteca);
                obra.setTitulo("Obra " + UUID.randomUUID());
                obra.setStatus(status);
                Autor primeiro = new Autor("Primeiro " + UUID.randomUUID());
                Autor segundo = new Autor("Segundo " + UUID.randomUUID());
                entidades.persist(primeiro);
                entidades.persist(segundo);
                obra.setAutores(new ArrayList<>(List.of(primeiro, segundo)));
                entidades.persist(obra);
                acervoLegado.criarPara(obra);
                return obra;
        }

        private Emprestimo criarEmprestimo(Biblioteca biblioteca, boolean comReserva) {
                Obra obra = criarObra(biblioteca, StatusObra.EMPRESTADO);
                var registro = registros.findByObraLegadaIdAndBibliotecaId(obra.getId(), biblioteca.getId())
                                .orElseThrow();
                var exemplar = exemplares.findFirstByRegistroAcervoIdAndBibliotecaIdOrderByIdAsc(
                                registro.getId(), biblioteca.getId()).orElseThrow();
                Usuario usuario = new Usuario();
                usuario.setNomeUsuario("Leitor " + UUID.randomUUID());
                usuario.setEmail(UUID.randomUUID() + "@biblioteca.test");
                usuario.setSenha("somente-fixture-sem-autenticacao");
                entidades.persist(usuario);
                Emprestimo emprestimo = new Emprestimo();
                emprestimo.vincularAoAcervo(obra, registro, exemplar);
                emprestimo.setUsuario(usuario);
                emprestimo.setDataEmprestimo(LocalDate.now(clock));
                emprestimo.setDataDevolucaoPrevista(LocalDate.now(clock).plusDays(7));
                if (comReserva) {
                        LocalDateTime agora = LocalDateTime.now(clock);
                        Reserva reserva = Reserva.builder().obra(obra).registroAcervo(registro).usuario(usuario)
                                        .criadoEm(agora.minusDays(2)).build();
                        reserva.aprovar(agora.minusDays(1), agora.plusDays(1));
                        reserva.marcarComoAtendida(agora);
                        entidades.persist(reserva);
                        emprestimo.vincularAReserva(reserva);
                }
                entidades.persist(emprestimo);
                return emprestimo;
        }

        private record Medicao<T>(T resultado, int consultas) {
        }

}
