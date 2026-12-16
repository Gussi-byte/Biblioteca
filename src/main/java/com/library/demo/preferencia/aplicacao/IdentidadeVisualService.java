package com.library.demo.preferencia.aplicacao;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import com.library.demo.biblioteca.dominio.Biblioteca;
import com.library.demo.biblioteca.aplicacao.ServicoBibliotecaAtual;
import com.library.demo.configuracao.PropriedadesUpload;
import com.library.demo.preferencia.aplicacao.dto.IdentidadeVisualAtualizacaoRequest;
import com.library.demo.preferencia.aplicacao.dto.ImagemMarcaAtualizacaoRequest;
import com.library.demo.preferencia.aplicacao.dto.IdentidadeVisualResponse;
import com.library.demo.preferencia.dominio.DestinoImagemMarca;
import com.library.demo.preferencia.dominio.ImagemMarca;
import com.library.demo.preferencia.persistencia.ImagemMarcaRepository;

/** Persiste a galeria da marca e resolve a imagem aplicada em cada área. */
@Service
public class IdentidadeVisualService {

    private static final long TAMANHO_MAXIMO = 2L * 1024 * 1024;
    private static final Set<String> EFEITOS = Set.of(
            "none", "soft-shadow", "monochrome");
    private static final Set<String> FORMATOS = Set.of(
            "free", "horizontal", "square", "circle");
    private static final Set<String> TAMANHOS = Set.of(
            "compact", "standard", "large");
    private static final Map<String, String> RECURSOS_PADRAO = Map.of(
            "generica", "/img/logo_generica.png");

    private final ImagemMarcaRepository imagens;
    private final ServicoBibliotecaAtual bibliotecaAtual;
    private final Path diretorio;

    public IdentidadeVisualService(
            ImagemMarcaRepository imagens,
            ServicoBibliotecaAtual bibliotecaAtual,
            PropriedadesUpload propriedadesUpload) {
        this.imagens = imagens;
        this.bibliotecaAtual = bibliotecaAtual;
        this.diretorio = propriedadesUpload.getDiretorio()
                .resolve("branding")
                .toAbsolutePath()
                .normalize();
    }

    @Transactional(readOnly = true)
    public IdentidadeVisualResponse obter() {
        Biblioteca biblioteca = bibliotecaAtual.obter();
        return IdentidadeVisualResponse.de(galeriaComPadroes(
                imagens.findAllByBiblioteca_Id(biblioteca.getId())), urlPadrao(biblioteca));
    }

    @Transactional
    public IdentidadeVisualResponse atualizar(
            IdentidadeVisualAtualizacaoRequest dados,
            Map<String, MultipartFile> arquivos) {
        if (dados == null) {
            throw new IllegalArgumentException("Informe as imagens da identidade visual.");
        }
        List<ImagemMarcaAtualizacaoRequest> dadosImagens = dados.imagens();
        if (dadosImagens == null) {
            throw new IllegalArgumentException("Informe as imagens da identidade visual.");
        }
        validarConjunto(dadosImagens);
        Map<String, MultipartFile> arquivosRecebidos = arquivos == null
                ? Map.of()
                : arquivos;
        Biblioteca biblioteca = bibliotecaAtual.obter();

        Map<String, ImagemMarca> existentes = new HashMap<>();
        for (ImagemMarca imagemExistente
                : imagens.findAllByBiblioteca_Id(biblioteca.getId())) {
            if (imagemExistente == null) continue;
            String idExistente = imagemExistente.getId();
            if (idExistente != null) existentes.put(idExistente, imagemExistente);
        }
        List<ImagemMarca> atualizadas = new ArrayList<>();
        Set<String> idsRecebidos = new HashSet<>();

        for (ImagemMarcaAtualizacaoRequest dadosImagem : dadosImagens) {
            String id = validarId(dadosImagem.id());
            idsRecebidos.add(id);
            ImagemMarca existente = existentes.get(id);
            ImagemMarca imagem = existente == null
                    ? new ImagemMarca(biblioteca, id)
                    : existente;
            String recursoPadrao = normalizarVazio(dadosImagem.recursoPadrao());
            String url;

            if (recursoPadrao != null) {
                url = validarRecursoPadrao(id, recursoPadrao);
                if (existente != null) {
                    removerDepoisDaTransacao(existente.getUrl(), true);
                }
            } else {
                MultipartFile arquivo = arquivosRecebidos.get(id);
                if (arquivo != null && !arquivo.isEmpty()) {
                    String urlAnterior = existente == null ? null : existente.getUrl();
                    url = salvarArquivo(arquivo, biblioteca);
                    removerDepoisDaTransacao(url, false);
                    removerDepoisDaTransacao(urlAnterior, true);
                } else if (existente != null && ehUpload(existente.getUrl())) {
                    url = existente.getUrl();
                } else {
                    throw new IllegalArgumentException(
                            "Envie o arquivo da imagem personalizada.");
                }
            }

            imagem.atualizar(
                    dadosImagem.nome().trim(),
                    url,
                    recursoPadrao,
                    normalizarVazio(dadosImagem.textoAlternativo()),
                    validarOpcao(dadosImagem.efeito(), EFEITOS, "efeito"),
                    validarOpcao(dadosImagem.formatoRecorte(), FORMATOS, "formato"),
                    normalizarVazio(dadosImagem.metadados()),
                    !RECURSOS_PADRAO.containsKey(id),
                    validarTamanho(dadosImagem.cabecalhoPublicoTamanho()),
                    validarTamanho(dadosImagem.menuAdministrativoTamanho()),
                    validarTamanho(dadosImagem.paginasAcessoTamanho()),
                    validarTamanho(dadosImagem.rodapePublicoTamanho()));
            atualizadas.add(imagem);
        }

        existentes.values().stream()
                .filter(imagem -> !idsRecebidos.contains(imagem.getId()))
                .forEach(imagem -> removerDepoisDaTransacao(imagem.getUrl(), true));
        imagens.deleteAll(existentes.values().stream()
                .filter(imagem -> !idsRecebidos.contains(imagem.getId()))
                .toList());
        imagens.saveAll(atualizadas);

        return IdentidadeVisualResponse.de(galeriaComPadroes(atualizadas), urlPadrao(biblioteca));
    }

    private String urlPadrao(Biblioteca biblioteca) {
        return Biblioteca.SLUG_PADRAO.equals(biblioteca.getSlug()) ? RECURSOS_PADRAO.get("generica")
                : com.library.demo.biblioteca.aplicacao.dto.ApresentacaoBibliotecaResponse.PLACEHOLDER;
    }

    private List<ImagemMarca> galeriaComPadroes(List<ImagemMarca> persistidas) {
        List<ImagemMarca> galeria = new ArrayList<>();
        for (ImagemMarca imagem : persistidas) {
            if (imagem != null && !ehPadraoLegado(imagem)) galeria.add(imagem);
        }

        adicionarPadraoAusente(galeria, ImagemMarca.logoGenericaPadrao());
        return List.copyOf(galeria);
    }

    private boolean ehPadraoLegado(ImagemMarca imagem) {
        return ("municipal".equals(imagem.getId())
                && "municipal".equals(imagem.getRecursoPadrao()))
                || ("digital".equals(imagem.getId())
                && "digital".equals(imagem.getRecursoPadrao()));
    }

    private void adicionarPadraoAusente(
            List<ImagemMarca> galeria,
            ImagemMarca padrao) {
        if (galeria.stream().anyMatch(imagem -> imagem.getId().equals(padrao.getId()))) {
            return;
        }
        for (DestinoImagemMarca destino : DestinoImagemMarca.values()) {
            boolean destinoOcupado = galeria.stream()
                    .anyMatch(imagem -> imagem.tamanhoEm(destino) != null);
            if (destinoOcupado) padrao.definirTamanho(destino, null);
        }
        galeria.add(padrao);
    }

    private void validarConjunto(List<ImagemMarcaAtualizacaoRequest> dados) {
        Set<String> ids = new HashSet<>();
        Map<DestinoImagemMarca, Integer> atribuicoes = new HashMap<>();

        for (ImagemMarcaAtualizacaoRequest imagem : dados) {
            if (imagem == null) {
                throw new IllegalArgumentException("A galeria contém uma imagem inválida.");
            }
            String id = validarId(imagem.id());
            if (!ids.add(id)) {
                throw new IllegalArgumentException("A galeria contém imagens duplicadas.");
            }
            contar(atribuicoes, DestinoImagemMarca.CABECALHO_PUBLICO,
                    imagem.cabecalhoPublicoTamanho());
            contar(atribuicoes, DestinoImagemMarca.MENU_ADMINISTRATIVO,
                    imagem.menuAdministrativoTamanho());
            contar(atribuicoes, DestinoImagemMarca.PAGINAS_ACESSO,
                    imagem.paginasAcessoTamanho());
            contar(atribuicoes, DestinoImagemMarca.RODAPE_PUBLICO,
                    imagem.rodapePublicoTamanho());
        }
        if (atribuicoes.values().stream().anyMatch(total -> total > 1)) {
            throw new IllegalArgumentException(
                    "Cada área aceita somente uma imagem ativa.");
        }
    }

    private void contar(
            Map<DestinoImagemMarca, Integer> atribuicoes,
            DestinoImagemMarca destino,
            String tamanho) {
        if (normalizarVazio(tamanho) != null) {
            Integer totalAtual = atribuicoes.get(destino);
            int novoTotal = totalAtual == null ? 1 : totalAtual.intValue() + 1;
            atribuicoes.put(destino, novoTotal);
        }
    }

    private String validarId(String id) {
        if (id == null) {
            throw new IllegalArgumentException("Identificador de imagem inválido.");
        }
        String normalizado = id.trim();
        if (!normalizado.matches("[A-Za-z0-9_-]{1,64}")) {
            throw new IllegalArgumentException("Identificador de imagem inválido.");
        }
        return normalizado;
    }

    private String validarRecursoPadrao(String id, String recurso) {
        String url = RECURSOS_PADRAO.get(recurso);
        if (url == null || !id.equals(recurso)) {
            throw new IllegalArgumentException("Imagem padrão inválida.");
        }
        return url;
    }

    private String validarOpcao(String valor, Set<String> permitidos, String campo) {
        String normalizado = normalizarVazio(valor);
        if (normalizado == null) {
            throw new IllegalArgumentException("O " + campo + " é obrigatório.");
        }
        normalizado = normalizado.toLowerCase(Locale.ROOT);
        if (!permitidos.contains(normalizado)) {
            throw new IllegalArgumentException("O " + campo + " informado não é suportado.");
        }
        return normalizado;
    }

    private String validarTamanho(String tamanho) {
        String normalizado = normalizarVazio(tamanho);
        if (normalizado == null) return null;
        return validarOpcao(normalizado, TAMANHOS, "tamanho");
    }

    private String salvarArquivo(MultipartFile arquivo, Biblioteca biblioteca) {
        if (arquivo.isEmpty()) {
            throw new IllegalArgumentException("Envie um arquivo de imagem válido.");
        }
        if (arquivo.getSize() > TAMANHO_MAXIMO) {
            throw new IllegalArgumentException("A imagem deve ter no máximo 2 MB.");
        }
        String tipo = normalizarVazio(arquivo.getContentType());
        String extensao = switch (tipo == null ? "" : tipo.toLowerCase(Locale.ROOT)) {
            case "image/png" -> ".png";
            case "image/jpeg" -> ".jpg";
            case "image/webp" -> ".webp";
            default -> throw new IllegalArgumentException(
                    "Use uma imagem PNG, JPG ou WebP.");
        };
        validarAssinatura(arquivo, extensao);

        String nomeArquivo = UUID.randomUUID() + extensao;
        String diretorioBiblioteca = biblioteca.getId().toString();
        Path destino = diretorio.resolve(diretorioBiblioteca)
                .resolve(nomeArquivo)
                .normalize();
        if (!destino.startsWith(diretorio)) {
            throw new IllegalArgumentException("Destino de imagem inválido.");
        }
        try (InputStream conteudo = arquivo.getInputStream()) {
            Files.createDirectories(destino.getParent());
            Files.copy(conteudo, destino, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException erro) {
            throw new IllegalStateException("Não foi possível armazenar a imagem.", erro);
        }
        return "/uploads/branding/" + diretorioBiblioteca + "/" + nomeArquivo;
    }

    private void validarAssinatura(MultipartFile arquivo, String extensao) {
        byte[] assinatura;
        try (InputStream conteudo = arquivo.getInputStream()) {
            assinatura = conteudo.readNBytes(12);
        } catch (IOException erro) {
            throw new IllegalArgumentException("Não foi possível ler a imagem.", erro);
        }

        boolean png = assinatura.length >= 8
                && (assinatura[0] & 0xff) == 0x89
                && assinatura[1] == 0x50
                && assinatura[2] == 0x4e
                && assinatura[3] == 0x47
                && assinatura[4] == 0x0d
                && assinatura[5] == 0x0a
                && assinatura[6] == 0x1a
                && assinatura[7] == 0x0a;
        boolean jpeg = assinatura.length >= 3
                && (assinatura[0] & 0xff) == 0xff
                && (assinatura[1] & 0xff) == 0xd8
                && (assinatura[2] & 0xff) == 0xff;
        boolean webp = assinatura.length >= 12
                && assinatura[0] == 'R'
                && assinatura[1] == 'I'
                && assinatura[2] == 'F'
                && assinatura[3] == 'F'
                && assinatura[8] == 'W'
                && assinatura[9] == 'E'
                && assinatura[10] == 'B'
                && assinatura[11] == 'P';

        boolean corresponde = switch (extensao) {
            case ".png" -> png;
            case ".jpg" -> jpeg;
            case ".webp" -> webp;
            default -> false;
        };
        if (!corresponde) {
            throw new IllegalArgumentException(
                    "O conteúdo do arquivo não corresponde a uma imagem válida.");
        }
    }

    private boolean ehUpload(String url) {
        return url != null && url.startsWith("/uploads/branding/");
    }

    private void removerDepoisDaTransacao(String url, boolean depoisDoCommit) {
        if (!ehUpload(url)) return;
        Runnable remocao = () -> removerArquivo(url);
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            if (depoisDoCommit) remocao.run();
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {
                    @Override
                    public void afterCommit() {
                        if (depoisDoCommit) remocao.run();
                    }

                    @Override
                    public void afterCompletion(int status) {
                        if (!depoisDoCommit && status != STATUS_COMMITTED) remocao.run();
                    }
                });
    }

    private void removerArquivo(String url) {
        String nome = url.substring("/uploads/branding/".length());
        Path arquivo = diretorio.resolve(nome).normalize();
        if (!arquivo.startsWith(diretorio)) return;
        try {
            Files.deleteIfExists(arquivo);
        } catch (IOException ignored) {
            // Uma falha de limpeza não invalida a configuração já confirmada.
        }
    }

    private String normalizarVazio(String valor) {
        return valor == null || valor.isBlank() ? null : valor.trim();
    }
}
