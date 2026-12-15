package com.library.demo.acervo.unitario;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import com.library.demo.acervo.capa.ArmazenamentoCapaService;
import com.library.demo.configuracao.PropriedadesUpload;
import com.library.demo.suporte.ImagensTeste;

/** Contratos de entrada, saída e compensação das capas, em diretório descartável. */
class ArmazenamentoCapaServiceTest {
    @TempDir Path diretorio;

    @AfterEach
    void encerrarSincronizacao() {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }

    @ParameterizedTest
    @CsvSource({"png, PNG, image/png", "jpg, jpeg, image/jpeg"})
    void normalizaConteudoENaoUsaCaminhoInformado(String formato, String extensao, String mime) throws Exception {
        byte[] original = ImagensTeste.imagem(formato, 9, 6);
        byte[] sufixo = "<script>conteudo-extra</script>".getBytes(StandardCharsets.UTF_8);
        byte[] enviado = Arrays.copyOf(original, original.length + sufixo.length);
        System.arraycopy(sufixo, 0, enviado, original.length, sufixo.length);
        String nome = service().salvar(new MockMultipartFile("capa", "../../capa." + extensao, mime, enviado));

        assertTrue(nome.matches("[a-f0-9-]{36}\\.(png|jpeg)"));
        byte[] salvo = Files.readAllBytes(diretorio.resolve(nome));
        assertFalse(new String(salvo, StandardCharsets.ISO_8859_1).contains("<script>"));
        var imagem = ImageIO.read(diretorio.resolve(nome).toFile());
        assertEquals(9, imagem.getWidth());
        assertEquals(6, imagem.getHeight());
    }

    @ParameterizedTest
    @CsvSource({"5001,1", "4000,3001"})
    void recusaDimensoesAntesDeDecodificarOuGravar(int largura, int altura) throws Exception {
        var arquivo = new MockMultipartFile("capa", "capa.png", "image/png", ImagensTeste.cabecalhoPng(largura, altura));
        var erro = assertThrows(IllegalArgumentException.class, () -> service().salvar(arquivo));
        assertEquals("A capa possui dimensões muito grandes.", erro.getMessage());
        assertVazio();
    }

    @Test
    void aceitaLimiteLateralSemRedimensionar() throws Exception {
        var arquivo = new MockMultipartFile("capa", "capa.png", "image/png", ImagensTeste.imagem("png", 5000, 1));
        var nome = service().salvar(arquivo);
        assertEquals(5000, ImageIO.read(diretorio.resolve(nome).toFile()).getWidth());
    }

    @Test
    void recusaFormatoRealDiferenteDoMime() throws Exception {
        var arquivo = new MockMultipartFile("capa", "capa.jpg", "image/jpeg", ImagensTeste.imagem("png", 1, 1));
        var erro = assertThrows(IllegalArgumentException.class, () -> service().salvar(arquivo));
        assertEquals("O conteúdo enviado não é uma imagem válida.", erro.getMessage());
        assertVazio();
    }

    @Test
    void confereBytesReaisMesmoSeTamanhoInformadoForMenor() {
        var arquivo = new MockMultipartFile("capa", "capa.png", "image/png", new byte[5 * 1024 * 1024 + 1]) {
            @Override public long getSize() { return 1; }
        };
        var erro = assertThrows(IllegalArgumentException.class, () -> service().salvar(arquivo));
        assertEquals("A capa deve possuir no máximo 5 MB.", erro.getMessage());
        assertVazio();
    }

    @Test
    void capaExternaContinuaExigindoJpegENormalizacao() throws Exception {
        var service = service();
        String nome = service.salvarCapaExterna(ImagensTeste.imagem("jpg", 7, 5), "capa.jpeg", "image/jpeg");
        assertTrue(nome.endsWith(".jpg"));
        assertEquals(7, ImageIO.read(diretorio.resolve(nome).toFile()).getWidth());
        assertThrows(IllegalArgumentException.class,
                () -> service.salvarCapaExterna(ImagensTeste.imagem("png", 1, 1), "capa.jpg", "image/jpeg"));
        assertThrows(IllegalArgumentException.class,
                () -> service.salvarCapaExterna(ImagensTeste.imagem("jpg", 1, 1), "capa.png", "image/jpeg"));
    }

    @ParameterizedTest
    @org.junit.jupiter.params.provider.ValueSource(booleans = {true, false})
    void compensacaoDependeDoResultadoDaTransacao(boolean commit) throws Exception {
        var service = service();
        Path antiga = diretorio.resolve("anterior.png");
        Files.write(antiga, ImagensTeste.imagem("png", 1, 1));
        TransactionSynchronizationManager.initSynchronization();
        String nova = service.salvar(new MockMultipartFile("capa", "nova.png", "image/png", ImagensTeste.imagem("png", 2, 2)));
        service.removerDepoisDoCommit("anterior.png");
        assertTrue(Files.exists(antiga));
        for (var sincronizacao : TransactionSynchronizationManager.getSynchronizations()) {
            if (commit) sincronizacao.afterCommit();
            sincronizacao.afterCompletion(commit ? TransactionSynchronization.STATUS_COMMITTED : TransactionSynchronization.STATUS_ROLLED_BACK);
        }
        assertEquals(!commit, Files.exists(antiga));
        assertEquals(commit, Files.exists(diretorio.resolve(nova)));
    }

    private ArmazenamentoCapaService service() {
        var props = new PropriedadesUpload();
        props.setDiretorio(diretorio);
        return new ArmazenamentoCapaService(props);
    }

    private void assertVazio() {
        try (var arquivos = Files.list(diretorio)) { assertEquals(0, arquivos.count()); }
        catch (java.io.IOException erro) { throw new java.io.UncheckedIOException(erro); }
    }
}
