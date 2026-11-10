package com.library.demo.usuario.web.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.multipart.MultipartFile;

import com.library.demo.usuario.aplicacao.dto.PerfilAtualizacaoRequest;
import com.library.demo.usuario.aplicacao.dto.UsuarioCriacaoRequest;
import com.library.demo.usuario.aplicacao.dto.UsuarioResponse;
import com.library.demo.usuario.aplicacao.dto.FotoPerfilResponse;
import com.library.demo.usuario.seguranca.FachadaUsuarioAutenticado;
import com.library.demo.usuario.aplicacao.FotoPerfilService;
import com.library.demo.usuario.aplicacao.UsuarioService;

import jakarta.validation.Valid;

/** API de cadastro, consulta do perfil e gerenciamento da foto do usuário. */
@RestController
@RequestMapping("/api/usuarios")
public class UsuarioRestController {

    private final UsuarioService usuarioService;
    private final FachadaUsuarioAutenticado autenticado;
    private final FotoPerfilService fotoPerfilService;

    public UsuarioRestController(
            UsuarioService usuarioService,
            FachadaUsuarioAutenticado autenticado,
            FotoPerfilService fotoPerfilService) {
        this.usuarioService = usuarioService;
        this.autenticado = autenticado;
        this.fotoPerfilService = fotoPerfilService;
    }

    @GetMapping("/me")
    public UsuarioResponse meusDados() {
        return usuarioService.buscarPerfil(autenticado.obter());
    }

    @PutMapping("/me")
    public UsuarioResponse atualizarMeusDados(
            @Valid @RequestBody PerfilAtualizacaoRequest dados) {
        var usuario = autenticado.obter();
        String emailAnterior = usuario.getEmail();
        UsuarioResponse resposta = usuarioService.atualizarPerfil(
                usuario.getId(), dados);
        autenticado.atualizarIdentidadeLocal(
                emailAnterior, resposta.getEmail());
        return resposta;
    }

    @PutMapping(value = "/me/foto", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public FotoPerfilResponse atualizarFoto(
            @RequestParam("arquivo") MultipartFile arquivo) {
        var usuario = fotoPerfilService.atualizar(
                autenticado.obter().getId(), arquivo);
        return FotoPerfilResponse.de(usuario);
    }

    @DeleteMapping("/me/foto")
    public FotoPerfilResponse removerFoto() {
        var usuario = fotoPerfilService.remover(autenticado.obter().getId());
        return FotoPerfilResponse.de(usuario);
    }

    @GetMapping("/me/foto")
    public FotoPerfilResponse consultarFoto() {
        return FotoPerfilResponse.de(autenticado.obter());
    }

    @PostMapping
    public ResponseEntity<UsuarioResponse> cadastrar(
            @Valid @RequestBody UsuarioCriacaoRequest dados) {
        UsuarioResponse usuario = usuarioService.cadastrar(dados);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(usuario);
    }
}
