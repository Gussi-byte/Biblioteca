package com.library.demo.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.library.demo.model.Autor;
import com.library.demo.model.Categoria;
import com.library.demo.model.Obra;
import com.library.demo.repository.AutorRepository;
import com.library.demo.repository.CategoriaRepository;
import com.library.demo.repository.ObraRepository;

/**
 * Service para gerenciamento das regras de negócio relacionadas às Obras.
 * Gerencia persistência, processamento de arquivos de capa e relacionamentos complexos.
 */
@Service
public class ObraService {

    private final ObraRepository obraRepository;
    private final AutorRepository autorRepository;
    private final CategoriaRepository categoriaRepository;

    private final String CAMINHO_CAPAS = "src/main/resources/static/uploads/";

    public ObraService(ObraRepository obraRepository,
            AutorRepository autorRepository,
            CategoriaRepository categoriaRepository) {
        this.obraRepository = obraRepository;
        this.autorRepository = autorRepository;
        this.categoriaRepository = categoriaRepository;
    }

    /**
     * Persiste uma nova obra tratando autores, categorias e upload de imagem.
     */
    @Transactional
    public Obra salvarComRelacionamentos(Obra obra, String autorNomes, String categoriasNomes, MultipartFile arquivoCapa) {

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
            try {
                String nomeArquivo = System.currentTimeMillis() + "_" + arquivoCapa.getOriginalFilename();
                Path caminho = Paths.get(CAMINHO_CAPAS + nomeArquivo);
                Files.createDirectories(caminho.getParent());
                Files.write(caminho, arquivoCapa.getBytes());

                obra.setNomeArquivoCapa(nomeArquivo);
            } catch (IOException e) {
                throw new RuntimeException("Erro ao salvar a capa da obra", e);
            }
        }

        return obraRepository.save(obra);
    }

    /**
     * Atualiza dados de uma obra existente, incluindo seus relacionamentos e arquivo de capa.
     */
    @Transactional
    public Obra atualizarComRelacionamentos(Long id, Obra dadosAtualizados, String autorNomes, String categoriasNomes, MultipartFile arquivoCapa) {

        // Validação de existência da obra
        Obra obraExistente = obraRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Obra não encontrada com ID: " + id));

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
            try {
                String nomeArquivo = System.currentTimeMillis() + "_" + arquivoCapa.getOriginalFilename();
                Path caminho = Paths.get(CAMINHO_CAPAS + nomeArquivo);
                Files.createDirectories(caminho.getParent());
                Files.write(caminho, arquivoCapa.getBytes());

                obraExistente.setNomeArquivoCapa(nomeArquivo);
            } catch (IOException e) {
                throw new RuntimeException("Erro ao atualizar a capa da obra", e);
            }
        }

        return obraRepository.save(obraExistente);
    }

    /**
     * Remove uma obra pelo ID.
     */
    @Transactional
    public void deletar(Long id) {
        if (!obraRepository.existsById(id)) {
            throw new RuntimeException("Obra não encontrada para deleção.");
        }
        obraRepository.deleteById(id);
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

        // Força a inicialização das coleções lazy para evitar LazyInitializationException
        obra.ifPresent(item -> {
            item.getAutores().size();
            item.getCategorias().size();
        });

        return obra;
    }
}