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

    @Transactional
    public Obra salvarComRelacionamentos(Obra obra, String autorNomes, String categoriasNomes, MultipartFile arquivoCapa) {
        
        // 1. Processar Autores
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

        // 2. Processar Categorias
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

    public List<Obra> listarTodas() {
        return obraRepository.findAll();
    }

    public Optional<Obra> buscarPorId(Long id) {
        return obraRepository.findById(id);
    }

    public void deletar(Long id) {
        obraRepository.deleteById(id);
    }
}