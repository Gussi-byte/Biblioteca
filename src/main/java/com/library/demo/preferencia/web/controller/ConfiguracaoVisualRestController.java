package com.library.demo.preferencia.web.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.library.demo.preferencia.aplicacao.dto.TemaAtualizacaoRequest;
import com.library.demo.preferencia.aplicacao.dto.ConfiguracaoVisualResponse;
import com.library.demo.preferencia.aplicacao.ConfiguracaoVisualService;
import com.library.demo.usuario.seguranca.FachadaUsuarioAutenticado;

import jakarta.validation.Valid;

/**
 * Expõe a consulta pública do tema ativo e a atualização administrativa da
 * configuração visual da biblioteca ativa.
 */
@RestController
@RequestMapping("/api/preferencias/tema")
public class ConfiguracaoVisualRestController {

    private final ConfiguracaoVisualService configuracaoVisual;
    private final FachadaUsuarioAutenticado usuarioAutenticado;

    public ConfiguracaoVisualRestController(
            ConfiguracaoVisualService configuracaoVisual,
            FachadaUsuarioAutenticado usuarioAutenticado) {
        this.configuracaoVisual = configuracaoVisual;
        this.usuarioAutenticado = usuarioAutenticado;
    }

    @GetMapping
    public ConfiguracaoVisualResponse obter() {
        return configuracaoVisual.obter();
    }

    @PutMapping
    public ConfiguracaoVisualResponse atualizar(
            @Valid @RequestBody TemaAtualizacaoRequest dados) {
        return configuracaoVisual.atualizarTema(
                dados.tema(),
                usuarioAutenticado.obter());
    }
}
