package com.library.demo.biblioteca.integracao;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import java.io.ByteArrayInputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.transaction.annotation.Transactional;
import com.library.demo.biblioteca.dominio.Biblioteca;
import com.library.demo.biblioteca.web.sessao.ContextoBibliotecaSessao;
import com.library.demo.suporte.ContextoAplicacaoHttp;

/** Confere isolamento das fotos legadas, escape dos dados e entrega do PNG estático. */
@Transactional
class PlaceholderBibliotecaHttpTest extends ContextoAplicacaoHttp {
    @Autowired EntityManager entidades;
    @Autowired ContextoBibliotecaSessao contexto;
    @Autowired org.springframework.jdbc.core.JdbcTemplate jdbc;

    @Test void novaBibliotecaUsaPlaceholderSemFotosOuMapaDaMunicipal() throws Exception {
        var biblioteca = new Biblioteca("Biblioteca <exemplo> & leitura", "placeholder-teste");
        biblioteca.publicar();
        entidades.persist(biblioteca); entidades.flush();
        var sessao = new MockHttpSession();
        contexto.selecionar(sessao, biblioteca.getSlug());
        String inicio = html("/inicio", sessao);
        assertTrue(inicio.contains("/img/placeholder.png"));
        assertTrue(inicio.contains("Biblioteca &lt;exemplo&gt; &amp; leitura"));
        for (String alheio : new String[]{"/img/biblioteca.png", "/img/monumento.jpg", "/img/mulher.png",
                "/img/livros.png", "/img/logo_gestao.png", "/img/logo_generica.png", "google.com/maps?q="}) {
            assertFalse(inicio.contains(alheio), alheio);
        }
        String acervo = html("/acervo", sessao);
        assertTrue(acervo.contains("acervo-header--placeholder"));
        salvarPrevia("nova-inicio", inicio);
        salvarPrevia("nova-acervo", acervo);
    }

    @Test void municipalMantemFotografiasEBanner() throws Exception {
        var sessao = new MockHttpSession();
        contexto.selecionar(sessao, Biblioteca.SLUG_PADRAO);
        String inicio = html("/inicio", sessao);
        assertTrue(inicio.contains("/img/biblioteca.png"));
        assertTrue(inicio.contains("/img/monumento.jpg"));
        assertTrue(inicio.contains("/img/logo_gestao.png"));
        assertFalse(html("/acervo", sessao).contains("acervo-header--placeholder"));
        salvarPrevia("municipal-inicio", inicio);
    }

    @Test void placeholderEImagemPngRealPublicaComNosniff() throws Exception {
        byte[] png = mvc.perform(get("/img/placeholder.png")).andExpect(status().isOk())
                .andExpect(content().contentType("image/png"))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andReturn().getResponse().getContentAsByteArray();
        assertTrue(png.length < 8192);
        var imagem = ImageIO.read(new ByteArrayInputStream(png));
        assertNotNull(imagem);
        assertEquals(400, imagem.getWidth());
        assertEquals(400, imagem.getHeight());
        imagem.flush();
    }

    @Test void perfilDaNovaBibliotecaUsaPlaceholderENomeDaInstituicao() throws Exception {
        var cenario = new ApoioSolicitacoesBiblioteca(jdbc, mvc, PlaceholderBibliotecaHttpTest::sessaoComPapel);
        var biblioteca = new Biblioteca("Biblioteca de teste do perfil", "placeholder-perfil");
        biblioteca.publicar();
        entidades.persist(biblioteca);
        entidades.persist(new com.library.demo.biblioteca.dominio.VinculoUsuarioBiblioteca(
                entidades.find(com.library.demo.usuario.dominio.Usuario.class, cenario.donoId), biblioteca,
                com.library.demo.usuario.dominio.PerfilUsuario.LEITOR));
        entidades.flush();
        contexto.selecionar(cenario.dono, biblioteca.getSlug());
        String perfil = html("/perfil", cenario.dono);
        assertTrue(perfil.contains("Meu Perfil | Biblioteca de teste do perfil"));
        assertTrue(perfil.contains("/img/placeholder.png"));
        assertFalse(perfil.contains("/img/biblioteca.png"));
        salvarPrevia("nova-perfil", perfil);
    }

    private String html(String url, MockHttpSession sessao) throws Exception {
        return mvc.perform(get(url).session(sessao)).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
    }

    private void salvarPrevia(String nome, String html) throws Exception {
        if (!Boolean.getBoolean("biblioteca.teste.salvar-previas")) return;
        Path pasta = Path.of("target/placeholder-previa");
        Files.createDirectories(pasta);
        Files.writeString(pasta.resolve(nome + ".html"), html);
    }
}
