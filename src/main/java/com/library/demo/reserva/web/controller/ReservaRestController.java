package com.library.demo.reserva.web.controller;

import java.util.List;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.http.CacheControl;
import com.library.demo.reserva.aplicacao.dto.ReservaAcervoResponse;
import com.library.demo.reserva.aplicacao.dto.PaginaReservasResponse;
import com.library.demo.reserva.dominio.SituacaoReservas;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.library.demo.reserva.aplicacao.dto.ReservaCriacaoRequest;
import com.library.demo.reserva.aplicacao.dto.ReservaResponse;
import com.library.demo.usuario.dominio.Usuario;
import com.library.demo.usuario.seguranca.FachadaUsuarioAutenticado;
import com.library.demo.reserva.aplicacao.ReservaService;

/**
 * Endpoints da área do leitor para criar, listar e cancelar as próprias
 * reservas, sempre usando a identidade da sessão autenticada.
 */
@RestController
@RequestMapping("/api/reservas")
public class ReservaRestController {

    private final ReservaService reservaService;
    private final FachadaUsuarioAutenticado usuarioAutenticado;

    public ReservaRestController(
            ReservaService reservaService,
            FachadaUsuarioAutenticado usuarioAutenticado) {
        this.reservaService = reservaService;
        this.usuarioAutenticado = usuarioAutenticado;
    }

    @GetMapping("/minhas")
    public ResponseEntity<PaginaReservasResponse> listarMinhas(@RequestParam(defaultValue = "0") int pagina,
            @RequestParam(defaultValue = "20") int tamanho,
            @RequestParam(defaultValue = "TODAS") SituacaoReservas situacao) {
        Usuario usuario = usuarioAutenticado.obter();
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(reservaService.listarDoUsuario(usuario.getId(), pagina, tamanho, situacao));
    }

    @GetMapping("/minhas/no-acervo")
    public ResponseEntity<List<ReservaAcervoResponse>> consultarNoAcervo(@RequestParam List<Long> obras) {
        Usuario usuario = usuarioAutenticado.obter();
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(reservaService.consultarNoAcervo(usuario.getId(), obras));
    }

    @PostMapping
    public ResponseEntity<ReservaResponse> criar(@RequestBody ReservaCriacaoRequest dto) {
        if (dto == null) {
            throw new IllegalArgumentException("Os dados da reserva são obrigatórios.");
        }

        Usuario usuario = usuarioAutenticado.obter();
        ReservaResponse reserva = reservaService
                .criarParaUsuario(usuario.getId(), dto.obraId());

        return ResponseEntity.status(HttpStatus.CREATED).body(reserva);
    }

    @PatchMapping("/{id}/cancelar")
    public ReservaResponse cancelar(@PathVariable Long id) {
        Usuario usuario = usuarioAutenticado.obter();
        return reservaService.cancelarDoUsuario(id, usuario.getId());
    }
}
