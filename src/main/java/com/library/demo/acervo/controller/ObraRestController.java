package com.library.demo.acervo.controller;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.library.demo.acervo.model.Obra;
import com.library.demo.acervo.service.ObraService;

/**
 * Controller REST para exposição dos dados das obras.
 * Fornece endpoints para consumo externo, com mapeamento manual para controle do JSON.
 */
@RestController
@RequestMapping("/api/obras")
public class ObraRestController {

    private final ObraService obraService;

    public ObraRestController(ObraService obraService) {
        this.obraService = obraService;
    }

    /**
     * Busca uma obra pelo ID e retorna um objeto JSON customizado,
     * transformando autores e categorias em listas simplificadas.
     */
    @GetMapping("/{id}")
    public ResponseEntity<Map<String, Object>> buscarPorId(
            @PathVariable Long id
    ) {
        return obraService.buscarPorId(id)
                .map(obra -> {
                    // Utiliza LinkedHashMap para garantir a ordem dos campos no JSON
                    Map<String, Object> resposta = new LinkedHashMap<>();

                    resposta.put("id", obra.getId());
                    resposta.put("titulo", obra.getTitulo());
                    resposta.put("subtitulo", obra.getSubtitulo());
                    resposta.put("descricao", obra.getDescricao());
                    resposta.put("anoPublicacao", obra.getAnoPublicacao());
                    resposta.put("isbn", obra.getIsbn());
                    resposta.put("edicao", obra.getEdicao());
                    resposta.put("volume", obra.getVolume());
                    resposta.put("idioma", obra.getIdioma());
                    resposta.put("quantidadePaginas", obra.getQuantidadePaginas());
                    resposta.put("nomeArquivoCapa", obra.getNomeArquivoCapa());

                    // Tratamento de segurança para evitar NullPointerException no status
                    resposta.put("status", obra.getStatus() != null ? obra.getStatus().name() : "DISPONIVEL");

                    // Transformação das coleções em Mapas simplificados para o DTO de resposta
                    resposta.put("autores", obra.getAutores() == null ? List.of() : obra.getAutores()
                                    .stream()
                                    .map(autor -> Map.of("id", autor.getId(), "nome", autor.getNome()))
                                    .toList());

                    resposta.put("categorias", obra.getCategorias() == null ? List.of() : obra.getCategorias()
                                    .stream()
                                    .map(categoria -> Map.of("id", categoria.getId(), "nome", categoria.getNome()))
                                    .toList());

                    return ResponseEntity.ok(resposta);
                })
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    /**
     * Atualiza os dados de uma obra via requisição multipart/form-data.
     */
    @PutMapping("/{id}")
    public ResponseEntity<Obra> atualizarObra(
            @PathVariable Long id,
            @ModelAttribute Obra dadosAtualizados, 
            @RequestParam(required = false) String autorNomes,
            @RequestParam(required = false) String categoriasNomes,
            @RequestParam(value = "arquivoCapa", required = false) MultipartFile arquivoCapa) { 

        try {
            // Delega a lógica de atualização com relacionamentos para o Service
            Obra obraSalva = obraService.atualizarComRelacionamentos(id, dadosAtualizados, autorNomes, categoriasNomes, arquivoCapa);
            return ResponseEntity.ok(obraSalva);
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    /**
     * Remove uma obra do repositório através do ID.
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deletarObra(@PathVariable Long id) {
        try {
            obraService.deletar(id);
            return ResponseEntity.noContent().build();
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }
}