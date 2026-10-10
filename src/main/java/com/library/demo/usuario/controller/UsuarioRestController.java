package com.library.demo.usuario.controller;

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

import com.library.demo.usuario.dto.AtualizacaoPerfilDTO;
import com.library.demo.usuario.dto.CadastroUsuarioDTO;
import com.library.demo.usuario.dto.UsuarioRespostaDTO;
import com.library.demo.usuario.seguranca.FachadaUsuarioAutenticado;
import com.library.demo.usuario.service.FotoPerfilService;
import com.library.demo.usuario.service.UsuarioService;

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
    public UsuarioRespostaDTO meusDados() {
        return usuarioService.buscarPerfil(autenticado.obter());
    }

    @PutMapping("/me")
    public UsuarioRespostaDTO atualizarMeusDados(
            @Valid @RequestBody AtualizacaoPerfilDTO dados) {
        var usuario = autenticado.obter();
        String emailAnterior = usuario.getEmail();
        UsuarioRespostaDTO resposta = usuarioService.atualizarPerfil(
                usuario.getId(), dados);
        autenticado.atualizarIdentidadeLocal(
                emailAnterior, resposta.getEmail());
        return resposta;
    }

    @PutMapping(value = "/me/foto", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public UsuarioRespostaDTO atualizarFoto(
            @RequestParam("arquivo") MultipartFile arquivo) {
        var usuario = fotoPerfilService.atualizar(
                autenticado.obter().getId(), arquivo);
        return usuarioService.buscarPerfil(usuario);
    }

    @DeleteMapping("/me/foto")
    public UsuarioRespostaDTO removerFoto() {
        var usuario = fotoPerfilService.remover(autenticado.obter().getId());
        return usuarioService.buscarPerfil(usuario);
    }

    @PostMapping
    public ResponseEntity<UsuarioRespostaDTO> cadastrar(
            @Valid @RequestBody CadastroUsuarioDTO dados) {
        UsuarioRespostaDTO usuario = usuarioService.cadastrar(dados);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(usuario);
    }
}
