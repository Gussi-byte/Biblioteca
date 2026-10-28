package com.library.demo.emprestimo.web.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.RestController;

import com.library.demo.emprestimo.aplicacao.dto.EmprestimoCriacaoRequest;
import com.library.demo.emprestimo.aplicacao.dto.EmprestimoPerfilResponse;
import com.library.demo.emprestimo.aplicacao.dto.AtendimentoReservaRequest;
import com.library.demo.emprestimo.aplicacao.dto.AtendimentoReservaResponse;
import com.library.demo.reserva.aplicacao.dto.ReservaResponse;
import com.library.demo.usuario.seguranca.FachadaUsuarioAutenticado;
import com.library.demo.emprestimo.aplicacao.AtendimentoReservaService;
import com.library.demo.emprestimo.aplicacao.EmprestimoService;

/**
 * API de empréstimos. Separa as operações do leitor autenticado das ações de
 * gestão protegidas por perfil no caminho administrativo.
 */
@RestController
@RequestMapping("/api/emprestimos")
public class EmprestimoRestController {
    private final EmprestimoService service;
    private final AtendimentoReservaService atendimentoReservas;
    private final FachadaUsuarioAutenticado autenticado;

    public EmprestimoRestController(
            EmprestimoService service,
            AtendimentoReservaService atendimentoReservas,
            FachadaUsuarioAutenticado autenticado) {
        this.service = service;
        this.atendimentoReservas = atendimentoReservas;
        this.autenticado = autenticado;
    }

    @GetMapping("/me")
    public List<EmprestimoPerfilResponse> meusEmprestimos() {
        return service.listarDoUsuario(autenticado.obter().getId());
    }

    @GetMapping
    public List<Map<String, Object>> listar() {
        return service.listar();
    }

    @GetMapping("/opcoes")
    public Map<String, Object> opcoes() {
        return service.opcoes();
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> criar(@RequestBody EmprestimoCriacaoRequest dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.criar(dto));
    }

    @GetMapping("/reservas-aprovadas")
    public List<ReservaResponse> reservasAprovadas() {
        return atendimentoReservas.listarAprovadas();
    }

    @PostMapping("/reservas/{reservaId}/atender")
    public ResponseEntity<AtendimentoReservaResponse> atenderReserva(
            @PathVariable Long reservaId,
            @RequestBody AtendimentoReservaRequest dados) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(atendimentoReservas.atender(reservaId, dados));
    }

    @PatchMapping("/{id}/devolver")
    public Map<String, Object> devolver(@PathVariable Long id) {
        return service.devolver(id);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> excluir(@PathVariable Long id) {

        service.excluir(id);

        return ResponseEntity.noContent().build();
    }
}
