package com.library.demo.usuario.integracao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.transaction.annotation.Transactional;

import com.library.demo.biblioteca.aplicacao.ServicoVinculoBiblioteca;
import com.library.demo.suporte.ContextoAplicacaoHttp;
import com.library.demo.usuario.dominio.PerfilUsuario;
import com.library.demo.usuario.dominio.Usuario;
import com.library.demo.usuario.persistencia.UsuarioRepository;

/** Confere permissões, mensagens e alterações do vínculo pela equipe. */
class GestaoUsuariosFluxoHttpTest extends ContextoAplicacaoHttp {
        @org.springframework.beans.factory.annotation.Autowired org.springframework.jdbc.core.JdbcTemplate jdbcOperadorSintetico;
        @org.junit.jupiter.api.BeforeEach void garantirOperadorInstitucional() {
            com.library.demo.suporte.OperadorInstitucionalTeste.garantir(jdbcOperadorSintetico, "bibliotecario@biblioteca.test", "BIBLIOTECARIO");
        }


        @Autowired
        private UsuarioRepository usuarios;

        @Autowired
        private ServicoVinculoBiblioteca vinculos;

        @Autowired
        private JdbcTemplate jdbc;

        @Test
        void bibliotecarioDeveAcessarTelaMasNaoAlterarPerfis() throws Exception {
                var sessao = sessaoComPapel(
                                "bibliotecario@biblioteca.test",
                                "ROLE_BIBLIOTECARIO");

                var pagina = mvc.perform(get("/usuarios").session(sessao))
                                .andExpect(status().isOk())
                                .andReturn();
                var csrf = (CsrfToken) pagina.getRequest().getAttribute("_csrf");
                assertNotNull(csrf);
                mvc.perform(patch("/api/gestao/usuarios/{id}/perfil", 1L)
                                .session(sessao)
                                .header(csrf.getHeaderName(), csrf.getToken())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"perfil\":\"LEITOR\"}"))
                                .andExpect(status().isForbidden());

                mvc.perform(get("/api/gestao/usuarios/{id}/exclusao", 1L)
                                .session(sessao))
                                .andExpect(status().isForbidden());
        }

        @Test
        void leitorNaoDeveEnviarMensagemPelaGestaoDeUsuarios() throws Exception {
                var sessao = sessaoComPapel(
                                "leitor-mensagem@biblioteca.test",
                                "ROLE_LEITOR");
                var pagina = mvc.perform(get("/perfil").session(sessao))
                                .andExpect(status().isOk())
                                .andReturn();
                var csrf = (CsrfToken) pagina.getRequest().getAttribute("_csrf");
                assertNotNull(csrf);

                mvc.perform(post("/api/gestao/usuarios/{id}/notificacoes", 1L)
                                .session(sessao)
                                .header(csrf.getHeaderName(), csrf.getToken())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"mensagem\":\"Aviso indevido\"}"))
                                .andExpect(status().isForbidden());

                mvc.perform(delete("/api/gestao/usuarios/{id}", 1L)
                                .session(sessao)
                                .header(csrf.getHeaderName(), csrf.getToken()))
                                .andExpect(status().isForbidden());
        }

        @Test
        void administradorSemCsrfNaoDeveAlterarGestaoDeUsuarios() throws Exception {
                var sessao = sessaoComPapel(
                                "admin-csrf@biblioteca.test",
                                "ROLE_ADMINISTRADOR");

                mvc.perform(patch("/api/gestao/usuarios/{id}/status", 1L)
                                .session(sessao)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"ativo\":false}"))
                                .andExpect(status().isForbidden());
        }

        @Test
        @Transactional
        void administradorDeveListarEAlterarPerfilInstitucional() throws Exception {
                Usuario administrador = new Usuario();
                administrador.setNomeUsuario("Administrador da Gestão");
                administrador.setEmail("admin-gestao@biblioteca.test");
                administrador.setSenha("senha-codificada-para-teste");
                administrador.setPerfil(PerfilUsuario.ADMINISTRADOR);
                administrador.setAtivo(true);
                administrador = usuarios.saveAndFlush(administrador);
                vinculos.garantirVinculoAtual(administrador);

                Usuario leitor = new Usuario();
                leitor.setNomeUsuario("Leitor Gerenciado");
                leitor.setEmail("leitor-gerenciado@biblioteca.test");
                leitor.setSenha("senha-codificada-para-teste");
                leitor.setPerfil(PerfilUsuario.LEITOR);
                leitor.setAtivo(true);
                leitor = usuarios.saveAndFlush(leitor);
                vinculos.garantirVinculoAtual(leitor);

                Usuario descartavel = new Usuario();
                descartavel.setNomeUsuario("Conta sem histórico");
                descartavel.setEmail("conta-sem-historico@biblioteca.test");
                descartavel.setSenha("senha-codificada-para-teste");
                descartavel.setPerfil(PerfilUsuario.LEITOR);
                descartavel.setAtivo(true);
                descartavel = usuarios.saveAndFlush(descartavel);
                vinculos.garantirVinculoAtual(descartavel);

                var sessao = sessaoComPapel(
                                administrador.getEmail(),
                                "ROLE_ADMINISTRADOR");
                var pagina = mvc.perform(get("/usuarios").session(sessao))
                                .andExpect(status().isOk())
                                .andExpect(content().string(
                                                org.hamcrest.Matchers.containsString("Gestão de usuários")))
                                .andReturn();
                var csrf = (CsrfToken) pagina.getRequest().getAttribute("_csrf");
                assertNotNull(csrf);

                mvc.perform(get("/api/gestao/usuarios").param("busca", "leitor-gerenciado@biblioteca.test")
                                .session(sessao))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.itens[?(@.email == 'leitor-gerenciado@biblioteca.test')]")
                                                .exists());

                mvc.perform(get("/api/gestao/usuarios/{id}/historico", leitor.getId())
                                .session(sessao))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.usuarioId").value(leitor.getId()))
                                .andExpect(jsonPath("$.totalEmprestimos").value(0))
                                .andExpect(jsonPath("$.totalReservas").value(0));

                mvc.perform(get("/api/gestao/usuarios/{id}/exclusao", descartavel.getId())
                                .session(sessao))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.permitida").value(true))
                                .andExpect(jsonPath("$.motivo").isEmpty());

                mvc.perform(delete("/api/gestao/usuarios/{id}", descartavel.getId())
                                .session(sessao)
                                .header(csrf.getHeaderName(), csrf.getToken()))
                                .andExpect(status().isNoContent());
                assertTrue(usuarios.findById(descartavel.getId()).isPresent());
                assertEquals(0, jdbc.queryForObject("select count(*) from usuario_biblioteca where usuario_id = ?",
                                Integer.class, descartavel.getId()));

                mvc.perform(post("/api/gestao/usuarios/{id}/notificacoes", leitor.getId())
                                .session(sessao)
                                .header(csrf.getHeaderName(), csrf.getToken())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"mensagem\":\"Compareça ao balcão de atendimento.\"}"))
                                .andExpect(status().isCreated())
                                .andExpect(jsonPath("$.tipo").value("AVISO_ADMINISTRATIVO"))
                                .andExpect(jsonPath("$.mensagem").value(
                                                "Compareça ao balcão de atendimento."));

                assertEquals(1, jdbc.queryForObject("""
                                select count(*)
                                from notificacoes
                                where usuario_id = ?
                                  and tipo = 'AVISO_ADMINISTRATIVO'
                                  and mensagem = 'Compareça ao balcão de atendimento.'
                                """, Integer.class, leitor.getId()));

                mvc.perform(patch("/api/gestao/usuarios/{id}/perfil", leitor.getId())
                                .session(sessao)
                                .header(csrf.getHeaderName(), csrf.getToken())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"perfil\":\"BIBLIOTECARIO\"}"))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.perfil").value("BIBLIOTECARIO"));

                assertEquals(
                                PerfilUsuario.BIBLIOTECARIO,
                                vinculos.exigirVinculoAtivo(leitor).getPerfil());

                Long alteracaoId = jdbc.queryForObject(
                                "select max(id) from historico_gestao_usuarios where usuario_id = ?",
                                Long.class,
                                leitor.getId());
                assertNotNull(alteracaoId);

                mvc.perform(post(
                                "/api/gestao/usuarios/{usuarioId}/historico/{alteracaoId}/reverter",
                                leitor.getId(),
                                alteracaoId)
                                .session(sessao)
                                .header(csrf.getHeaderName(), csrf.getToken()))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.perfil").value("LEITOR"));

                assertEquals(
                                PerfilUsuario.LEITOR,
                                vinculos.exigirVinculoAtivo(leitor).getPerfil());
        }
}
