package com.library.demo.emprestimo.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.library.demo.emprestimo.dto.DecisaoRenovacaoDTO;
import com.library.demo.emprestimo.dto.SolicitacaoRenovacaoDTO;
import com.library.demo.emprestimo.service.RenovacaoService;
import com.library.demo.usuario.security.UsuarioAutenticadoFacade;

@RestController
public class RenovacaoRestController {
    private final RenovacaoService service;
    private final UsuarioAutenticadoFacade autenticado;

    public RenovacaoRestController(RenovacaoService service, UsuarioAutenticadoFacade autenticado) {
        this.service = service;
        this.autenticado = autenticado;
    }

    @PostMapping("/api/renovacoes/emprestimos/{emprestimoId}")
    public ResponseEntity<SolicitacaoRenovacaoDTO> solicitar(@PathVariable Long emprestimoId) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.solicitar(emprestimoId, autenticado.obter().getId()));
    }

    @GetMapping("/api/renovacoes/me")
    public List<SolicitacaoRenovacaoDTO> meusPedidos() {
        return service.meusPedidos(autenticado.obter().getId());
    }

    @GetMapping("/api/admin/renovacoes/pendentes")
    public List<SolicitacaoRenovacaoDTO> pendentes() {
        return service.pendentes();
    }

    @PatchMapping("/api/admin/renovacoes/{id}/aprovar")
    public SolicitacaoRenovacaoDTO aprovar(@PathVariable Long id,
            @RequestBody(required = false) DecisaoRenovacaoDTO dto) {
        return service.aprovar(id, dto);
    }

    @PatchMapping("/api/admin/renovacoes/{id}/rejeitar")
    public SolicitacaoRenovacaoDTO rejeitar(@PathVariable Long id,
            @RequestBody(required = false) DecisaoRenovacaoDTO dto) {
        return service.rejeitar(id, dto == null ? null : dto.observacao());
    }
}
