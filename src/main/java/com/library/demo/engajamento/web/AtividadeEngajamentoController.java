package com.library.demo.engajamento.web;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;
import com.library.demo.engajamento.dominio.PaginaEngajamento;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Recebe apenas um sinal de presença; duração, conta e etapas nunca vêm do corpo do pedido. */
@RestController
public class AtividadeEngajamentoController {
    private final RegistroNavegacaoEngajamento registro;
    public AtividadeEngajamentoController(RegistroNavegacaoEngajamento registro) { this.registro = registro; }
    public record Atividade(@NotBlank @Size(max = 40) String pagina) {}
    @PostMapping("/api/engajamento/atividade")
    public ResponseEntity<Void> atividade(@Valid @RequestBody Atividade atividade,
            @RequestHeader("X-Engajamento-Conta") long conta, HttpServletRequest requisicao) {
        if (PaginaEngajamento.porCodigo(atividade.pagina()).isEmpty()) return ResponseEntity.badRequest().build();
        if (!registro.atividade(requisicao, conta)) return ResponseEntity.status(409).build();
        return ResponseEntity.noContent().build();
    }
}
