package com.library.demo.acervo.service;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import com.library.demo.acervo.model.Autor;
import com.library.demo.acervo.model.Categoria;
import com.library.demo.acervo.model.Obra;
import com.library.demo.acervo.repository.AutorRepository;
import com.library.demo.acervo.repository.CategoriaRepository;
import com.library.demo.acervo.repository.ObraRepository;
import com.library.demo.config.UploadProperties;
import com.library.demo.shared.exception.RecursoNaoEncontradoException;

@Service
public class ObraService {

    private static final Logger LOG = LoggerFactory.getLogger(ObraService.class);
    private static final Set<String> EXTENSOES_PERMITIDAS = Set.of(
            ".jpg", ".jpeg", ".png", ".gif", ".webp", ".avif");

    private final ObraRepository obraRepository;
    private final AutorRepository autorRepository;
    private final CategoriaRepository categoriaRepository;
    private final Path diretorioCapas;

    public ObraService(ObraRepository obraRepository,
            AutorRepository autorRepository,
            CategoriaRepository categoriaRepository,
            UploadProperties uploadProperties) {
        this.obraRepository = obraRepository;
        this.autorRepository = autorRepository;
        this.categoriaRepository = categoriaRepository;
        this.diretorioCapas = uploadProperties.getDiretorio();
    }

    @Transactional
    public Obra salvarComRelacionamentos(Obra obra, String autorNomes, String categoriasNomes,
            MultipartFile arquivoCapa) {

        // --- 1. Processamento de Autores (Busca ou cria novos) ---
        List<Autor> autores = new ArrayList<>();
        if (autorNomes != null && !autorNomes.isBlank()) {
            for (String nome : autorNomes.split(",")) {
                String nomeLimpo = nome.trim();
                if (!nomeLimpo.isEmpty()) {
                    autores.add(autorRepository.findByNomeIgnoreCase(nomeLimpo)
                            .orElseGet(() -> autorRepository.save(new Autor(nomeLimpo))));
                }
            }
        }
        obra.setAutores(autores);

        // --- 2. Processamento de Categorias (Busca ou cria novas) ---
        List<Categoria> categorias = new ArrayList<>();
        if (categoriasNomes != null && !categoriasNomes.isBlank()) {
            for (String nome : categoriasNomes.split(",")) {
                String nomeLimpo = nome.trim();
                if (!nomeLimpo.isEmpty()) {
                    categorias.add(categoriaRepository.findByNome(nomeLimpo)
                            .orElseGet(() -> {
                                Categoria nova = new Categoria();
                                nova.setNome(nomeLimpo);
                                return categoriaRepository.save(nova);
                            }));
                }
            }
        }
        obra.setCategorias(categorias);

        // --- 3. Gerenciamento de Upload da Capa ---
        if (arquivoCapa != null && !arquivoCapa.isEmpty()) {
            obra.setNomeArquivoCapa(salvarCapa(arquivoCapa));
        }

        return obraRepository.save(obra);
    }

    /**
     * Atualiza dados de uma obra existente, incluindo seus relacionamentos e
     * arquivo de capa.
     */
    @Transactional
    public Obra atualizarComRelacionamentos(Long id, Obra dadosAtualizados, String autorNomes, String categoriasNomes,
            MultipartFile arquivoCapa) {

        // Validação de existência da obra
        Obra obraExistente = obraRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Obra não encontrada com ID: " + id));

        // Atualização dos campos de texto/númericos
        obraExistente.setTitulo(dadosAtualizados.getTitulo());
        obraExistente.setSubtitulo(dadosAtualizados.getSubtitulo());
        obraExistente.setDescricao(dadosAtualizados.getDescricao());
        obraExistente.setStatus(dadosAtualizados.getStatus());
        obraExistente.setAnoPublicacao(dadosAtualizados.getAnoPublicacao());
        obraExistente.setIsbn(dadosAtualizados.getIsbn());
        obraExistente.setEdicao(dadosAtualizados.getEdicao());
        obraExistente.setVolume(dadosAtualizados.getVolume());
        obraExistente.setIdioma(dadosAtualizados.getIdioma());
        obraExistente.setQuantidadePaginas(dadosAtualizados.getQuantidadePaginas());

        // Re-processamento dos relacionamentos (Autores e Categorias)
        List<Autor> autores = new ArrayList<>();
        if (autorNomes != null && !autorNomes.isBlank()) {
            for (String nome : autorNomes.split(",")) {
                String nomeLimpo = nome.trim();
                if (!nomeLimpo.isEmpty()) {
                    autores.add(autorRepository.findByNomeIgnoreCase(nomeLimpo)
                            .orElseGet(() -> autorRepository.save(new Autor(nomeLimpo))));
                }
            }
        }
        obraExistente.setAutores(autores);

        List<Categoria> categorias = new ArrayList<>();
        if (categoriasNomes != null && !categoriasNomes.isBlank()) {
            for (String nome : categoriasNomes.split(",")) {
                String nomeLimpo = nome.trim();
                if (!nomeLimpo.isEmpty()) {
                    categorias.add(categoriaRepository.findByNome(nomeLimpo)
                            .orElseGet(() -> {
                                Categoria nova = new Categoria();
                                nova.setNome(nomeLimpo);
                                return categoriaRepository.save(nova);
                            }));
                }
            }
        }
        obraExistente.setCategorias(categorias);

        // Atualização do arquivo de capa
        if (arquivoCapa != null && !arquivoCapa.isEmpty()) {
            String capaAnterior = obraExistente.getNomeArquivoCapa();
            obraExistente.setNomeArquivoCapa(salvarCapa(arquivoCapa));
            removerDepoisDoCommit(capaAnterior);
        }

        return obraRepository.save(obraExistente);
    }

    /**
     * Remove uma obra pelo ID.
     */
    @Transactional
    public void deletar(Long id) {
        Obra obra = obraRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Obra não encontrada para exclusão."));
        obraRepository.delete(obra);
        removerDepoisDoCommit(obra.getNomeArquivoCapa());
    }

    /**
     * Busca todas as obras cadastradas.
     */
    public List<Obra> listarTodas() {
        return obraRepository.findAll();
    }

    /**
     * Busca uma obra específica por ID, forçando o carregamento
     * dos relacionamentos de autores e categorias.
     */
    @Transactional(readOnly = true)
    public Optional<Obra> buscarPorId(Long id) {
        Optional<Obra> obra = obraRepository.findById(id);

        // Força a inicialização das coleções lazy para evitar
        // LazyInitializationException
        obra.ifPresent(item -> {
            item.getAutores().size();
            item.getCategorias().size();
        });

        return obra;
    }

    private String salvarCapa(MultipartFile arquivo) {
        String tipo = arquivo.getContentType();
        if (tipo == null || !tipo.toLowerCase(Locale.ROOT).startsWith("image/"))
            throw new IllegalArgumentException("O arquivo da capa deve ser uma imagem.");

        String original = Optional.ofNullable(arquivo.getOriginalFilename()).orElse("");
        String nomeNormalizado = original.replace('\\', '/');
        String nomeBase = nomeNormalizado.substring(nomeNormalizado.lastIndexOf('/') + 1);
        int indiceExtensao = nomeBase.lastIndexOf('.');
        String extensao = indiceExtensao >= 0
                ? nomeBase.substring(indiceExtensao).toLowerCase(Locale.ROOT)
                : "";
        if (!EXTENSOES_PERMITIDAS.contains(extensao))
            throw new IllegalArgumentException("Formato de capa não permitido.");

        String nomeSeguro = UUID.randomUUID() + extensao;
        Path destino = resolverCapa(nomeSeguro);
        try (InputStream conteudo = arquivo.getInputStream()) {
            Files.createDirectories(diretorioCapas);
            Files.copy(conteudo, destino);
        } catch (IOException erro) {
            throw new IllegalStateException("Erro ao armazenar a capa da obra.", erro);
        }

        removerEmCasoDeRollback(nomeSeguro);
        return nomeSeguro;
    }

    private Path resolverCapa(String nomeArquivo) {
        Path caminho = diretorioCapas.resolve(nomeArquivo).normalize();
        if (!caminho.startsWith(diretorioCapas))
            throw new IllegalArgumentException("Nome de arquivo de capa inválido.");
        return caminho;
    }

    private void removerEmCasoDeRollback(String nomeArquivo) {
        if (!TransactionSynchronizationManager.isSynchronizationActive())
            return;
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status != STATUS_COMMITTED)
                    removerArquivoSilenciosamente(nomeArquivo);
            }
        });
    }

    private void removerDepoisDoCommit(String nomeArquivo) {
        if (nomeArquivo == null || nomeArquivo.isBlank())
            return;
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            removerArquivoSilenciosamente(nomeArquivo);
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                removerArquivoSilenciosamente(nomeArquivo);
            }
        });
    }

    private void removerArquivoSilenciosamente(String nomeArquivo) {
        try {
            Files.deleteIfExists(resolverCapa(nomeArquivo));
        } catch (IOException | IllegalArgumentException erro) {
            LOG.warn("Não foi possível remover a capa {}", nomeArquivo, erro);
        }
    }
}
