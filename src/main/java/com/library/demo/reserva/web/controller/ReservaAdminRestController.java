package com.library.demo.reserva.web.controller;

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

import com.library.demo.reserva.aplicacao.dto.ReservaAdministrativaCriacaoRequest;
import com.library.demo.reserva.aplicacao.dto.ReservaResponse;
import com.library.demo.reserva.aplicacao.ReservaService;

/**
 * Endpoints administrativos para consultar, criar e decidir reservas em nome
 * dos leitores.
 */
@RestController
@RequestMapping("/api/admin/reservas")
public class ReservaAdminRestController {

    private final ReservaService reservaService;

    public ReservaAdminRestController(ReservaService reservaService) {
        this.reservaService = reservaService;
    }

    @GetMapping
    public List<ReservaResponse> listar() {
        return reservaService.listarTodas();
    }

    @PostMapping
    public ResponseEntity<ReservaResponse> criar(@RequestBody ReservaAdministrativaCriacaoRequest dto) {
        if (dto == null) {
            throw new IllegalArgumentException("Os dados da reserva são obrigatórios.");
        }

        ReservaResponse reserva = reservaService
                .criarAdministrativa(dto.usuarioId(), dto.obraId());

        return ResponseEntity.status(HttpStatus.CREATED).body(reserva);
    }

    @PatchMapping("/{id}/aprovar")
    public ReservaResponse aprovar(@PathVariable Long id) {
        return reservaService.aprovarAdministrativa(id);
    }

    @PatchMapping("/{id}/rejeitar")
    public ReservaResponse rejeitar(@PathVariable Long id) {
        return reservaService.rejeitarAdministrativa(id);
    }

    @PatchMapping("/{id}/cancelar")
    public ReservaResponse cancelar(@PathVariable Long id) {
        return reservaService.cancelarAdministrativa(id);
    }
}
