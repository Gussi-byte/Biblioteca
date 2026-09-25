package com.library.demo.usuario.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.library.demo.usuario.dto.CadastroUsuarioDTO;
import com.library.demo.usuario.dto.UsuarioRespostaDTO;
import com.library.demo.usuario.security.UsuarioAutenticadoFacade;
import com.library.demo.usuario.service.UsuarioService;

import jakarta.validation.Valid;

/** API de cadastro local e consulta do perfil do usuário autenticado. */
@RestController
@RequestMapping("/api/usuarios")
public class UsuarioRestController {

    private final UsuarioService usuarioService;
    private final UsuarioAutenticadoFacade autenticado;

    public UsuarioRestController(
            UsuarioService usuarioService,
            UsuarioAutenticadoFacade autenticado) {
        this.usuarioService = usuarioService;
        this.autenticado = autenticado;
    }

    @GetMapping("/me")
    public UsuarioRespostaDTO meusDados() {
        return usuarioService.buscarPerfil(autenticado.obter());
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
