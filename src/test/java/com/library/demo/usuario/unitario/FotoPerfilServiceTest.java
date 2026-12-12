package com.library.demo.usuario.unitario;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.never;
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
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.mock.web.MockMultipartFile;

import com.library.demo.configuracao.PropriedadesUpload;
import com.library.demo.suporte.ImagensTeste;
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


    @ParameterizedTest
    @CsvSource({"6001,1", "5000,5001"})
    void deveRecusarLimitesPropriosAntesDeDecodificar(int largura, int altura) throws Exception {
        UsuarioRepository usuarios = mock(UsuarioRepository.class);
        when(usuarios.findById(3L)).thenReturn(Optional.of(usuario(3L)));
        var arquivo = new MockMultipartFile("arquivo", "foto.png", "image/png",
                ImagensTeste.cabecalhoPng(largura, altura));
        var erro = assertThrows(IllegalArgumentException.class, () -> service(usuarios).atualizar(3L, arquivo));
        assertEquals("A imagem possui dimensões muito grandes.", erro.getMessage());
        verify(usuarios, never()).save(any(Usuario.class));
    }

    @Test
    void limiteLateralDoPerfilContinuaMaiorQueODaCapa() throws Exception {
        UsuarioRepository usuarios = mock(UsuarioRepository.class);
        Usuario conta = usuario(3L);
        when(usuarios.findById(3L)).thenReturn(Optional.of(conta));
        when(usuarios.save(any(Usuario.class))).thenAnswer(c -> c.getArgument(0));
        service(usuarios).atualizar(3L, imagemPng(6000, 1));
        var salva = ImageIO.read(caminhoDaUrl(conta.getFotoPerfilUrl()).toFile());
        assertEquals(512, salva.getWidth());
        assertEquals(512, salva.getHeight());
    }

    @Test
    void deveRecusarFormatoRealDiferenteDoMime() throws Exception {
        UsuarioRepository usuarios = mock(UsuarioRepository.class);
        when(usuarios.findById(3L)).thenReturn(Optional.of(usuario(3L)));
        var arquivo = new MockMultipartFile("arquivo", "foto.jpg", "image/jpeg",
                ImagensTeste.imagem("png", 1, 1));
        var erro = assertThrows(IllegalArgumentException.class, () -> service(usuarios).atualizar(3L, arquivo));
        assertEquals("O conteúdo do arquivo não corresponde ao formato informado.", erro.getMessage());
    }

    @Test
    void falhaDePersistenciaPreservaAnteriorEDescartaNovaFoto() throws Exception {
        UsuarioRepository usuarios = mock(UsuarioRepository.class);
        Usuario conta = usuario(3L);
        conta.setFotoPerfilUrl("/uploads/perfis/3/anterior.png");
        Path anterior = caminhoDaUrl(conta.getFotoPerfilUrl());
        Files.createDirectories(anterior.getParent());
        Files.write(anterior, new byte[]{1});
        when(usuarios.findById(3L)).thenReturn(Optional.of(conta));
        when(usuarios.save(any(Usuario.class))).thenThrow(new IllegalStateException("Falha sintética"));
        assertThrows(IllegalStateException.class, () -> service(usuarios).atualizar(3L, imagemPng(2, 2)));
        assertTrue(Files.exists(anterior));
        try (var arquivos = Files.list(anterior.getParent())) { assertEquals(1L, arquivos.count()); }
    }

    @Test
    void excessoDeBytesNaoGravaNemSubstituiFotoAnterior() {
        UsuarioRepository usuarios = mock(UsuarioRepository.class);
        Usuario conta = usuario(3L);
        conta.setFotoPerfilUrl("/uploads/perfis/3/anterior.png");
        when(usuarios.findById(3L)).thenReturn(Optional.of(conta));
        var arquivo = new MockMultipartFile("arquivo", "foto.png", "image/png", new byte[5 * 1024 * 1024 + 1]);
        var erro = assertThrows(IllegalArgumentException.class, () -> service(usuarios).atualizar(3L, arquivo));
        assertEquals("A imagem deve ter no máximo 5 MB.", erro.getMessage());
        assertEquals("/uploads/perfis/3/anterior.png", conta.getFotoPerfilUrl());
        verify(usuarios, never()).save(any(Usuario.class));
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
