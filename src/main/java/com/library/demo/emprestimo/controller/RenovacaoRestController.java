package com.library.demo.emprestimo.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.library.demo.emprestimo.dto.DecisaoRenovacaoDTO;
import com.library.demo.emprestimo.dto.SolicitacaoRenovacaoDTO;
import com.library.demo.emprestimo.service.RenovacaoService;
import com.library.demo.usuario.seguranca.FachadaUsuarioAutenticado;

/**
 * API do fluxo de renovação: o leitor solicita e acompanha seus pedidos,
 * enquanto a equipe da biblioteca aprova ou rejeita os pendentes.
 */
@RestController
@RequestMapping("/api")
public class RenovacaoRestController {
    private final RenovacaoService service;
    private final FachadaUsuarioAutenticado autenticado;

    public RenovacaoRestController(RenovacaoService service, FachadaUsuarioAutenticado autenticado) {
        this.service = service;
        this.autenticado = autenticado;
    }

    @PostMapping("/renovacoes/emprestimos/{emprestimoId}")
    public ResponseEntity<SolicitacaoRenovacaoDTO> solicitar(@PathVariable Long emprestimoId) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.solicitar(emprestimoId, autenticado.obter().getId()));
    }

    @GetMapping("/renovacoes/me")
    public List<SolicitacaoRenovacaoDTO> meusPedidos() {
        return service.meusPedidos(autenticado.obter().getId());
    }

    @GetMapping("/admin/renovacoes/pendentes")
    public List<SolicitacaoRenovacaoDTO> pendentes() {
        return service.pendentes();
    }

    @PatchMapping("/admin/renovacoes/{id}/aprovar")
    public SolicitacaoRenovacaoDTO aprovar(@PathVariable Long id,
            @RequestBody(required = false) DecisaoRenovacaoDTO dto) {
        return service.aprovar(id, dto);
    }

    @PatchMapping("/admin/renovacoes/{id}/rejeitar")
    public SolicitacaoRenovacaoDTO rejeitar(@PathVariable Long id,
            @RequestBody(required = false) DecisaoRenovacaoDTO dto) {
        return service.rejeitar(id, dto == null ? null : dto.observacao());
    }
}
