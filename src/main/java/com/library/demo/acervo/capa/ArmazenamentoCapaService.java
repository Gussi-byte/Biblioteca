package com.library.demo.acervo.capa;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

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
            ".jpg", ".jpeg", ".png", ".gif", ".webp", ".avif");

    private final Path diretorioCapas;

    public ArmazenamentoCapaService(PropriedadesUpload propriedadesUpload) {
        this.diretorioCapas = propriedadesUpload.getDiretorio();
    }

    public String salvar(MultipartFile arquivo) {
        validarImagem(arquivo);
        String extensao = obterExtensao(arquivo);
        String nomeSeguro = UUID.randomUUID() + extensao;
        Path destino = resolver(nomeSeguro);

        try (InputStream conteudo = arquivo.getInputStream()) {
            Files.createDirectories(diretorioCapas);
            Files.copy(conteudo, destino);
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
                || conteudo.length > 5 * 1024 * 1024) {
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

        String nomeSeguro = UUID.randomUUID() + ".jpg";
        Path destino = resolver(nomeSeguro);
        try (InputStream origem = new ByteArrayInputStream(conteudo)) {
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

    private void validarImagem(MultipartFile arquivo) {
        String tipo = arquivo.getContentType();
        if (tipo == null
                || !tipo.toLowerCase(Locale.ROOT).startsWith("image/")) {
            throw new IllegalArgumentException(
                    "O arquivo da capa deve ser uma imagem.");
        }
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
