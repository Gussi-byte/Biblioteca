package com.library.demo.acervo.integracao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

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
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.transaction.annotation.Transactional;

import com.library.demo.acervo.compatibilidade.Obra;
import com.library.demo.acervo.compatibilidade.ObraService;
import com.library.demo.catalogo.aplicacao.CadastroCatalogoService;
import com.library.demo.catalogo.aplicacao.dto.obra.ObraCriacaoRequest;
import com.library.demo.catalogo.dominio.Edicao;
import com.library.demo.catalogo.dominio.TipoObra;
import com.library.demo.catalogo.persistencia.EdicaoRepository;
import com.library.demo.catalogo.persistencia.ObraBibliograficaRepository;
import com.library.demo.suporte.ContextoAplicacaoHttp;

/** Confere cadastro, edição, catálogo compartilhado e rollback administrativo. */
class AcervoAdministracaoFluxoHttpTest extends ContextoAplicacaoHttp {
        @org.springframework.beans.factory.annotation.Autowired org.springframework.jdbc.core.JdbcTemplate jdbcOperadorSintetico;
        @org.junit.jupiter.api.BeforeEach void garantirOperadorInstitucional() {
            com.library.demo.suporte.OperadorInstitucionalTeste.garantir(jdbcOperadorSintetico, "admin@biblioteca.gov.br", "ADMINISTRADOR");
        }


        @Autowired
        private ObraService obras;

        @Autowired
        private CadastroCatalogoService catalogo;

        @Autowired
        private ObraBibliograficaRepository obrasBibliograficas;

        @Autowired
        private EdicaoRepository edicoes;

        @Autowired
        private JdbcTemplate jdbc;

        @PersistenceContext
        private EntityManager entityManager;

        @Test
        void repositorioDeveRenderizarPrimeiraObraComRelacionamentos() throws Exception {
                Obra obra = new Obra();
                obra.setTitulo("Primeira obra oficial");
                obra.setEdicao("2ª edição");
                obra = obras.salvarComRelacionamentos(
                                obra,
                                "Machado de Assis",
                                "Literatura brasileira",
                                null);

                var contexto = SecurityContextHolder.createEmptyContext();
                contexto.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                                "admin@biblioteca.gov.br",
                                "senha",
                                List.of(new SimpleGrantedAuthority("ROLE_ADMINISTRADOR"))));
                var sessao = new MockHttpSession();
                sessao.setAttribute(
                                HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY,
                                contexto);

                try {
                        mvc.perform(get("/repositorio").session(sessao))
                                        .andExpect(status().isOk())
                                        .andExpect(content().string(org.hamcrest.Matchers.containsString(
                                                        "Primeira obra oficial")))
                                        .andExpect(content().string(org.hamcrest.Matchers.containsString(
                                                        "Machado de Assis")))
                                        .andExpect(content().string(org.hamcrest.Matchers.containsString(
                                                        "Literatura brasileira")))
                                        .andExpect(content().string(org.hamcrest.Matchers.containsString(
                                                        "id=\"catalogoBusca\"")))
                                        .andExpect(content().string(org.hamcrest.Matchers.containsString(
                                                        "id=\"catalogoDisclosure\"")))
                                        .andExpect(content().string(org.hamcrest.Matchers.matchesPattern(
                                                        "(?s).*id=\"dadosGeraisDisclosure\"\\s+open.*")))
                                        .andExpect(content().string(org.hamcrest.Matchers.containsString(
                                                        "id=\"edicaoDisclosure\"")))
                                        .andExpect(content().string(org.hamcrest.Matchers.containsString(
                                                        "id=\"midiaDisclosure\"")))
                                        .andExpect(content().string(org.hamcrest.Matchers.containsString(
                                                        "id=\"exemplarDisclosure\"")))
                                        .andExpect(content().string(org.hamcrest.Matchers.containsString(
                                                        "Remover seleção")))
                                        .andExpect(content().string(org.hamcrest.Matchers.containsString(
                                                        "Obra-base do cadastro atual")))
                                        .andExpect(content().string(org.hamcrest.Matchers.containsString(
                                                        "class=\"obra-form__scroll\"")))
                                        .andExpect(content().string(org.hamcrest.Matchers.containsString(
                                                        "id=\"salvarObra\"")))
                                        .andExpect(content().string(org.hamcrest.Matchers.containsString(
                                                        "Edição: 2ª edição")))
                                        .andExpect(content().string(org.hamcrest.Matchers.not(
                                                        org.hamcrest.Matchers
                                                                        .containsString("Observações do exemplar"))))
                                        .andExpect(content().string(org.hamcrest.Matchers.containsString(
                                                        "id=\"codigoTombo\"")))
                                        .andExpect(content().string(org.hamcrest.Matchers.containsString(
                                                        "/js/acervo/repositorio.js")));
                } finally {
                        obras.deletar(obra.getId());
                }
        }

        @Test
        @Transactional
        void repositorioDeveCadastrarObraEdicaoEExemplarManualmente() throws Exception {
                var contexto = SecurityContextHolder.createEmptyContext();
                contexto.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                                "admin@biblioteca.gov.br",
                                "senha",
                                List.of(new SimpleGrantedAuthority("ROLE_ADMINISTRADOR"))));
                var sessao = new MockHttpSession();
                sessao.setAttribute(
                                HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY,
                                contexto);
                var carregamento = mvc.perform(get("/repositorio").session(sessao))
                                .andExpect(status().isOk())
                                .andReturn();
                var csrf = (CsrfToken) carregamento.getRequest().getAttribute("_csrf");
                assertNotNull(csrf);

                mvc.perform(post("/repositorio/salvar")
                                .session(sessao)
                                .header(csrf.getHeaderName(), csrf.getToken())
                                .param("titulo", "Cadastro completo pelo repositório")
                                .param("subtitulo", "Subtítulo do cadastro")
                                .param("descricao", "Descrição do item cadastrado")
                                .param("tipo", "LIVRO")
                                .param("autorNomes", "Autora de Teste")
                                .param("categoriasNomes", "Categoria de Teste")
                                .param("anoPublicacao", "2024")
                                .param("isbn", "978-85-12345-67-8")
                                .param("edicao", "3ª edição")
                                .param("volume", "2")
                                .param("idioma", "Português")
                                .param("quantidadePaginas", "352")
                                .param("editora", "Editora de Teste")
                                .param("codigoCdu", "82-31")
                                .param("codigoTombo", "TOMBO-FORM-2026")
                                .param("condicao", "REGULAR")
                                .param("localizacao", "Estante de integração")
                                .param("observacoes", "Exemplar conferido"))
                                .andExpect(status().is3xxRedirection());

                var itemCriado = jdbc.queryForMap("""
                                select obra.subtitulo,
                                       obra.descricao,
                                       edicao.ano_publicacao,
                                       edicao.editora,
                                       edicao.edicao,
                                       edicao.volume_legado,
                                       edicao.idioma,
                                       edicao.quantidade_paginas,
                                       registro.codigo_cdu,
                                       exemplar.codigo_tombo,
                                       exemplar.condicao,
                                       exemplar.localizacao,
                                       exemplar.observacoes
                                from exemplares exemplar
                                join registros_acervo registro
                                  on registro.id = exemplar.registro_acervo_id
                                join edicoes edicao
                                  on edicao.id = registro.edicao_id
                                join obras_bibliograficas obra
                                  on obra.id = edicao.obra_bibliografica_id
                                where obra.titulo = ?
                                """,
                                "Cadastro completo pelo repositório");
                assertEquals("Subtítulo do cadastro", itemCriado.get("SUBTITULO"));
                assertEquals("Descrição do item cadastrado", itemCriado.get("DESCRICAO"));
                assertEquals(2024, ((Number) itemCriado.get("ANO_PUBLICACAO")).intValue());
                assertEquals("Editora de Teste", itemCriado.get("EDITORA"));
                assertEquals("3ª edição", itemCriado.get("EDICAO"));
                assertEquals("2", itemCriado.get("VOLUME_LEGADO"));
                assertEquals("Português", itemCriado.get("IDIOMA"));
                assertEquals(352, ((Number) itemCriado.get("QUANTIDADE_PAGINAS")).intValue());
                assertEquals("82-31", itemCriado.get("CODIGO_CDU"));
                assertEquals("TOMBO-FORM-2026", itemCriado.get("CODIGO_TOMBO"));
                assertEquals("REGULAR", itemCriado.get("CONDICAO"));
                assertEquals("Estante de integração", itemCriado.get("LOCALIZACAO"));
                assertEquals("Exemplar conferido", itemCriado.get("OBSERVACOES"));

                mvc.perform(get("/api/admin/acervo/obras-bibliograficas")
                                .session(sessao)
                                .param("termo", "Cadastro completo"))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.totalItens").value(1))
                                .andExpect(jsonPath("$.itens[0].titulo")
                                                .value("Cadastro completo pelo repositório"))
                                .andExpect(jsonPath("$.itens[0].autores[0]")
                                                .value("Autora de Teste"))
                                .andExpect(jsonPath("$.itens[0].categorias[0]")
                                                .value("Categoria de Teste"));
        }

        @Test
        @Transactional
        void catalogoDeveManterOrdenacaoEstavelPorTitulo() throws Exception {
                catalogo.cadastrar(new ObraCriacaoRequest(
                                "Ordenacao catalogo Z",
                                null,
                                null,
                                TipoObra.LIVRO,
                                List.of(),
                                List.of()));
                catalogo.cadastrar(new ObraCriacaoRequest(
                                "Ordenacao catalogo A",
                                null,
                                null,
                                TipoObra.LIVRO,
                                List.of(),
                                List.of()));

                var contexto = SecurityContextHolder.createEmptyContext();
                contexto.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                                "admin@biblioteca.gov.br",
                                "senha",
                                List.of(new SimpleGrantedAuthority("ROLE_ADMINISTRADOR"))));
                var sessao = new MockHttpSession();
                sessao.setAttribute(
                                HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY,
                                contexto);

                mvc.perform(get("/api/admin/acervo/obras-bibliograficas")
                                .session(sessao)
                                .param("termo", "Ordenacao catalogo"))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.totalItens").value(2))
                                .andExpect(jsonPath("$.itens[0].titulo")
                                                .value("Ordenacao catalogo A"))
                                .andExpect(jsonPath("$.itens[1].titulo")
                                                .value("Ordenacao catalogo Z"));
        }

        @Test
        void repositorioDeveReverterCadastroQuandoTomboJaExiste() throws Exception {
                Obra existente = new Obra();
                existente.setTitulo("Item que reserva o tombo");
                existente = obras.salvarComRelacionamentos(
                                existente,
                                "Autora Existente",
                                "Categoria Existente",
                                null);
                String tomboExistente = "LEGADO-" + existente.getId();

                var contexto = SecurityContextHolder.createEmptyContext();
                contexto.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                                "admin@biblioteca.gov.br",
                                "senha",
                                List.of(new SimpleGrantedAuthority("ROLE_ADMINISTRADOR"))));
                var sessao = new MockHttpSession();
                sessao.setAttribute(
                                HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY,
                                contexto);

                try {
                        var carregamento = mvc.perform(get("/repositorio").session(sessao))
                                        .andExpect(status().isOk())
                                        .andReturn();
                        var csrf = (CsrfToken) carregamento.getRequest().getAttribute("_csrf");
                        assertNotNull(csrf);

                        mvc.perform(post("/repositorio/salvar")
                                        .session(sessao)
                                        .header(csrf.getHeaderName(), csrf.getToken())
                                        .param("titulo", "Cadastro que deve ser revertido")
                                        .param("tipo", "LIVRO")
                                        .param("codigoTombo", tomboExistente)
                                        .param("condicao", "BOM"))
                                        .andExpect(status().is3xxRedirection())
                                        .andExpect(flash().attribute(
                                                        "mensagemErro",
                                                        "Já existe um exemplar com este código de tombo na biblioteca ativa."));

                        assertEquals(0, jdbc.queryForObject(
                                        "select count(*) from obras where titulo = ?",
                                        Integer.class,
                                        "Cadastro que deve ser revertido"));
                        assertEquals(0, jdbc.queryForObject(
                                        "select count(*) from obras_bibliograficas where titulo = ?",
                                        Integer.class,
                                        "Cadastro que deve ser revertido"));
                } finally {
                        obras.deletar(existente.getId());
                }
        }

        @Test
        @Transactional
        void repositorioDeveReutilizarObraEEdicaoDoCatalogo() throws Exception {
                var obraCatalogo = catalogo.cadastrar(new ObraCriacaoRequest(
                                "Obra compartilhada para seleção",
                                "Subtítulo preservado",
                                "Descrição compartilhada",
                                TipoObra.LIVRO,
                                List.of("Autora Compartilhada"),
                                List.of("Referência")));
                var bibliografica = obrasBibliograficas.findById(obraCatalogo.id()).orElseThrow();
                var edicao = edicoes.save(Edicao.nova(
                                bibliografica,
                                2025,
                                "Editora Compartilhada",
                                "978-85-7654-321-0",
                                "1ª edição",
                                "Volume único",
                                "Português",
                                320));
                var contexto = SecurityContextHolder.createEmptyContext();
                contexto.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                                "admin@biblioteca.gov.br",
                                "senha",
                                List.of(new SimpleGrantedAuthority("ROLE_ADMINISTRADOR"))));
                var sessao = new MockHttpSession();
                sessao.setAttribute(
                                HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY,
                                contexto);
                var carregamento = mvc.perform(get("/repositorio").session(sessao))
                                .andExpect(status().isOk())
                                .andReturn();
                var csrf = (CsrfToken) carregamento.getRequest().getAttribute("_csrf");
                assertNotNull(csrf);

                mvc.perform(post("/repositorio/salvar")
                                .session(sessao)
                                .header(csrf.getHeaderName(), csrf.getToken())
                                .param("obraBibliograficaId", obraCatalogo.id().toString())
                                .param("edicaoCatalogoId", edicao.getId().toString())
                                .param("codigoCdu", "02")
                                .param("codigoTombo", "TOMBO-CATALOGO-2026")
                                .param("condicao", "BOM"))
                                .andExpect(status().is3xxRedirection());

                Integer vinculos = jdbc.queryForObject("""
                                select count(*)
                                from registros_acervo registro
                                join obras obra on obra.id = registro.obra_legada_id
                                join exemplares exemplar
                                  on exemplar.registro_acervo_id = registro.id
                                where registro.edicao_id = ?
                                  and obra.titulo = ?
                                  and obra.isbn = ?
                                  and exemplar.codigo_tombo = ?
                                """,
                                Integer.class,
                                edicao.getId(),
                                "Obra compartilhada para seleção",
                                "978-85-7654-321-0",
                                "TOMBO-CATALOGO-2026");
                assertEquals(1, vinculos);
        }

        @Test
        void edicaoDeveSerRevertidaQuandoNovoTomboJaExiste() throws Exception {
                Obra primeira = new Obra();
                primeira.setTitulo("Primeiro item para conflito de edição");
                primeira = obras.salvarComRelacionamentos(
                                primeira,
                                "Autora Um",
                                "Categoria Um",
                                null);
                Obra segunda = new Obra();
                segunda.setTitulo("Segundo item antes do conflito");
                segunda = obras.salvarComRelacionamentos(
                                segunda,
                                "Autora Dois",
                                "Categoria Dois",
                                null);

                Long primeiraId = primeira.getId();
                Long segundaId = segunda.getId();
                String tomboPrimeira = "LEGADO-" + primeiraId;
                String tomboOriginalSegunda = "LEGADO-" + segundaId;
                var contexto = SecurityContextHolder.createEmptyContext();
                contexto.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                                "admin@biblioteca.gov.br",
                                "senha",
                                List.of(new SimpleGrantedAuthority("ROLE_ADMINISTRADOR"))));
                var sessao = new MockHttpSession();
                sessao.setAttribute(
                                HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY,
                                contexto);

                try {
                        var carregamento = mvc.perform(get("/repositorio").session(sessao))
                                        .andExpect(status().isOk())
                                        .andReturn();
                        var csrf = (CsrfToken) carregamento.getRequest().getAttribute("_csrf");
                        assertNotNull(csrf);

                        mvc.perform(multipart("/api/obras/{id}", segundaId)
                                        .with(request -> {
                                                request.setMethod("PUT");
                                                return request;
                                        })
                                        .session(sessao)
                                        .header(csrf.getHeaderName(), csrf.getToken())
                                        .param("titulo", "Titulo que nao deve persistir")
                                        .param("tipo", "REVISTA")
                                        .param("status", "DISPONIVEL")
                                        .param("autorNomes", "Autora Alterada")
                                        .param("categoriasNomes", "Categoria Alterada")
                                        .param("codigoTombo", tomboPrimeira)
                                        .param("condicao", "DANIFICADO"))
                                        .andExpect(status().isConflict())
                                        .andExpect(jsonPath("$.mensagem").value(
                                                        "Já existe um exemplar com este código de tombo na biblioteca ativa."));

                        var estadoPersistido = jdbc.queryForMap("""
                                        select legado.titulo as titulo_legado,
                                               catalogo.titulo as titulo_catalogo,
                                               exemplar.codigo_tombo
                                        from obras legado
                                        join registros_acervo registro
                                          on registro.obra_legada_id = legado.id
                                        join edicoes edicao
                                          on edicao.id = registro.edicao_id
                                        join obras_bibliograficas catalogo
                                          on catalogo.id = edicao.obra_bibliografica_id
                                        join exemplares exemplar
                                          on exemplar.registro_acervo_id = registro.id
                                        where legado.id = ?
                                        """,
                                        segundaId);
                        assertEquals(
                                        "Segundo item antes do conflito",
                                        estadoPersistido.get("TITULO_LEGADO"));
                        assertEquals(
                                        "Segundo item antes do conflito",
                                        estadoPersistido.get("TITULO_CATALOGO"));
                        assertEquals(
                                        tomboOriginalSegunda,
                                        estadoPersistido.get("CODIGO_TOMBO"));
                } finally {
                        obras.deletar(segundaId);
                        obras.deletar(primeiraId);
                }
        }

        @Test
        @Transactional
        void repositorioDeveEditarEExcluirItemSemApagarOCatalogoCompartilhado()
                        throws Exception {
                Obra obra = new Obra();
                obra.setTitulo("Item antes da edição completa");
                obra = obras.salvarComRelacionamentos(
                                obra,
                                "Autora Inicial",
                                "Categoria Inicial",
                                null);
                Long obraId = obra.getId();
                var contexto = SecurityContextHolder.createEmptyContext();
                contexto.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                                "admin@biblioteca.gov.br",
                                "senha",
                                List.of(new SimpleGrantedAuthority("ROLE_ADMINISTRADOR"))));
                var sessao = new MockHttpSession();
                sessao.setAttribute(
                                HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY,
                                contexto);
                var carregamento = mvc.perform(get("/repositorio").session(sessao))
                                .andExpect(status().isOk())
                                .andReturn();
                var csrf = (CsrfToken) carregamento.getRequest().getAttribute("_csrf");
                assertNotNull(csrf);

                mvc.perform(get("/api/obras/{id}", obraId).session(sessao))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.tipo").value("LIVRO"))
                                .andExpect(jsonPath("$.codigoTombo").value("LEGADO-" + obraId))
                                .andExpect(jsonPath("$.condicao").value("BOM"));

                mvc.perform(multipart("/api/obras/{id}", obraId)
                                .with(request -> {
                                        request.setMethod("PUT");
                                        return request;
                                })
                                .session(sessao)
                                .header(csrf.getHeaderName(), csrf.getToken())
                                .param("titulo", "Item depois da edição completa")
                                .param("tipo", "REVISTA")
                                .param("status", "DISPONIVEL")
                                .param("autorNomes", "Autora Atualizada")
                                .param("categoriasNomes", "Categoria Atualizada")
                                .param("isbn", "ISSN-TESTE")
                                .param("edicao", "Edição revisada")
                                .param("codigoCdu", "05")
                                .param("codigoTombo", "TOMBO-EDITADO-2026")
                                .param("condicao", "DANIFICADO")
                                .param("localizacao", "Sala de reparos")
                                .param("observacoes", "Revisar encadernação"))
                                .andExpect(status().isNoContent());

                entityManager.flush();
                entityManager.clear();
                var itemAtualizado = jdbc.queryForMap("""
                                select obra.titulo,
                                       obra.tipo,
                                       registro.codigo_cdu,
                                       exemplar.id as exemplar_id,
                                       exemplar.codigo_tombo,
                                       exemplar.condicao,
                                       exemplar.localizacao,
                                       exemplar.observacoes
                                from obras obra
                                join registros_acervo registro
                                  on registro.obra_legada_id = obra.id
                                join exemplares exemplar
                                  on exemplar.registro_acervo_id = registro.id
                                where obra.id = ?
                                """,
                                obraId);
                assertEquals("Item depois da edição completa", itemAtualizado.get("TITULO"));
                assertEquals("REVISTA", itemAtualizado.get("TIPO"));
                assertEquals("05", itemAtualizado.get("CODIGO_CDU"));
                assertEquals("TOMBO-EDITADO-2026", itemAtualizado.get("CODIGO_TOMBO"));
                assertEquals("DANIFICADO", itemAtualizado.get("CONDICAO"));
                assertEquals("Sala de reparos", itemAtualizado.get("LOCALIZACAO"));
                assertEquals("Revisar encadernação", itemAtualizado.get("OBSERVACOES"));
                Long exemplarId = ((Number) itemAtualizado.get("EXEMPLAR_ID")).longValue();

                mvc.perform(delete("/api/obras/{id}", obraId)
                                .session(sessao)
                                .header(csrf.getHeaderName(), csrf.getToken()))
                                .andExpect(status().isNoContent());

                assertEquals(0, jdbc.queryForObject(
                                "select count(*) from obras where id = ?",
                                Integer.class,
                                obraId));
                assertEquals(0, jdbc.queryForObject(
                                "select count(*) from registros_acervo where obra_legada_id = ?",
                                Integer.class,
                                obraId));
                assertEquals(0, jdbc.queryForObject(
                                "select count(*) from exemplares where id = ?",
                                Integer.class,
                                exemplarId));
                assertEquals(1, jdbc.queryForObject("""
                                select count(*)
                                from obras_bibliograficas
                                where titulo = 'Item depois da edição completa'
                                """,
                                Integer.class));
        }

        @Test
        void leitorNaoDeveAlterarONovoAcervoAdministrativo() throws Exception {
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

                mvc.perform(post("/api/admin/acervo/registros/1/exemplares")
                                .session(sessao)
                                .header(csrf.getHeaderName(), csrf.getToken())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{}"))
                                .andExpect(status().isForbidden());
        }

        @Test
        void leitorNaoDeveConsultarCatalogoExternoAdministrativo() throws Exception {
                var contexto = SecurityContextHolder.createEmptyContext();
                contexto.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                                "leitor@biblioteca.test",
                                "senha",
                                List.of(new SimpleGrantedAuthority("ROLE_LEITOR"))));
                var sessao = new MockHttpSession();
                sessao.setAttribute(
                                HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY,
                                contexto);

                mvc.perform(get("/api/admin/acervo/catalogo-externo/open-library/obras")
                                .session(sessao)
                                .param("termo", "Dom Casmurro"))
                                .andExpect(status().isForbidden());
        }
}
