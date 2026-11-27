package com.library.demo.usuario.unitario;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import com.library.demo.configuracao.PropriedadesUpload;
import com.library.demo.usuario.dominio.Usuario;
import com.library.demo.usuario.persistencia.UsuarioRepository;
import com.library.demo.usuario.aplicacao.FotoPerfilService;

/**
 * Confere a normalização e a remoção de fotos de perfil em diretório
 * temporário.
 */
class FotoPerfilServiceTest {

    @TempDir
    Path temporario;

    @Test
    void deveNormalizarEArmazenarFotoNoDiretorioDoUsuario() throws Exception {
        UsuarioRepository usuarios = mock(UsuarioRepository.class);
        Usuario usuario = usuario(7L);
        when(usuarios.findById(7L)).thenReturn(Optional.of(usuario));
        when(usuarios.save(any(Usuario.class)))
                .thenAnswer(chamada -> chamada.getArgument(0));

        FotoPerfilService service = service(usuarios);
        Usuario resultado = service.atualizar(7L, imagemPng(800, 400));

        assertTrue(resultado.getFotoPerfilUrl().startsWith("/uploads/perfis/7/"));
        Path arquivo = caminhoDaUrl(resultado.getFotoPerfilUrl());
        assertTrue(Files.exists(arquivo));
        BufferedImage salva = ImageIO.read(arquivo.toFile());
        assertEquals(512, salva.getWidth());
        assertEquals(512, salva.getHeight());
    }

    @Test
    void deveRemoverPersonalizadaERestaurarFallbackGoogle() throws Exception {
        UsuarioRepository usuarios = mock(UsuarioRepository.class);
        Usuario usuario = usuario(11L);
        usuario.setGoogleSubject("google-11");
        usuario.setFotoGoogleUrl("https://example.com/google.png");
        when(usuarios.findById(11L)).thenReturn(Optional.of(usuario));
        when(usuarios.save(any(Usuario.class)))
                .thenAnswer(chamada -> chamada.getArgument(0));
        FotoPerfilService service = service(usuarios);
        service.atualizar(11L, imagemPng(320, 320));
        Path arquivo = caminhoDaUrl(usuario.getFotoPerfilUrl());

        Usuario resultado = service.remover(11L);

        assertNull(resultado.getFotoPerfilUrl());
        assertEquals("https://example.com/google.png",
                resultado.getFotoPerfilUrlResolvida());
        assertFalse(Files.exists(arquivo));
    }

    @Test
    void deveRecusarConteudoQueNaoSejaImagem() {
        UsuarioRepository usuarios = mock(UsuarioRepository.class);
        when(usuarios.findById(3L)).thenReturn(Optional.of(usuario(3L)));
        FotoPerfilService service = service(usuarios);
        MockMultipartFile arquivo = new MockMultipartFile(
                "arquivo", "foto.png", "image/png", "nao-e-imagem".getBytes());

        IllegalArgumentException erro = assertThrows(
                IllegalArgumentException.class,
                () -> service.atualizar(3L, arquivo));

        assertEquals("O conteúdo enviado não é uma imagem válida.",
                erro.getMessage());
    }

    private FotoPerfilService service(UsuarioRepository usuarios) {
        PropriedadesUpload propriedades = new PropriedadesUpload();
        propriedades.setDiretorio(temporario);
        return new FotoPerfilService(usuarios, propriedades);
    }

    private Usuario usuario(Long id) {
        Usuario usuario = new Usuario();
        usuario.setId(id);
        return usuario;
    }

    private MockMultipartFile imagemPng(int largura, int altura) throws Exception {
        BufferedImage imagem = new BufferedImage(
                largura, altura, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = imagem.createGraphics();
        graphics.setColor(Color.BLUE);
        graphics.fillRect(0, 0, largura, altura);
        graphics.dispose();
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        ImageIO.write(imagem, "png", bytes);
        return new MockMultipartFile(
                "arquivo", "foto.png", "image/png", bytes.toByteArray());
    }

    private Path caminhoDaUrl(String url) {
        return temporario.resolve(url.substring("/uploads/".length()));
    }
}
