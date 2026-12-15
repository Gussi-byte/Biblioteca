package com.library.demo.compartilhado.imagem;

import static org.junit.jupiter.api.Assertions.*;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import com.library.demo.suporte.ImagensTeste;

/** Verifica a inspeção antes da alocação, sem simular imagens gigantes na memória. */
class LeitorImagemTest {
    @ParameterizedTest
    @CsvSource({"4000,3000,5000,12000000", "5000,5000,6000,25000000", "8000,5000,2147483647,40000000"})
    void aceitaLimitesInclusivosSemDecodificar(int largura, int altura, int lateral, long pixels) throws Exception {
        byte[] cabecalho = ImagensTeste.cabecalhoPng(largura, altura);
        var politica = new PoliticaLeituraImagem(Set.of("png"), lateral, pixels);
        assertDoesNotThrow(() -> LeitorImagem.validarCabecalho(new ByteArrayInputStream(cabecalho), politica));
    }

    @ParameterizedTest
    @CsvSource({"5001,1,5000,12000000", "4000,3001,5000,12000000", "6001,1,6000,25000000",
            "5000,5001,6000,25000000", "8000,5001,2147483647,40000000", "50000,50000,2147483647,2000000000"})
    void recusaAntesDaDecodificacaoInclusiveProdutoMaiorQueInt(int largura, int altura, int lateral, long pixels) throws Exception {
        var politica = new PoliticaLeituraImagem(Set.of("png"), lateral, pixels);
        var erro = assertThrows(LeitorImagem.ImagemInvalidaException.class,
                () -> LeitorImagem.decodificar(new ByteArrayInputStream(ImagensTeste.cabecalhoPng(largura, altura)), politica));
        assertEquals(LeitorImagem.Motivo.DIMENSOES, erro.motivo());
    }

    @ParameterizedTest
    @ValueSource(strings = {"png", "jpg"})
    void decodificaImagemDeFormatoPermitido(String formato) throws Exception {
        var politica = new PoliticaLeituraImagem(Set.of("png", "jpg", "jpeg"), 6000, 25000000);
        var imagem = LeitorImagem.decodificar(new ByteArrayInputStream(ImagensTeste.imagem(formato, 8, 4)), politica);
        assertEquals(8, imagem.getWidth());
        assertEquals(4, imagem.getHeight());
    }

    @Test
    void distingueConteudoSemLeitorDeFormatoNaoPermitido() throws Exception {
        var politica = new PoliticaLeituraImagem(Set.of("jpeg", "jpg"), 5000, 12000000);
        var semLeitor = assertThrows(LeitorImagem.ImagemInvalidaException.class,
                () -> LeitorImagem.decodificar(new ByteArrayInputStream(new byte[]{1, 2, 3}), politica));
        assertEquals(LeitorImagem.Motivo.CONTEUDO, semLeitor.motivo());
        var formato = assertThrows(LeitorImagem.ImagemInvalidaException.class,
                () -> LeitorImagem.decodificar(new ByteArrayInputStream(ImagensTeste.imagem("png", 1, 1)), politica));
        assertEquals(LeitorImagem.Motivo.FORMATO, formato.motivo());
    }

    @Test
    void inspecaoNaoSubstituiDecodificacaoDeConteudoTruncado() throws Exception {
        byte[] cabecalho = Arrays.copyOf(ImagensTeste.imagem("png", 1, 1), 33);
        var politica = new PoliticaLeituraImagem(Set.of("png"), 5000, 12000000);
        LeitorImagem.validarCabecalho(new ByteArrayInputStream(cabecalho), politica);
        assertThrows(IOException.class, () -> LeitorImagem.decodificar(new ByteArrayInputStream(cabecalho), politica));
    }

    @Test
    void politicaNaoMudaQuandoColecaoOriginalEModificada() {
        var formatos = new HashSet<>(Set.of("png"));
        var politica = new PoliticaLeituraImagem(formatos, 5000, 12000000);
        formatos.add("gif");
        assertEquals(Set.of("png"), politica.formatosPermitidos());
        assertThrows(UnsupportedOperationException.class, () -> politica.formatosPermitidos().add("gif"));
    }
}
