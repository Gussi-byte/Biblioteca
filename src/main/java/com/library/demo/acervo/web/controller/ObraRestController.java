package com.library.demo.acervo.web.controller;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.library.demo.acervo.compatibilidade.ObraService;
import com.library.demo.acervo.compatibilidade.SincronizadorAcervoLegado;
import com.library.demo.acervo.dominio.CondicaoExemplar;
import com.library.demo.acervo.aplicacao.dto.item.ComplementoItemAcervoResponse;
import com.library.demo.acervo.aplicacao.dto.item.ItemAcervoCriacaoRequest;
import com.library.demo.acervo.aplicacao.dto.item.DadosObraRequest;
import com.library.demo.acervo.web.CamposFormularioObra;

/**
 * Controller REST para exposição dos dados das obras.
 * Fornece endpoints para consumo externo, com mapeamento manual para controle
 * do JSON.
 */
@RestController
@RequestMapping("/api/obras/{id}")
public class ObraRestController {

    private final ObraService obraService;
    private final SincronizadorAcervoLegado estruturaAcervo;

    public ObraRestController(
            ObraService obraService,
            SincronizadorAcervoLegado estruturaAcervo) {
        this.obraService = obraService;
        this.estruturaAcervo = estruturaAcervo;
    }

    @InitBinder
    void vincularSomentePeloConstrutor(WebDataBinder binder) {
        binder.setDeclarativeBinding(true);
    }

    /**
     * Busca uma obra pelo ID e retorna um objeto JSON customizado,
     * transformando autores e categorias em listas simplificadas.
     */
    @GetMapping
    public ResponseEntity<Map<String, Object>> buscarPorId(
            @PathVariable Long id) {
        return obraService.buscarPorId(id)
                .map(obra -> {
                    // Utiliza LinkedHashMap para garantir a ordem dos campos no JSON
                    Map<String, Object> resposta = new LinkedHashMap<>();

                    resposta.put("id", obra.getId());
                    resposta.put("titulo", obra.getTitulo());
                    resposta.put("subtitulo", obra.getSubtitulo());
                    resposta.put("descricao", obra.getDescricao());
                    resposta.put("tipo", obra.getTipo());
                    resposta.put("anoPublicacao", obra.getAnoPublicacao());
                    resposta.put("isbn", obra.getIsbn());
                    resposta.put("edicao", obra.getEdicao());
                    resposta.put("volume", obra.getVolume());
                    resposta.put("idioma", obra.getIdioma());
                    resposta.put("quantidadePaginas", obra.getQuantidadePaginas());
                    resposta.put("nomeArquivoCapa", obra.getNomeArquivoCapa());
                    resposta.put("codigoCdu", obra.getCodigoCdu());
                    ComplementoItemAcervoResponse complemento =
                            estruturaAcervo.detalharComplemento(obra);
                    resposta.put("registroAcervoId", complemento.registroAcervoId());
                    resposta.put("exemplarId", complemento.exemplarId());
                    resposta.put("codigoTombo", complemento.codigoTombo());
                    resposta.put("condicao", complemento.condicao());
                    resposta.put("localizacao", complemento.localizacao());
                    resposta.put("observacoes", complemento.observacoes());

                    // Tratamento de segurança para evitar NullPointerException no status
                    resposta.put("status", obra.getStatus() != null ? obra.getStatus().name() : "DISPONIVEL");

                    // Transformação das coleções em Mapas simplificados para o DTO de resposta
                    resposta.put("autores", obra.getAutores() == null ? List.of()
                            : obra.getAutores()
                                    .stream()
                                    .map(autor -> Map.of("id", autor.getId(), "nome", autor.getNome()))
                                    .toList());

                    resposta.put("categorias", obra.getCategorias() == null ? List.of()
                            : obra.getCategorias()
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
    @PutMapping
    public ResponseEntity<Void> atualizarObra(
            @PathVariable Long id,
            @ModelAttribute DadosObraRequest dadosAtualizados,
            @RequestParam(required = false) String autorNomes,
            @RequestParam(required = false) String categoriasNomes,
            @RequestParam(required = false) String codigoTombo,
            @RequestParam(required = false) CondicaoExemplar condicao,
            @RequestParam(required = false) String localizacao,
            @RequestParam(required = false) String observacoes,
            @RequestParam(value = "arquivoCapa", required = false) MultipartFile arquivoCapa,
            @RequestParam MultiValueMap<String, String> campos) {
        CamposFormularioObra.validar(campos, id);

        ItemAcervoCriacaoRequest itemAcervo = new ItemAcervoCriacaoRequest(
                null,
                null,
                null,
                codigoTombo,
                condicao,
                localizacao,
                observacoes);
        obraService.atualizarComRelacionamentos(
                id,
                dadosAtualizados.paraObra(),
                autorNomes,
                categoriasNomes,
                arquivoCapa,
                itemAcervo);
        return ResponseEntity.noContent().build();
    }

    /**
     * Remove uma obra do repositório através do ID.
     */
    @DeleteMapping
    public ResponseEntity<Void> deletarObra(@PathVariable Long id) {
        obraService.deletar(id);
        return ResponseEntity.noContent().build();
    }
}
