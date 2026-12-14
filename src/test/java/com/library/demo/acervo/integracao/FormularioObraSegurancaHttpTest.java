package com.library.demo.acervo.integracao;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import java.util.UUID;

import javax.imageio.ImageIO;
import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.library.demo.acervo.compatibilidade.Obra;
import com.library.demo.acervo.compatibilidade.SincronizadorAcervoLegado;
import com.library.demo.biblioteca.dominio.Biblioteca;
import com.library.demo.biblioteca.dominio.VinculoUsuarioBiblioteca;
import com.library.demo.biblioteca.web.sessao.ContextoBibliotecaSessao;
import com.library.demo.catalogo.aplicacao.ConsultaCatalogoExternoService;
import com.library.demo.suporte.BancoPostgresTeste;
import com.library.demo.usuario.dominio.PerfilUsuario;
import com.library.demo.usuario.dominio.Usuario;

/** Exercita filtros, binding, transações reais e compensação dos uploads sintéticos. */
@SpringBootTest(properties = {
        "spring.config.import=",
        "spring.datasource.url=jdbc:h2:mem:formulario_obra;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa", "spring.datasource.password=",
        "spring.datasource.hikari.maximum-pool-size=2", "spring.datasource.hikari.minimum-idle=0",
        "spring.jpa.hibernate.ddl-auto=validate", "spring.jpa.show-sql=false",
        "biblioteca.logs.persistir=false", "biblioteca.engajamento.habilitado=false",
        "biblioteca.suporte.habilitado=false", "logging.level.root=WARN", "debug=false",
        "spring.main.banner-mode=off", "REMEMBER_ME_KEY=chave-sintetica-formulario-acervo",
        "spring.security.oauth2.client.registration.google.client-id=test-client-id",
        "spring.security.oauth2.client.registration.google.client-secret=test-client-secret"
})
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class FormularioObraSegurancaHttpTest {
    @TempDir static Path uploads;
    @Autowired MockMvc mvc;
    @Autowired EntityManager entidades;
    @Autowired PlatformTransactionManager transacoes;
    @Autowired ContextoBibliotecaSessao contexto;
    @Autowired SincronizadorAcervoLegado estrutura;
    @Autowired JdbcTemplate jdbc;
    @MockitoBean ConsultaCatalogoExternoService externo;

    private Biblioteca biblioteca;
    private Obra propria;
    private Obra alheia;
    private Usuario administrador;
    private Usuario leitor;
    private MockHttpSession sessao;
    private CsrfToken csrf;

    @DynamicPropertySource
    static void bancoEArquivosIsolados(DynamicPropertyRegistry propriedades) {
        BancoPostgresTeste.configurarSeInformado(propriedades);
        propriedades.add("biblioteca.upload.diretorio", () -> uploads.toString());
    }

    @BeforeEach
    void preparar() throws Exception {
        new TransactionTemplate(transacoes).executeWithoutResult(status -> {
            biblioteca = biblioteca();
            propria = obra(biblioteca);
            alheia = obra(biblioteca());
            administrador = usuario(PerfilUsuario.ADMINISTRADOR);
            leitor = usuario(PerfilUsuario.LEITOR);
        });
        sessao = sessao(administrador, PerfilUsuario.ADMINISTRADOR);
        csrf = token(sessao);
    }

    @Test
    void paginaUsaEntradaExplicitaSemAlterarCamposDaInterface() throws Exception {
        mvc.perform(get("/repositorio").session(sessao)).andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("name=\"id\"")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("name=\"status\"")));
    }

    @Test
    void cadastroMultipartPreservaMetadadosEUsaIdentidadeECapaDoServidor() throws Exception {
        String titulo = "Obra de formulário " + UUID.randomUUID();
        mvc.perform(cadastro(titulo).file(capa()).param("id", "")
                .param("status", "REVISAO").param("tipo", "REVISTA")
                .param("autorNomes", "Autora do formulário").param("categoriasNomes", "Referência")
                .param("codigoTombo", UUID.randomUUID().toString()).param("condicao", "REGULAR"))
                .andExpect(status().is3xxRedirection()).andExpect(flash().attributeExists("mensagemSucesso"));
        var dados = jdbc.queryForMap("select id, biblioteca_id, status, tipo, nome_arquivo_capa from obras where titulo = ?", titulo);
        assertEquals(biblioteca.getId().longValue(), ((Number) dados.get("biblioteca_id")).longValue());
        assertEquals("REVISAO", dados.get("status"));
        assertEquals("REVISTA", dados.get("tipo"));
        String nomeCapa = (String) dados.get("nome_arquivo_capa");
        assertFalse(nomeCapa.contains("original"));
        assertTrue(Files.isRegularFile(uploads.resolve(nomeCapa)));
    }

    @ParameterizedTest
    @ValueSource(strings = {"id", "biblioteca.id", "biblioteca", "nomeArquivoCapa",
            "autores[0].id", "categorias[0].nome", "class.module", "status.nome"})
    void cadastroRecusaIdentidadeECamposInternosSemImportarOuPersistir(String campo) throws Exception {
        long quantidade = quantidadeObras();
        long arquivos = quantidadeArquivos();
        mvc.perform(cadastro().file(capa()).param(campo, alheia.getId().toString())
                .param("obraExternaId", "OL123W").param("edicaoExternaId", "OL456M"))
                .andExpect(status().isBadRequest());
        assertEquals(quantidade, quantidadeObras());
        assertEquals(arquivos, quantidadeArquivos());
        conferirOriginal(alheia);
        verifyNoInteractions(externo);
    }

    @ParameterizedTest
    @ValueSource(strings = {"nomeArquivoCapa", "biblioteca.id", "autores[0].id", "categorias[0].nome",
            "obraBibliograficaId", "edicaoCatalogoId", "obraExternaId", "edicaoExternaId"})
    void edicaoRecusaEstadoInternoEOrigemDoCatalogo(String campo) throws Exception {
        mvc.perform(edicao(propria.getId()).param(campo, alheia.getId().toString()))
                .andExpect(status().isBadRequest());
        conferirOriginal(propria);
        conferirOriginal(alheia);
    }

    @Test
    void recusaParametrosRepetidosEConversoesInvalidas() throws Exception {
        mvc.perform(cadastro().param("titulo", "outro título")).andExpect(status().isBadRequest());
        mvc.perform(cadastro().param("status", "ESTADO_INVENTADO")).andExpect(status().isBadRequest());
        mvc.perform(cadastro().param("anoPublicacao", "não é inteiro")).andExpect(status().isBadRequest());
    }

    @Test
    void edicaoUsaIdDaRotaEPreservaInstituicao() throws Exception {
        mvc.perform(edicao(propria.getId()).param("id", propria.getId().toString())
                .param("status", "RASCUNHO").param("codigoTombo", UUID.randomUUID().toString()).param("condicao", "BOM"))
                .andExpect(status().isNoContent());
        assertEquals("Edição autorizada", jdbc.queryForObject("select titulo from obras where id = ?", String.class, propria.getId()));
        assertEquals("RASCUNHO", jdbc.queryForObject("select status from obras where id = ?", String.class, propria.getId()));
        assertEquals(biblioteca.getId(), jdbc.queryForObject("select biblioteca_id from obras where id = ?", Long.class, propria.getId()));
        mvc.perform(edicao(propria.getId()).param("id", alheia.getId().toString())).andExpect(status().isBadRequest());
        mvc.perform(edicao(alheia.getId())).andExpect(status().isNotFound());
        conferirOriginal(alheia);
    }

    @Test
    void comandosContinuamExigindoCsrfEPerfilInstitucional() throws Exception {
        long quantidade = quantidadeObras();
        mvc.perform(multipart("/repositorio/salvar").session(sessao).param("titulo", "Sem CSRF"))
                .andExpect(status().isForbidden());
        mvc.perform(multipart("/api/obras/{id}", propria.getId()).with(r -> { r.setMethod("PUT"); return r; })
                .session(sessao).param("titulo", "Sem CSRF")).andExpect(status().isForbidden());
        var sessaoLeitor = sessao(leitor, PerfilUsuario.LEITOR);
        var csrfLeitor = token(sessaoLeitor);
        mvc.perform(multipart("/repositorio/salvar").session(sessaoLeitor)
                .header(csrfLeitor.getHeaderName(), csrfLeitor.getToken()).param("titulo", "Leitor"))
                .andExpect(status().isForbidden());
        mvc.perform(multipart("/api/obras/{id}", propria.getId()).with(r -> { r.setMethod("PUT"); return r; })
                .session(sessaoLeitor).header(csrfLeitor.getHeaderName(), csrfLeitor.getToken())
                .param("titulo", "Leitor")).andExpect(status().isForbidden());
        assertEquals(quantidade, quantidadeObras());
        conferirOriginal(propria);
    }

    @Test
    void conflitoNoCadastroReverteBancoECapaNova() throws Exception {
        long quantidade = quantidadeObras();
        long arquivos = quantidadeArquivos();
        mvc.perform(cadastro().file(capa()).param("codigoTombo", "LEGADO-" + propria.getId()))
                .andExpect(status().is3xxRedirection()).andExpect(flash().attributeExists("mensagemErro"));
        assertEquals(quantidade, quantidadeObras());
        assertEquals(arquivos, quantidadeArquivos());
        conferirOriginal(propria);
    }

    @Test
    void conflitoNaEdicaoReverteMetadadosECapaNova() throws Exception {
        var segunda = new TransactionTemplate(transacoes).execute(status -> obra(biblioteca));
        assertNotNull(segunda);
        long arquivos = quantidadeArquivos();
        mvc.perform(edicao(segunda.getId()).file(capa()).param("codigoTombo", "LEGADO-" + propria.getId()))
                .andExpect(status().isConflict());
        conferirOriginal(segunda);
        assertNull(jdbc.queryForObject("select nome_arquivo_capa from obras where id = ?", String.class, segunda.getId()));
        assertEquals(arquivos, quantidadeArquivos());
    }

    @Test
    void tomboSemCondicaoPreservaEstadoFisicoExistente() throws Exception {
        prepararFisicoComCapa();
        var esperado = estadoFisico(propria);
        esperado.put("codigo_tombo", "TOMBO-PARCIAL");
        mvc.perform(edicao(propria.getId()).param("codigoTombo", "  TOMBO-PARCIAL  "))
                .andExpect(status().isNoContent());
        assertEquals(esperado, estadoFisico(propria));
    }

    @ParameterizedTest
    @MethodSource("camposFisicosIndependentes")
    void edicaoDeUmCampoFisicoPreservaOsDemais(String parametro, String coluna, String valor) throws Exception {
        prepararFisicoComCapa();
        var esperado = estadoFisico(propria);
        esperado.put(coluna, valor);
        mvc.perform(edicao(propria.getId()).param(parametro, "  " + valor + "  "))
                .andExpect(status().isNoContent());
        assertEquals(esperado, estadoFisico(propria));
    }

    static Stream<Arguments> camposFisicosIndependentes() {
        return Stream.of(Arguments.of("condicao", "condicao", "DANIFICADO"),
                Arguments.of("localizacao", "localizacao", "Sala B"),
                Arguments.of("observacoes", "observacoes", "Verificar lombada"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"localizacao", "observacoes"})
    void vazioLimpaApenasOTextoOpcionalInformado(String campo) throws Exception {
        prepararFisicoComCapa();
        var esperado = estadoFisico(propria);
        esperado.put(campo, null);
        mvc.perform(edicao(propria.getId()).param(campo, "   "))
                .andExpect(status().isNoContent());
        assertEquals(esperado, estadoFisico(propria));
    }

    @Test
    void ausenciaDoBlocoFisicoMantemExemplarECapa() throws Exception {
        prepararFisicoComCapa();
        var esperado = estadoFisico(propria);
        mvc.perform(edicao(propria.getId())).andExpect(status().isNoContent());
        assertEquals(esperado, estadoFisico(propria));
    }

    @ParameterizedTest
    @MethodSource("dadosFisicosInvalidos")
    void dadosFisicosInvalidosRevertemMetadadosECapa(String campo, String valor) throws Exception {
        prepararFisicoComCapa();
        var esperado = estadoFisico(propria);
        long arquivos = quantidadeArquivos();
        long autores = jdbc.queryForObject("select count(*) from autores", Long.class);
        long categorias = jdbc.queryForObject("select count(*) from categorias", Long.class);
        String capaAnterior = (String) esperado.get("nome_arquivo_capa");
        mvc.perform(edicao(propria.getId()).file(capa()).param(campo, valor)
                .param("anoPublicacao", "2027").param("autorNomes", "Autor transitório " + UUID.randomUUID())
                .param("categoriasNomes", "Categoria transitória " + UUID.randomUUID()))
                .andExpect(status().isBadRequest());
        assertEquals(esperado, estadoFisico(propria));
        assertEquals(arquivos, quantidadeArquivos());
        assertTrue(Files.isRegularFile(uploads.resolve(capaAnterior)));
        assertEquals(autores, jdbc.queryForObject("select count(*) from autores", Long.class));
        assertEquals(categorias, jdbc.queryForObject("select count(*) from categorias", Long.class));
    }

    static Stream<Arguments> dadosFisicosInvalidos() {
        return Stream.of(Arguments.of("codigoTombo", ""), Arguments.of("codigoTombo", "   "),
                Arguments.of("codigoTombo", "T".repeat(81)), Arguments.of("condicao", "ESTADO_INVENTADO"),
                Arguments.of("localizacao", "L".repeat(121)), Arguments.of("observacoes", "O".repeat(501)));
    }

    @Test
    void formularioCompletoAceitaLimitesEAtualizacaoDoProprioTombo() throws Exception {
        prepararFisicoComCapa();
        var esperado = estadoFisico(propria);
        esperado.put("codigo_tombo", "T".repeat(80));
        esperado.put("condicao", "DANIFICADO");
        esperado.put("localizacao", "L".repeat(120));
        esperado.put("observacoes", "O".repeat(500));
        for (int tentativa = 0; tentativa < 2; tentativa++) {
            mvc.perform(edicao(propria.getId()).param("codigoTombo", "T".repeat(80))
                    .param("condicao", "DANIFICADO").param("localizacao", "L".repeat(120))
                    .param("observacoes", "O".repeat(500))).andExpect(status().isNoContent());
            assertEquals(esperado, estadoFisico(propria));
        }
    }

    @Test
    void tomboIgualEmOutroAcervoNaoCriaConflitoNemPermiteEditarOutraBiblioteca() throws Exception {
        prepararFisicoComCapa();
        var alheiaAntes = estadoFisico(alheia);
        mvc.perform(edicao(propria.getId()).param("codigoTombo", "LEGADO-" + alheia.getId()))
                .andExpect(status().isNoContent());
        assertEquals(alheiaAntes, estadoFisico(alheia));
        mvc.perform(edicao(alheia.getId()).param("condicao", "DANIFICADO"))
                .andExpect(status().isNotFound());
        assertEquals(alheiaAntes, estadoFisico(alheia));
    }

    private void prepararFisicoComCapa() throws Exception {
        mvc.perform(edicao(propria.getId()).file(capa()).param("codigoTombo", "LEGADO-" + propria.getId())
                .param("condicao", "REGULAR").param("localizacao", "Sala A").param("observacoes", "Conservar"))
                .andExpect(status().isNoContent());
    }

    private Map<String, Object> estadoFisico(Obra obra) {
        return jdbc.queryForMap("""
                select o.titulo, o.biblioteca_id, o.nome_arquivo_capa, o.ano_publicacao,
                       b.titulo as titulo_catalogo, d.ano_publicacao as ano_edicao,
                       e.id as exemplar_id, e.codigo_tombo, e.condicao, e.localizacao, e.observacoes
                  from obras o join registros_acervo r on r.obra_legada_id = o.id
                  join edicoes d on d.id = r.edicao_id
                  join obras_bibliograficas b on b.id = d.obra_bibliografica_id
                  join exemplares e on e.registro_acervo_id = r.id
                 where o.id = ?
                """, obra.getId());
    }

    private MockMultipartHttpServletRequestBuilder cadastro() {
        return cadastro("Cadastro válido");
    }

    private MockMultipartHttpServletRequestBuilder cadastro(String titulo) {
        var pedido = multipart("/repositorio/salvar");
        pedido.session(sessao).header(csrf.getHeaderName(), csrf.getToken()).param("titulo", titulo);
        return pedido;
    }

    private MockMultipartHttpServletRequestBuilder edicao(Long id) {
        var pedido = multipart("/api/obras/{id}", id);
        pedido.with(r -> { r.setMethod("PUT"); return r; });
        pedido.session(sessao).header(csrf.getHeaderName(), csrf.getToken()).param("titulo", "Edição autorizada");
        return pedido;
    }

    private MockHttpSession sessao(Usuario usuario, PerfilUsuario perfil) {
        var seguranca = SecurityContextHolder.createEmptyContext();
        seguranca.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(usuario.getEmail(), "sintético",
                List.of(new SimpleGrantedAuthority("ROLE_" + perfil.name()))));
        var sessao = new MockHttpSession();
        sessao.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, seguranca);
        contexto.selecionar(sessao, biblioteca.getSlug());
        return sessao;
    }

    private CsrfToken token(MockHttpSession sessao) throws Exception {
        var resultado = mvc.perform(get("/portal").session(sessao)).andExpect(status().isOk()).andReturn();
        var token = (CsrfToken) resultado.getRequest().getAttribute("_csrf");
        assertNotNull(token);
        return token;
    }

    private Biblioteca biblioteca() {
        var biblioteca = new Biblioteca("Biblioteca do formulário", "form-" + UUID.randomUUID());
        biblioteca.publicar();
        entidades.persist(biblioteca);
        return biblioteca;
    }

    private Usuario usuario(PerfilUsuario perfil) {
        var usuario = new Usuario();
        usuario.setNomeUsuario("Pessoa do formulário " + UUID.randomUUID());
        usuario.setEmail(UUID.randomUUID() + "@biblioteca.test");
        usuario.setSenha("credencial-sintetica-sem-login-real");
        usuario.setPerfil(PerfilUsuario.LEITOR);
        entidades.persist(usuario);
        entidades.persist(new VinculoUsuarioBiblioteca(usuario, biblioteca, perfil));
        return usuario;
    }

    private Obra obra(Biblioteca biblioteca) {
        var obra = new Obra();
        obra.setTitulo("Obra original " + UUID.randomUUID());
        obra.associarBiblioteca(biblioteca);
        entidades.persist(obra);
        estrutura.criarPara(obra);
        return obra;
    }

    private MockMultipartFile capa() throws Exception {
        var imagem = new BufferedImage(2, 2, BufferedImage.TYPE_INT_RGB);
        try (var bytes = new ByteArrayOutputStream()) {
            ImageIO.write(imagem, "png", bytes);
            return new MockMultipartFile("arquivoCapa", "original.png", "image/png", bytes.toByteArray());
        }
    }

    private long quantidadeObras() {
        return jdbc.queryForObject("select count(*) from obras", Long.class);
    }

    private long quantidadeArquivos() throws Exception {
        try (var arquivos = Files.list(uploads)) { return arquivos.count(); }
    }

    private void conferirOriginal(Obra obra) {
        var dados = jdbc.queryForMap("select titulo, biblioteca_id from obras where id = ?", obra.getId());
        assertEquals(obra.getTitulo(), dados.get("titulo"));
        assertEquals(obra.getBiblioteca().getId().longValue(), ((Number) dados.get("biblioteca_id")).longValue());
    }
}
