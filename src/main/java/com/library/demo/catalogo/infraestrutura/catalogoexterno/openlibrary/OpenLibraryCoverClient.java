package com.library.demo.catalogo.infraestrutura.catalogoexterno.openlibrary;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.util.Iterator;
import java.util.regex.Pattern;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import com.library.demo.catalogo.aplicacao.dto.externo.CapaExternaResponse;
import com.library.demo.compartilhado.excecao.ExcecaoRecursoNaoEncontrado;
import com.library.demo.compartilhado.excecao.ExcecaoServicoExternoIndisponivel;

/** Baixa e valida capas sem aceitar endereços fornecidos pelo navegador. */
@Component
public class OpenLibraryCoverClient {

    private static final int TAMANHO_MAXIMO = 5 * 1024 * 1024;
    private static final long PIXELS_MAXIMOS = 40_000_000L;
    private static final int REDIRECIONAMENTOS_MAXIMOS = 3;
    private static final Pattern HOST_ESPELHO_ARCHIVE =
            Pattern.compile("ia[0-9]+\\.us\\.archive\\.org");

    private final RestClient cliente;
    private final PropriedadesOpenLibrary propriedades;

    public OpenLibraryCoverClient(
            @Qualifier("openLibraryCoverRestClient") RestClient cliente,
            PropriedadesOpenLibrary propriedades) {
        this.cliente = cliente;
        this.propriedades = propriedades;
    }

    public CapaExternaResponse baixar(String identificadorCapa) {
        try {
            URI origem = propriedades.getUrlCapas().resolve(
                    "/b/id/" + identificadorCapa + "-L.jpg?default=false");
            return baixar(origem, identificadorCapa, 0);
        } catch (RestClientException erro) {
            throw new ExcecaoServicoExternoIndisponivel(
                    "Não foi possível baixar a capa da Open Library.", erro);
        }
    }

    private CapaExternaResponse baixar(
            URI endereco,
            String identificadorCapa,
            int redirecionamentos) {
        return cliente.get()
                    .uri(endereco)
                    .accept(MediaType.IMAGE_JPEG)
                    .exchange((requisicao, resposta) -> {
                        if (resposta.getStatusCode().is3xxRedirection()) {
                            if (redirecionamentos >= REDIRECIONAMENTOS_MAXIMOS) {
                                throw new ExcecaoServicoExternoIndisponivel(
                                        "A capa excedeu o limite de redirecionamentos seguros.");
                            }
                            URI destino = validarRedirecionamento(
                                    endereco,
                                    resposta.getHeaders().getLocation());
                            return baixar(
                                    destino,
                                    identificadorCapa,
                                    redirecionamentos + 1);
                        }
                        validarResposta(resposta.getStatusCode().value());
                        MediaType tipo = resposta.getHeaders().getContentType();
                        if (tipo == null || !MediaType.IMAGE_JPEG.isCompatibleWith(tipo)) {
                            throw new ExcecaoServicoExternoIndisponivel(
                                    "A Open Library retornou um formato de capa inválido.");
                        }
                        if (resposta.getHeaders().getContentLength() > TAMANHO_MAXIMO) {
                            throw new ExcecaoServicoExternoIndisponivel(
                                    "A capa retornada excede o limite de 5 MB.");
                        }
                        byte[] conteudo = lerCapaLimitada(resposta.getBody());
                        validarDimensoes(conteudo);
                        return new CapaExternaResponse(
                                "open-library-" + identificadorCapa + ".jpg",
                                MediaType.IMAGE_JPEG_VALUE,
                                conteudo);
                    });
    }

    private URI validarRedirecionamento(URI origem, URI localizacao) {
        if (localizacao == null) {
            throw new ExcecaoServicoExternoIndisponivel(
                    "A Open Library retornou um redirecionamento de capa inválido.");
        }
        URI destino = origem.resolve(localizacao).normalize();
        String host = destino.getHost();
        boolean hostPermitido = "covers.openlibrary.org".equalsIgnoreCase(host)
                || "archive.org".equalsIgnoreCase(host)
                || host != null && HOST_ESPELHO_ARCHIVE.matcher(host).matches();
        if (!"https".equalsIgnoreCase(destino.getScheme())
                || destino.getUserInfo() != null
                || !hostPermitido) {
            throw new ExcecaoServicoExternoIndisponivel(
                    "A capa apontou para um endereço externo não permitido.");
        }
        return destino;
    }

    private void validarResposta(int status) {
        if (status == 404) {
            throw new ExcecaoRecursoNaoEncontrado(
                    "A capa selecionada não está mais disponível na Open Library.");
        }
        if (status < 200 || status >= 300) {
            throw new ExcecaoServicoExternoIndisponivel(
                    "A Open Library não respondeu ao buscar a capa.");
        }
    }

    private byte[] lerCapaLimitada(InputStream origem) throws IOException {
        if (origem == null) {
            throw new ExcecaoServicoExternoIndisponivel(
                    "A Open Library retornou uma capa vazia.");
        }
        try (InputStream conteudo = origem) {
            byte[] bytes = conteudo.readNBytes(TAMANHO_MAXIMO + 1);
            if (bytes.length == 0 || bytes.length > TAMANHO_MAXIMO) {
                throw new ExcecaoServicoExternoIndisponivel(
                        "A capa retornada pela Open Library é vazia ou excede 5 MB.");
            }
            return bytes;
        }
    }

    private void validarDimensoes(byte[] conteudo) throws IOException {
        try (ImageInputStream imagem = ImageIO.createImageInputStream(
                new ByteArrayInputStream(conteudo))) {
            if (imagem == null) {
                throw imagemInvalida();
            }
            Iterator<ImageReader> leitores = ImageIO.getImageReaders(imagem);
            if (!leitores.hasNext()) {
                throw imagemInvalida();
            }
            ImageReader leitor = leitores.next();
            try {
                leitor.setInput(imagem, true, true);
                String formato = leitor.getFormatName();
                if (!"JPEG".equalsIgnoreCase(formato)
                        && !"JPG".equalsIgnoreCase(formato)) {
                    throw imagemInvalida();
                }
                int largura = leitor.getWidth(0);
                int altura = leitor.getHeight(0);
                if (largura <= 0 || altura <= 0
                        || (long) largura * altura > PIXELS_MAXIMOS) {
                    throw new ExcecaoServicoExternoIndisponivel(
                            "A capa retornada possui dimensões inválidas.");
                }
            } finally {
                leitor.dispose();
            }
        }
    }

    private ExcecaoServicoExternoIndisponivel imagemInvalida() {
        return new ExcecaoServicoExternoIndisponivel(
                "A capa retornada não contém uma imagem válida.");
    }
}
