package com.library.demo.biblioteca.integracao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.transaction.annotation.Transactional;

import com.library.demo.acervo.compatibilidade.Obra;
import com.library.demo.acervo.compatibilidade.ObraService;
import com.library.demo.acervo.dominio.Exemplar;
import com.library.demo.biblioteca.aplicacao.ServicoVinculoBiblioteca;
import com.library.demo.emprestimo.dominio.Emprestimo;
import com.library.demo.emprestimo.dominio.StatusEmprestimo;
import com.library.demo.emprestimo.persistencia.EmprestimoRepository;
import com.library.demo.suporte.ContextoAplicacaoHttp;
import com.library.demo.usuario.dominio.PerfilUsuario;
import com.library.demo.usuario.dominio.Usuario;
import com.library.demo.usuario.persistencia.UsuarioRepository;

/** Confere vínculo institucional, histórico e recusas da circulação. */
class VinculosCirculacaoHttpTest extends ContextoAplicacaoHttp {

        @Autowired
        private UsuarioRepository usuarios;

        @Autowired
        private ServicoVinculoBiblioteca vinculos;

        @Autowired
        private PasswordEncoder codificadorSenha;

        @Autowired
        private ObraService obras;

        @Autowired
        private JdbcTemplate jdbc;

        @Autowired
        private EmprestimoRepository emprestimos;

        @PersistenceContext
        private EntityManager entityManager;

        @Test
        @Transactional
        void cadastroCentralEEntradaPublicaDevemManterPerfilLeitor() throws Exception {
                MockHttpSession sessao = new MockHttpSession();
                var paginaCadastro = mvc.perform(get("/cadastro").session(sessao))
                                .andExpect(status().isOk()).andReturn();
                var csrfCadastro = (CsrfToken) paginaCadastro.getRequest().getAttribute("_csrf");
                assertNotNull(csrfCadastro);
                mvc.perform(post("/api/usuarios").session(sessao)
                                .header(csrfCadastro.getHeaderName(), csrfCadastro.getToken())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                                {"nomeUsuario":"Leitor do Portal",
                                                 "email":"leitor-release@biblioteca.test",
                                                 "senha":"Senha-segura-2026", "perfil":"ADMINISTRADOR"}
                                                """))
                                .andExpect(status().isCreated())
                                .andExpect(jsonPath("$.perfil").value("LEITOR"));
                assertEquals(0, jdbc.queryForObject("""
                                select count(*) from usuario_biblioteca v join usuarios u on u.id = v.usuario_id
                                where u.email = 'leitor-release@biblioteca.test'
                                """, Integer.class));
                mvc.perform(post("/login").session(sessao)
                                .header(csrfCadastro.getHeaderName(), csrfCadastro.getToken())
                                .param("username", "leitor-release@biblioteca.test")
                                .param("password", "Senha-segura-2026"))
                                .andExpect(redirectedUrl("/portal"));
                assertEquals(0, jdbc.queryForObject("""
                                select count(*) from usuario_biblioteca v join usuarios u on u.id = v.usuario_id
                                where u.email = 'leitor-release@biblioteca.test'
                                """, Integer.class));
                var portal = mvc.perform(get("/portal").session(sessao))
                                .andExpect(status().isOk()).andReturn();
                var csrfPortal = (CsrfToken) portal.getRequest().getAttribute("_csrf");
                assertNotNull(csrfPortal);
                mvc.perform(post("/bibliotecas/biblioteca-municipal/acessar").session(sessao)
                                .header(csrfPortal.getHeaderName(), csrfPortal.getToken()))
                                .andExpect(redirectedUrl("/inicio"));
                var contexto = (org.springframework.security.core.context.SecurityContext) sessao
                                .getAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY);
                assertNotNull(contexto);
                assertEquals(List.of("ROLE_LEITOR"), contexto.getAuthentication().getAuthorities()
                                .stream().map(autoridade -> autoridade.getAuthority()).toList());
                assertEquals("LEITOR", jdbc.queryForObject("""
                                SELECT ub.perfil FROM usuario_biblioteca ub
                                JOIN usuarios u ON u.id = ub.usuario_id
                                JOIN bibliotecas b ON b.id = ub.biblioteca_id
                                WHERE u.email = ? AND b.slug = ?
                                """, String.class, "leitor-release@biblioteca.test", "biblioteca-municipal"));

                mvc.perform(post("/bibliotecas/sair").session(sessao))
                                .andExpect(status().isForbidden());
                var paginaSaida = mvc.perform(get("/portal").session(sessao)).andReturn();
                var csrfSaida = (CsrfToken) paginaSaida.getRequest().getAttribute("_csrf");
                mvc.perform(post("/bibliotecas/sair").session(sessao)
                                .header(csrfSaida.getHeaderName(), csrfSaida.getToken()))
                                .andExpect(redirectedUrl("/portal"));
                mvc.perform(get("/portal").session(sessao))
                                .andExpect(status().isOk())
                                .andExpect(content().string(org.hamcrest.Matchers
                                                .containsString("leitor-release@biblioteca.test")));
                var depoisDaSaida = (org.springframework.security.core.context.SecurityContext) sessao
                                .getAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY);
                assertTrue(depoisDaSaida.getAuthentication().isAuthenticated());
                assertEquals(List.of("ROLE_PORTAL"), depoisDaSaida.getAuthentication().getAuthorities()
                                .stream().map(autoridade -> autoridade.getAuthority()).toList());
                mvc.perform(get("/usuarios").session(sessao)).andExpect(status().isForbidden());
        }

        @Test
        @Transactional
        void removerVinculoDeveApagarHistoricoLocalEPreservarIdentidadeEOutraBiblioteca() throws Exception {
                Usuario administrador = criarContaDoPortal("Gestor da remoção", "gestor-remocao@portal.test",
                                PerfilUsuario.ADMINISTRADOR);
                vinculos.garantirVinculoAtual(administrador);
                Usuario leitor = criarContaDoPortal("Leitor da remoção", "leitor-remocao@portal.test",
                                PerfilUsuario.LEITOR);
                leitor.setFotoPerfilUrl("/uploads/perfis/foto-preservada.png");
                usuarios.saveAndFlush(leitor);
                vinculos.garantirVinculoAtual(leitor);
                Usuario somentePortal = criarContaDoPortal("Somente portal", "somente-portal@portal.test",
                                PerfilUsuario.LEITOR);
                jdbc.update("""
                                insert into bibliotecas (nome, slug, ativa, visibilidade, criado_em, atualizado_em)
                                values ('Outra unidade', 'outra-unidade-remocao', TRUE, 'PUBLICA', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
                                """);
                Long outraBiblioteca = jdbc.queryForObject(
                                "select id from bibliotecas where slug = 'outra-unidade-remocao'", Long.class);
                jdbc.update("""
                                insert into usuario_biblioteca (usuario_id, biblioteca_id, perfil, ativo, criado_em, atualizado_em)
                                values (?, ?, 'LEITOR', TRUE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
                                """,
                                leitor.getId(), outraBiblioteca);

                Obra obra = new Obra();
                obra.setTitulo("Histórico removível");
                obra = obras.salvarComRelacionamentos(obra, "Autor", "Teste", null);
                Exemplar exemplar = entityManager.createQuery(
                                "select e from Exemplar e where e.registroAcervo.obraLegada.id = :obraId",
                                Exemplar.class)
                                .setParameter("obraId", obra.getId()).getResultList().getFirst();
                var agora = java.time.LocalDateTime.now();
                var reserva = com.library.demo.reserva.dominio.Reserva.builder()
                                .usuario(leitor).obra(obra).registroAcervo(exemplar.getRegistroAcervo()).build();
                reserva.aprovar(agora, agora.plusDays(2));
                reserva.marcarComoAtendida(agora);
                entityManager.persist(reserva);
                Emprestimo emprestimo = new Emprestimo();
                emprestimo.vincularAoAcervo(obra, exemplar.getRegistroAcervo(), exemplar);
                emprestimo.setUsuario(leitor);
                emprestimo.vincularAReserva(reserva);
                emprestimo.setDataEmprestimo(LocalDate.now().minusDays(10));
                emprestimo.setDataDevolucaoPrevista(LocalDate.now());
                emprestimo.setDataDevolucaoReal(LocalDate.now());
                emprestimo.setStatus(StatusEmprestimo.DEVOLVIDO);
                emprestimos.saveAndFlush(emprestimo);
                var renovacao = new com.library.demo.emprestimo.dominio.SolicitacaoRenovacao(emprestimo,
                                agora.minusDays(5));
                renovacao.rejeitar("Teste encerrado", agora);
                entityManager.persist(renovacao);
                var alteracao = new com.library.demo.usuario.dominio.HistoricoGestaoUsuario(obra.getBiblioteca(),
                                leitor,
                                administrador, com.library.demo.usuario.dominio.TipoAlteracaoGestaoUsuario.STATUS,
                                "true", "false");
                entityManager.persist(alteracao);
                entityManager.flush();

                // Pendências e histórico da outra instituição não impedem a remoção local.
                Obra outraObra = new Obra();
                outraObra.setTitulo("Acervo da outra unidade");
                outraObra.associarBiblioteca(entityManager.find(
                                com.library.demo.biblioteca.dominio.Biblioteca.class, outraBiblioteca));
                entityManager.persist(outraObra);
                var outroRegistro = com.library.demo.acervo.dominio.RegistroAcervo.vincular(
                                outraObra, exemplar.getRegistroAcervo().getEdicao());
                entityManager.persist(outroRegistro);
                var outroExemplar = Exemplar.inicialDe(outroRegistro, "OUTRA-UNIDADE-REMOVER",
                                com.library.demo.acervo.compatibilidade.StatusObra.DISPONIVEL);
                entityManager.persist(outroExemplar);
                var reservaExterna = com.library.demo.reserva.dominio.Reserva.builder()
                                .usuario(leitor).obra(outraObra).registroAcervo(outroRegistro).build();
                entityManager.persist(reservaExterna);
                Emprestimo emprestimoExterno = new Emprestimo();
                emprestimoExterno.vincularAoAcervo(outraObra, outroRegistro, outroExemplar);
                emprestimoExterno.setUsuario(leitor);
                emprestimoExterno.setDataEmprestimo(LocalDate.now().minusDays(5));
                emprestimoExterno.setDataDevolucaoPrevista(LocalDate.now());
                // O empréstimo ativo é de outra biblioteca e deve ser preservado.
                emprestimos.saveAndFlush(emprestimoExterno);

                var sessao = sessaoComPapel(administrador.getEmail(), "ROLE_ADMINISTRADOR");
                mvc.perform(get("/api/gestao/usuarios").param("busca", "portal.test").session(sessao))
                                .andExpect(jsonPath("$.itens[?(@.email == 'somente-portal@portal.test')]")
                                                .doesNotExist())
                                .andExpect(jsonPath("$.itens[?(@.email == 'leitor-remocao@portal.test')]").exists());
                var pagina = mvc.perform(get("/usuarios").session(sessao)).andReturn();
                var csrf = (CsrfToken) pagina.getRequest().getAttribute("_csrf");
                mvc.perform(delete("/api/gestao/usuarios/{id}", leitor.getId()).session(sessao)
                                .header(csrf.getHeaderName(), csrf.getToken())).andExpect(status().isNoContent());
                entityManager.clear();
                assertTrue(usuarios.findById(somentePortal.getId()).isPresent());
                assertEquals("/uploads/perfis/foto-preservada.png",
                                usuarios.findById(leitor.getId()).orElseThrow().getFotoPerfilUrl());
                assertEquals(1, jdbc.queryForObject(
                                "select count(*) from usuario_biblioteca where usuario_id = ? and biblioteca_id = ?",
                                Integer.class, leitor.getId(), outraBiblioteca));
                assertTrue(emprestimos.findById(emprestimoExterno.getId()).isPresent());
                assertEquals(1, jdbc.queryForObject("select count(*) from reservas where id = ? and biblioteca_id = ?",
                                Integer.class, reservaExterna.getId(), outraBiblioteca));
                for (String tabela : List.of("emprestimos", "reservas", "historico_gestao_usuarios")) {
                        assertEquals(0, jdbc.queryForObject(
                                        "select count(*) from " + tabela
                                                        + " where usuario_id = ? and biblioteca_id = ?",
                                        Integer.class, leitor.getId(), obra.getBiblioteca().getId()));
                }
                assertEquals(0, jdbc.queryForObject(
                                "select count(*) from solicitacoes_renovacao where emprestimo_id = ?",
                                Integer.class, emprestimo.getId()));
                mvc.perform(get("/api/gestao/usuarios").session(sessao))
                                .andExpect(jsonPath("$.itens[?(@.email == 'leitor-remocao@portal.test')]")
                                                .doesNotExist());
        }

        @Test
        @Transactional
        void filaMensalDevePreservarHistoricoEIsolarBiblioteca() {
                Obra obra = new Obra();
                obra.setTitulo("Acervo da fila mensal");
                obra = obras.salvarComRelacionamentos(obra, "Autor", "Teste", null);
                Exemplar exemplar = entityManager.createQuery(
                                "select e from Exemplar e where e.registroAcervo.obraLegada.id = :obraId",
                                Exemplar.class).setParameter("obraId", obra.getId())
                                .getResultList().getFirst();
                Usuario usuario = new Usuario();
                usuario.setNomeUsuario("Leitor da fila mensal");
                usuario.setEmail("fila-mensal@biblioteca.test");
                usuario.setSenha("senha-codificada-para-teste");
                usuario.setPerfil(PerfilUsuario.LEITOR);
                usuario.setAtivo(true);
                usuario = usuarios.saveAndFlush(usuario);

                LocalDate janeiro = LocalDate.of(2027, 1, 1);
                List<Emprestimo> historico = new ArrayList<>();
                for (LocalDate data : List.of(janeiro.minusDays(1), janeiro,
                                janeiro.plusMonths(1).minusDays(1), janeiro.plusMonths(1))) {
                        Emprestimo registro = new Emprestimo();
                        registro.vincularAoAcervo(obra, exemplar.getRegistroAcervo(), exemplar);
                        registro.setUsuario(usuario);
                        registro.setDataEmprestimo(janeiro.minusMonths(2));
                        registro.setDataDevolucaoPrevista(janeiro);
                        registro.setStatus(StatusEmprestimo.DEVOLVIDO);
                        registro.setDataDevolucaoReal(data);
                        historico.add(emprestimos.save(registro));
                }
                Emprestimo ativo = new Emprestimo();
                ativo.vincularAoAcervo(obra, exemplar.getRegistroAcervo(), exemplar);
                ativo.setUsuario(usuario);
                ativo.setDataEmprestimo(janeiro.minusMonths(2));
                ativo.setDataDevolucaoPrevista(janeiro.minusDays(10));
                ativo = emprestimos.saveAndFlush(ativo);
                Long bibliotecaId = obra.getBiblioteca().getId();

                var fila = emprestimos.consultarFilaAdministrativa(
                                bibliotecaId, StatusEmprestimo.ATIVO, janeiro, janeiro.plusMonths(1));
                assertEquals(Set.of(ativo.getId(), historico.get(1).getId(),
                                historico.get(2).getId()),
                                fila.stream().map(emprestimo -> emprestimo.getId())
                                                .collect(java.util.stream.Collectors.toSet()));
                assertTrue(emprestimos.consultarFilaAdministrativa(
                                bibliotecaId + 1000, StatusEmprestimo.ATIVO,
                                janeiro, janeiro.plusMonths(1)).isEmpty());
                var fevereiro = emprestimos.consultarFilaAdministrativa(
                                bibliotecaId, StatusEmprestimo.ATIVO,
                                janeiro.plusMonths(1), janeiro.plusMonths(2));
                assertEquals(Set.of(ativo.getId(), historico.get(3).getId()),
                                fevereiro.stream().map(emprestimo -> emprestimo.getId())
                                                .collect(java.util.stream.Collectors.toSet()));
                assertEquals(5, emprestimos
                                .findDistinctByUsuarioIdAndBibliotecaIdOrderByDataEmprestimoDescIdDesc(
                                                usuario.getId(), bibliotecaId)
                                .size());
        }

        @Test
        void leitorNaoDeveRejeitarReservaAdministrativa() throws Exception {
                var contexto = SecurityContextHolder.createEmptyContext();
                contexto.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                                "leitor@biblioteca.test",
                                "senha",
                                List.of(new SimpleGrantedAuthority("ROLE_LEITOR"))));
                var sessao = new MockHttpSession();
                sessao.setAttribute(
                                HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY,
                                contexto);

                var carregamento = mvc.perform(get("/perfil").session(sessao))
                                .andExpect(status().isOk())
                                .andReturn();
                var csrf = (CsrfToken) carregamento.getRequest().getAttribute("_csrf");
                assertNotNull(csrf);

                mvc.perform(patch("/api/admin/reservas/{id}/rejeitar", 1L)
                                .session(sessao)
                                .header(csrf.getHeaderName(), csrf.getToken()))
                                .andExpect(status().isForbidden());
        }

        private Usuario criarContaDoPortal(String nome, String email, PerfilUsuario perfil) {
                Usuario usuario = new Usuario();
                usuario.setNomeUsuario(nome);
                usuario.setEmail(email);
                usuario.setSenha(codificadorSenha.encode("Senha-segura-2026"));
                usuario.setPerfil(perfil);
                usuario.setAtivo(true);
                return usuarios.saveAndFlush(usuario);
        }
}
