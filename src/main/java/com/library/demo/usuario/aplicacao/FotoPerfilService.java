package com.library.demo.usuario.aplicacao;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Iterator;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import com.library.demo.configuracao.PropriedadesUpload;
import com.library.demo.compartilhado.excecao.ExcecaoRecursoNaoEncontrado;
import com.library.demo.usuario.dominio.Usuario;
import com.library.demo.usuario.persistencia.UsuarioRepository;

/** Armazena um avatar normalizado e isolado no diretório do próprio usuário. */
@Service
public class FotoPerfilService {

    private static final Logger LOG = LoggerFactory.getLogger(FotoPerfilService.class);
    private static final long TAMANHO_MAXIMO = 5L * 1024 * 1024;
    private static final int DIMENSAO_MAXIMA = 6000;
    private static final long PIXELS_MAXIMOS = 25_000_000L;
    private static final int TAMANHO_SAIDA = 512;
    private static final Set<String> TIPOS_PERMITIDOS = Set.of(
            "image/png", "image/jpeg");

    private final UsuarioRepository usuarios;
    private final Path diretorioPerfis;

    public FotoPerfilService(
            UsuarioRepository usuarios,
            PropriedadesUpload propriedadesUpload) {
        this.usuarios = usuarios;
        this.diretorioPerfis = propriedadesUpload.getDiretorio()
                .resolve("perfis")
                .toAbsolutePath()
                .normalize();
    }

    /** Valida, recorta ao centro como proteção adicional e grava um PNG 512x512. */
    @Transactional
    public Usuario atualizar(Long usuarioId, MultipartFile arquivo) {
        Usuario usuario = buscarUsuario(usuarioId);
        BufferedImage original = lerImagem(arquivo);
        BufferedImage avatar = normalizar(original);

        Path diretorioUsuario = diretorioDoUsuario(usuarioId);
        String nomeArquivo = UUID.randomUUID() + ".png";
        Path destino = resolverSeguro(diretorioUsuario, nomeArquivo);
        Path temporario = resolverSeguro(diretorioUsuario, nomeArquivo + ".tmp");

        try {
            Files.createDirectories(diretorioUsuario);
            if (!ImageIO.write(avatar, "png", temporario.toFile())) {
                throw new IOException("Codificador PNG indisponível.");
            }
            Files.move(temporario, destino, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException erro) {
            removerSilenciosamente(temporario);
            throw new IllegalStateException(
                    "Não foi possível armazenar a foto de perfil.", erro);
        }

        String fotoAnterior = usuario.getFotoPerfilUrl();
        String novaUrl = "/uploads/perfis/" + usuarioId + "/" + nomeArquivo;
        removerEmRollback(destino);
        usuario.setFotoPerfilUrl(novaUrl);
        Usuario salvo;
        try {
            salvo = usuarios.save(usuario);
        } catch (RuntimeException erro) {
            if (!TransactionSynchronizationManager.isSynchronizationActive()) {
                removerSilenciosamente(destino);
            }
            throw erro;
        }
        removerDepoisDoCommit(fotoAnterior);
        return salvo;
    }

    /** Remove apenas o upload personalizado; a foto do Google volta a ser o fallback. */
    @Transactional
    public Usuario remover(Long usuarioId) {
        Usuario usuario = buscarUsuario(usuarioId);
        String fotoAnterior = usuario.getFotoPerfilUrl();
        usuario.setFotoPerfilUrl(null);
        Usuario salvo = usuarios.save(usuario);
        removerDepoisDoCommit(fotoAnterior);
        return salvo;
    }

    private Usuario buscarUsuario(Long usuarioId) {
        if (usuarioId == null) {
            throw new IllegalArgumentException("Usuário autenticado inválido.");
        }
        return usuarios.findById(usuarioId)
                .orElseThrow(() -> new ExcecaoRecursoNaoEncontrado(
                        "O usuário autenticado não foi encontrado."));
    }

    private BufferedImage lerImagem(MultipartFile arquivo) {
        if (arquivo == null || arquivo.isEmpty()) {
            throw new IllegalArgumentException("Selecione uma imagem para o perfil.");
        }
        if (arquivo.getSize() > TAMANHO_MAXIMO) {
            throw new IllegalArgumentException("A imagem deve ter no máximo 5 MB.");
        }
        String tipo = arquivo.getContentType() == null
                ? ""
                : arquivo.getContentType().toLowerCase(Locale.ROOT);
        if (!TIPOS_PERMITIDOS.contains(tipo)) {
            throw new IllegalArgumentException("Use uma imagem PNG ou JPG.");
        }

        try (InputStream conteudo = arquivo.getInputStream();
                ImageInputStream fluxo = ImageIO.createImageInputStream(conteudo)) {
            if (fluxo == null) {
                throw new IllegalArgumentException(
                        "O conteúdo enviado não é uma imagem válida.");
            }
            Iterator<ImageReader> leitores = ImageIO.getImageReaders(fluxo);
            if (!leitores.hasNext()) {
                throw new IllegalArgumentException(
                        "O conteúdo enviado não é uma imagem válida.");
            }

            ImageReader leitor = leitores.next();
            try {
                leitor.setInput(fluxo, true, true);
                validarFormatoReal(tipo, leitor.getFormatName());
                validarDimensoes(leitor.getWidth(0), leitor.getHeight(0));
                BufferedImage imagem = leitor.read(0);
                if (imagem == null) {
                    throw new IllegalArgumentException(
                            "O conteúdo enviado não é uma imagem válida.");
                }
                return imagem;
            } finally {
                leitor.dispose();
            }
        } catch (IOException erro) {
            throw new IllegalArgumentException("Não foi possível ler a imagem.", erro);
        }
    }

    private void validarFormatoReal(String tipoInformado, String formatoReal) {
        String formato = formatoReal == null
                ? ""
                : formatoReal.toLowerCase(Locale.ROOT);
        boolean corresponde = "image/png".equals(tipoInformado)
                ? "png".equals(formato)
                : "jpeg".equals(formato) || "jpg".equals(formato);
        if (!corresponde) {
            throw new IllegalArgumentException(
                    "O conteúdo do arquivo não corresponde ao formato informado.");
        }
    }

    private void validarDimensoes(int largura, int altura) {
        if (largura < 1 || altura < 1
                || largura > DIMENSAO_MAXIMA
                || altura > DIMENSAO_MAXIMA
                || (long) largura * altura > PIXELS_MAXIMOS) {
            throw new IllegalArgumentException(
                    "A imagem possui dimensões muito grandes.");
        }
    }

    private BufferedImage normalizar(BufferedImage original) {
        int lado = Math.min(original.getWidth(), original.getHeight());
        int x = (original.getWidth() - lado) / 2;
        int y = (original.getHeight() - lado) / 2;
        BufferedImage resultado = new BufferedImage(
                TAMANHO_SAIDA, TAMANHO_SAIDA, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = resultado.createGraphics();
        try {
            graphics.setRenderingHint(
                    RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            graphics.setRenderingHint(
                    RenderingHints.KEY_RENDERING,
                    RenderingHints.VALUE_RENDER_QUALITY);
            graphics.drawImage(
                    original,
                    0, 0, TAMANHO_SAIDA, TAMANHO_SAIDA,
                    x, y, x + lado, y + lado,
                    null);
        } finally {
            graphics.dispose();
        }
        return resultado;
    }

    private Path diretorioDoUsuario(Long usuarioId) {
        return resolverSeguro(diretorioPerfis, String.valueOf(usuarioId));
    }

    private Path resolverSeguro(Path base, String nome) {
        Path caminho = base.resolve(nome).normalize();
        if (!caminho.startsWith(base)) {
            throw new IllegalArgumentException("Destino de foto de perfil inválido.");
        }
        return caminho;
    }

    private void removerEmRollback(Path arquivo) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {
                    @Override
                    public void afterCompletion(int status) {
                        if (status != STATUS_COMMITTED) {
                            removerSilenciosamente(arquivo);
                        }
                    }
                });
    }

    private void removerDepoisDoCommit(String url) {
        Path arquivo = caminhoDaUrl(url);
        if (arquivo == null) {
            return;
        }
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            removerSilenciosamente(arquivo);
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {
                    @Override
                    public void afterCommit() {
                        removerSilenciosamente(arquivo);
                    }
                });
    }

    private Path caminhoDaUrl(String url) {
        String prefixo = "/uploads/perfis/";
        if (url == null || !url.startsWith(prefixo)) {
            return null;
        }
        Path caminho = diretorioPerfis.resolve(url.substring(prefixo.length()))
                .normalize();
        return caminho.startsWith(diretorioPerfis) ? caminho : null;
    }

    private void removerSilenciosamente(Path arquivo) {
        if (arquivo == null) {
            return;
        }
        try {
            Files.deleteIfExists(arquivo);
        } catch (IOException erro) {
            LOG.warn("Não foi possível remover a foto de perfil {}", arquivo, erro);
        }
    }
}
