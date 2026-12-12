package com.library.demo.catalogo.unitario;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import com.library.demo.catalogo.infraestrutura.catalogoexterno.openlibrary.OpenLibraryCoverClient;
import com.library.demo.catalogo.infraestrutura.catalogoexterno.openlibrary.PropriedadesOpenLibrary;
import com.library.demo.compartilhado.excecao.ExcecaoServicoExternoIndisponivel;
import com.library.demo.suporte.ImagensTeste;

/** Inspeção da capa recebida com transporte simulado; a normalização ocorre no armazenamento. */
class OpenLibraryCoverClientTest {
    private MockRestServiceServer servidor;
    private OpenLibraryCoverClient cliente;

    @BeforeEach
    void preparar() {
        var builder = RestClient.builder();
        servidor = MockRestServiceServer.bindTo(builder).build();
        cliente = new OpenLibraryCoverClient(builder.build(), new PropriedadesOpenLibrary());
    }

    @ParameterizedTest
    @CsvSource({"8000,5000", "5001,1"})
    void inspecaoMantemLimiteDeQuarentaMegapixelsSemDecodificar(int largura, int altura) throws Exception {
        byte[] bytes = ImagensTeste.cabecalhoJpeg(largura, altura);
        responder(bytes);
        var resposta = cliente.baixar("321");
        assertArrayEquals(bytes, resposta.conteudo());
        servidor.verify();
    }

    @Test
    void recusaCabecalhoAcimaDoLimite() throws Exception {
        responder(ImagensTeste.cabecalhoJpeg(8000, 5001));
        var erro = assertThrows(ExcecaoServicoExternoIndisponivel.class, () -> cliente.baixar("321"));
        assertEquals("A capa retornada possui dimensões inválidas.", erro.getMessage());
        servidor.verify();
    }

    @Test
    void recusaPngDisfarcadoComoJpeg() throws Exception {
        responder(ImagensTeste.imagem("png", 1, 1));
        var erro = assertThrows(ExcecaoServicoExternoIndisponivel.class, () -> cliente.baixar("321"));
        assertEquals("A capa retornada não contém uma imagem válida.", erro.getMessage());
        servidor.verify();
    }

    @Test
    void recusaRespostaVazia() {
        responder(new byte[0]);
        assertThrows(ExcecaoServicoExternoIndisponivel.class, () -> cliente.baixar("321"));
        servidor.verify();
    }

    @Test
    void limitaCorpoMesmoSemContentLength() {
        servidor.expect(r -> assertEquals("covers.openlibrary.org", r.getURI().getHost()))
                .andRespond(r -> {
                    var resposta = new org.springframework.mock.http.client.MockClientHttpResponse(
                            new byte[5 * 1024 * 1024 + 1], HttpStatus.OK);
                    resposta.getHeaders().setContentType(MediaType.IMAGE_JPEG);
                    resposta.getHeaders().remove("Content-Length");
                    return resposta;
                });
        var erro = assertThrows(ExcecaoServicoExternoIndisponivel.class, () -> cliente.baixar("321"));
        assertEquals("A capa retornada pela Open Library é vazia ou excede 5 MB.", erro.getMessage());
        servidor.verify();
    }

    @Test
    void naoSegueRedirecionamentoParaEnderecoNaoPermitido() {
        servidor.expect(r -> assertEquals("covers.openlibrary.org", r.getURI().getHost()))
                .andRespond(withStatus(HttpStatus.FOUND).location(java.net.URI.create("https://localhost/privado")));
        assertThrows(ExcecaoServicoExternoIndisponivel.class, () -> cliente.baixar("321"));
        servidor.verify();
    }

    private void responder(byte[] bytes) {
        servidor.expect(r -> assertEquals("/b/id/321-L.jpg", r.getURI().getPath()))
                .andRespond(withSuccess(bytes, MediaType.IMAGE_JPEG));
    }
}
