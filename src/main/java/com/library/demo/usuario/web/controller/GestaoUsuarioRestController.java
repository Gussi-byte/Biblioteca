package com.library.demo.usuario.web.controller;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.ResponseStatus;

import com.library.demo.notificacao.aplicacao.dto.NotificacaoResponse;
import com.library.demo.usuario.aplicacao.GestaoUsuarioService;
import com.library.demo.usuario.aplicacao.ConsultaGestaoUsuariosService;
import com.library.demo.usuario.aplicacao.dto.UsuariosGestaoPaginaResponse;
import com.library.demo.usuario.aplicacao.dto.UsuarioExclusaoResponse;
import com.library.demo.usuario.aplicacao.dto.UsuarioGestaoResponse;
import com.library.demo.usuario.aplicacao.dto.UsuarioHistoricoResponse;
import com.library.demo.usuario.aplicacao.dto.UsuarioMensagemRequest;
import com.library.demo.usuario.aplicacao.dto.UsuarioPerfilGestaoRequest;
import com.library.demo.usuario.aplicacao.dto.UsuarioStatusGestaoRequest;
import com.library.demo.usuario.seguranca.FachadaUsuarioAutenticado;

import jakarta.validation.Valid;

/** API administrativa de usuários da biblioteca atual. */
@RestController
@RequestMapping("/api/gestao/usuarios")
public class GestaoUsuarioRestController {

    private final GestaoUsuarioService gestao;
    private final FachadaUsuarioAutenticado autenticado;
    private final ConsultaGestaoUsuariosService consultas;

    public GestaoUsuarioRestController(
            GestaoUsuarioService gestao,
            FachadaUsuarioAutenticado autenticado,
            ConsultaGestaoUsuariosService consultas) {
        this.gestao = gestao;
        this.autenticado = autenticado;
        this.consultas = consultas;
    }

    @GetMapping
    public UsuariosGestaoPaginaResponse listar(
            @RequestParam(defaultValue = "0") int pagina,
            @RequestParam(defaultValue = "10") int tamanho,
            @RequestParam(defaultValue = "") String busca,
            @RequestParam(defaultValue = "") String perfil,
            @RequestParam(defaultValue = "") String status) {
        return consultas.listar(autenticado.obter().getId(), pagina, tamanho, busca, perfil, status);
    }

    @GetMapping("/{usuarioId}/historico")
    public UsuarioHistoricoResponse consultarHistorico(
            @PathVariable Long usuarioId) {
        return gestao.consultarHistorico(
                autenticado.obter().getId(),
                usuarioId);
    }

    @PatchMapping("/{usuarioId}/perfil")
    public UsuarioGestaoResponse alterarPerfil(
            @PathVariable Long usuarioId,
            @Valid @RequestBody UsuarioPerfilGestaoRequest dados) {
        return gestao.alterarPerfil(
                autenticado.obter().getId(),
                usuarioId,
                dados.getPerfil());
    }

    @PatchMapping("/{usuarioId}/status")
    public UsuarioGestaoResponse alterarStatus(
            @PathVariable Long usuarioId,
            @Valid @RequestBody UsuarioStatusGestaoRequest dados) {
        return gestao.alterarStatus(
                autenticado.obter().getId(),
                usuarioId,
                Boolean.TRUE.equals(dados.getAtivo()));
    }

    @PostMapping("/{usuarioId}/notificacoes")
    @ResponseStatus(HttpStatus.CREATED)
    public NotificacaoResponse enviarMensagem(
            @PathVariable Long usuarioId,
            @Valid @RequestBody UsuarioMensagemRequest dados) {
        return gestao.enviarMensagem(
                autenticado.obter().getId(),
                usuarioId,
                dados.getMensagem());
    }

    @GetMapping("/{usuarioId}/exclusao")
    public UsuarioExclusaoResponse consultarExclusao(
            @PathVariable Long usuarioId) {
        return gestao.consultarExclusao(
                autenticado.obter().getId(),
                usuarioId);
    }

    @DeleteMapping("/{usuarioId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void excluirConta(@PathVariable Long usuarioId) {
        gestao.excluirConta(
                autenticado.obter().getId(),
                usuarioId);
    }

    @PostMapping("/{usuarioId}/historico/{alteracaoId}/reverter")
    public UsuarioGestaoResponse reverterAlteracao(
            @PathVariable Long usuarioId,
            @PathVariable Long alteracaoId) {
        return gestao.reverterAlteracao(
                autenticado.obter().getId(),
                usuarioId,
                alteracaoId);
    }
}
