package com.library.demo.preferencia.web.controller;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.multipart.MultipartHttpServletRequest;

import com.library.demo.preferencia.aplicacao.dto.IdentidadeVisualAtualizacaoRequest;
import com.library.demo.preferencia.aplicacao.dto.IdentidadeVisualResponse;
import com.library.demo.preferencia.aplicacao.ConfiguracaoVisualService;
import com.library.demo.preferencia.aplicacao.IdentidadeVisualService;
import com.library.demo.usuario.seguranca.FachadaUsuarioAutenticado;

import jakarta.transaction.Transactional;
import jakarta.validation.Valid;

/**
 * Consulta a galeria e salva tema e imagens em uma única transação
 * administrativa.
 */
@RestController
@RequestMapping("/api/preferencias/identidade")
public class IdentidadeVisualRestController {

    private static final String PREFIXO_ARQUIVO = "arquivo_";

    private final IdentidadeVisualService identidadeVisual;
    private final ConfiguracaoVisualService configuracaoVisual;
    private final FachadaUsuarioAutenticado usuarioAutenticado;

    public IdentidadeVisualRestController(
            IdentidadeVisualService identidadeVisual,
            ConfiguracaoVisualService configuracaoVisual,
            FachadaUsuarioAutenticado usuarioAutenticado) {
        this.identidadeVisual = identidadeVisual;
        this.configuracaoVisual = configuracaoVisual;
        this.usuarioAutenticado = usuarioAutenticado;
    }

    @GetMapping
    public IdentidadeVisualResponse obter() {
        return identidadeVisual.obter();
    }

    @PutMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Transactional
    public IdentidadeVisualResponse atualizar(
            @Valid @RequestPart("configuracao") IdentidadeVisualAtualizacaoRequest dados,
            MultipartHttpServletRequest requisicao) {
        Map<String, MultipartFile> arquivos = new LinkedHashMap<>();
        for (Map.Entry<String, MultipartFile> entrada
                : requisicao.getFileMap().entrySet()) {
            String nomeParte = entrada.getKey();
            MultipartFile arquivo = entrada.getValue();
            if (nomeParte != null
                    && arquivo != null
                    && nomeParte.startsWith(PREFIXO_ARQUIVO)) {
                arquivos.put(
                        nomeParte.substring(PREFIXO_ARQUIVO.length()),
                        arquivo);
            }
        }

        configuracaoVisual.atualizarTema(
                dados.tema(),
                usuarioAutenticado.obter());
        return identidadeVisual.atualizar(dados, arquivos);
    }
}
