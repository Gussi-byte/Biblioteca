package com.library.demo.acervo.capa;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Iterator;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import com.library.demo.configuracao.PropriedadesUpload;

/** Armazena capas e sincroniza sua remocao com a transacao do banco. */
@Service
public class ArmazenamentoCapaService {

    private static final Logger LOG =
            LoggerFactory.getLogger(ArmazenamentoCapaService.class);
    private static final Set<String> EXTENSOES_PERMITIDAS = Set.of(
            ".jpg", ".jpeg", ".png");
    private static final long TAMANHO_MAXIMO = 5L * 1024 * 1024;
    private static final int DIMENSAO_MAXIMA = 5_000;
    private static final long PIXELS_MAXIMOS = 12_000_000L;

    private final Path diretorioCapas;

    public ArmazenamentoCapaService(PropriedadesUpload propriedadesUpload) {
        this.diretorioCapas = propriedadesUpload.getDiretorio();
    }

    public String salvar(MultipartFile arquivo) {
        String extensao = obterExtensao(arquivo);
        byte[] conteudo = normalizarImagem(arquivo, extensao);
        String nomeSeguro = UUID.randomUUID() + extensao;
        Path destino = resolver(nomeSeguro);

        try (InputStream origem = new ByteArrayInputStream(conteudo)) {
            Files.createDirectories(diretorioCapas);
            Files.copy(origem, destino);
        } catch (IOException erro) {
            throw new IllegalStateException(
                    "Erro ao armazenar a capa da obra.", erro);
        }

        removerEmCasoDeRollback(nomeSeguro);
        return nomeSeguro;
    }

    public String salvarCapaExterna(
            byte[] conteudo,
            String nomeOriginal,
            String tipoConteudo) {
        if (conteudo == null || conteudo.length == 0
                || conteudo.length > TAMANHO_MAXIMO) {
            throw new IllegalArgumentException(
                    "A capa externa deve possuir no máximo 5 MB.");
        }
        if (tipoConteudo == null
                || !tipoConteudo.toLowerCase(Locale.ROOT).equals("image/jpeg")) {
            throw new IllegalArgumentException(
                    "A capa externa deve ser uma imagem JPEG.");
        }
        String extensao = obterExtensao(nomeOriginal);
        if (!".jpg".equals(extensao) && !".jpeg".equals(extensao)) {
            throw new IllegalArgumentException(
                    "A capa externa deve usar a extensão JPG.");
        }

        byte[] normalizada = normalizarImagem(conteudo, "image/jpeg", extensao);
        String nomeSeguro = UUID.randomUUID() + ".jpg";
        Path destino = resolver(nomeSeguro);
        try (InputStream origem = new ByteArrayInputStream(normalizada)) {
            Files.createDirectories(diretorioCapas);
            Files.copy(origem, destino);
        } catch (IOException erro) {
            throw new IllegalStateException(
                    "Erro ao armazenar a capa externa.", erro);
        }
        removerEmCasoDeRollback(nomeSeguro);
        return nomeSeguro;
    }

    public void removerDepoisDoCommit(String nomeArquivo) {
        if (nomeArquivo == null || nomeArquivo.isBlank()) {
            return;
        }
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            removerSilenciosamente(nomeArquivo);
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {
                    @Override
                    public void afterCommit() {
                        removerSilenciosamente(nomeArquivo);
                    }
                });
    }

    private byte[] normalizarImagem(MultipartFile arquivo, String extensao) {
        if (arquivo == null || arquivo.isEmpty()) {
            throw new IllegalArgumentException("Selecione uma imagem para a capa.");
        }
        if (arquivo.getSize() > TAMANHO_MAXIMO) {
            throw new IllegalArgumentException(
                    "A capa deve possuir no máximo 5 MB.");
        }
        String tipo = arquivo.getContentType();
        try {
            return normalizarImagem(arquivo.getBytes(), tipo, extensao);
        } catch (IOException erro) {
            throw new IllegalArgumentException(
                    "Não foi possível ler a imagem da capa.", erro);
        }
    }

    private byte[] normalizarImagem(
            byte[] conteudo,
            String tipoConteudo,
            String extensao) {
        if (conteudo == null || conteudo.length == 0
                || conteudo.length > TAMANHO_MAXIMO) {
            throw new IllegalArgumentException(
                    "A capa deve possuir no máximo 5 MB.");
        }
        String tipo = tipoConteudo == null
                ? ""
                : tipoConteudo.toLowerCase(Locale.ROOT);
        boolean png = ".png".equals(extensao) && "image/png".equals(tipo);
        boolean jpeg = (".jpg".equals(extensao) || ".jpeg".equals(extensao))
                && "image/jpeg".equals(tipo);
        if (!png && !jpeg) {
            throw new IllegalArgumentException(
                    "Use uma capa PNG ou JPG compatível com o formato informado.");
        }

        try (ImageInputStream fluxo = ImageIO.createImageInputStream(
                new ByteArrayInputStream(conteudo))) {
            if (fluxo == null) {
                throw imagemInvalida();
            }
            Iterator<ImageReader> leitores = ImageIO.getImageReaders(fluxo);
            if (!leitores.hasNext()) {
                throw imagemInvalida();
            }
            ImageReader leitor = leitores.next();
            try {
                leitor.setInput(fluxo, true, true);
                String formato = leitor.getFormatName().toLowerCase(Locale.ROOT);
                boolean formatoCorreto = png
                        ? "png".equals(formato)
                        : "jpeg".equals(formato) || "jpg".equals(formato);
                if (!formatoCorreto) {
                    throw imagemInvalida();
                }
                int largura = leitor.getWidth(0);
                int altura = leitor.getHeight(0);
                validarDimensoes(largura, altura);
                BufferedImage imagem = leitor.read(0);
                if (imagem == null) {
                    throw imagemInvalida();
                }
                return reencodar(imagem, png ? "png" : "jpg");
            } finally {
                leitor.dispose();
            }
        } catch (IOException erro) {
            throw new IllegalArgumentException(
                    "O conteúdo enviado não é uma imagem válida.", erro);
        }
    }

    private void validarDimensoes(int largura, int altura) {
        if (largura < 1 || altura < 1
                || largura > DIMENSAO_MAXIMA
                || altura > DIMENSAO_MAXIMA
                || (long) largura * altura > PIXELS_MAXIMOS) {
            throw new IllegalArgumentException(
                    "A capa possui dimensões muito grandes.");
        }
    }

    private byte[] reencodar(BufferedImage original, String formato)
            throws IOException {
        BufferedImage imagem = original;
        if ("jpg".equals(formato)) {
            imagem = new BufferedImage(
                    original.getWidth(),
                    original.getHeight(),
                    BufferedImage.TYPE_INT_RGB);
            Graphics2D graficos = imagem.createGraphics();
            try {
                graficos.setColor(Color.WHITE);
                graficos.fillRect(0, 0, imagem.getWidth(), imagem.getHeight());
                graficos.drawImage(original, 0, 0, null);
            } finally {
                graficos.dispose();
            }
        }

        try (ByteArrayOutputStream saida = new ByteArrayOutputStream()) {
            if (!ImageIO.write(imagem, formato, saida)) {
                throw imagemInvalida();
            }
            byte[] normalizada = saida.toByteArray();
            if (normalizada.length == 0 || normalizada.length > TAMANHO_MAXIMO) {
                throw new IllegalArgumentException(
                        "A capa normalizada deve possuir no máximo 5 MB.");
            }
            return normalizada;
        }
    }

    private IllegalArgumentException imagemInvalida() {
        return new IllegalArgumentException(
                "O conteúdo enviado não é uma imagem válida.");
    }

    private String obterExtensao(MultipartFile arquivo) {
        String original = Optional.ofNullable(arquivo.getOriginalFilename())
                .orElse("");
        return obterExtensao(original);
    }

    private String obterExtensao(String original) {
        String nomeNormalizado = original.replace('\\', '/');
        String nomeBase = nomeNormalizado.substring(
                nomeNormalizado.lastIndexOf('/') + 1);
        int indiceExtensao = nomeBase.lastIndexOf('.');
        String extensao = indiceExtensao >= 0
                ? nomeBase.substring(indiceExtensao).toLowerCase(Locale.ROOT)
                : "";
        if (!EXTENSOES_PERMITIDAS.contains(extensao)) {
            throw new IllegalArgumentException("Formato de capa não permitido.");
        }
        return extensao;
    }

    private Path resolver(String nomeArquivo) {
        Path caminho = diretorioCapas.resolve(nomeArquivo).normalize();
        if (!caminho.startsWith(diretorioCapas)) {
            throw new IllegalArgumentException(
                    "Nome de arquivo de capa inválido.");
        }
        return caminho;
    }

    private void removerEmCasoDeRollback(String nomeArquivo) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {
                    @Override
                    public void afterCompletion(int status) {
                        if (status != STATUS_COMMITTED) {
                            removerSilenciosamente(nomeArquivo);
                        }
                    }
                });
    }

    private void removerSilenciosamente(String nomeArquivo) {
        try {
            Files.deleteIfExists(resolver(nomeArquivo));
        } catch (IOException | IllegalArgumentException erro) {
            LOG.warn("Não foi possível remover a capa {}", nomeArquivo, erro);
        }
    }
}
