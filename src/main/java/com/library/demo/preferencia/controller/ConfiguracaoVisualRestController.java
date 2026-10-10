package com.library.demo.preferencia.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.library.demo.preferencia.dto.AtualizacaoTemaDTO;
import com.library.demo.preferencia.dto.ConfiguracaoVisualRespostaDTO;
import com.library.demo.preferencia.service.ConfiguracaoVisualService;
import com.library.demo.usuario.seguranca.FachadaUsuarioAutenticado;

import jakarta.validation.Valid;

/**
 * Expõe a consulta pública do tema ativo e a atualização administrativa da
 * configuração visual global da biblioteca.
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
    public ConfiguracaoVisualRespostaDTO obter() {
        return configuracaoVisual.obter();
    }

    @PutMapping
    public ConfiguracaoVisualRespostaDTO atualizar(
            @Valid @RequestBody AtualizacaoTemaDTO dados) {
        return configuracaoVisual.atualizarTema(
                dados.tema(),
                usuarioAutenticado.obter());
    }
}
