package com.library.demo.controller;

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

import com.library.demo.dto.NovaReservaDTO;
import com.library.demo.dto.ReservaRespostaDTO;
import com.library.demo.model.Usuario;
import com.library.demo.security.UsuarioAutenticadoFacade;
import com.library.demo.service.ReservaService;

@RestController
@RequestMapping("/api/reservas")
public class ReservaRestController {

    private final ReservaService reservaService;
    private final UsuarioAutenticadoFacade usuarioAutenticado;

    public ReservaRestController(
            ReservaService reservaService,
            UsuarioAutenticadoFacade usuarioAutenticado
    ) {
        this.reservaService = reservaService;
        this.usuarioAutenticado = usuarioAutenticado;
    }

    @GetMapping("/minhas")
    public List<ReservaRespostaDTO> listarMinhas() {
        Usuario usuario = usuarioAutenticado.obter();
        return reservaService.listarDoUsuario(usuario.getId());
    }

    @PostMapping
    public ResponseEntity<ReservaRespostaDTO> criar(@RequestBody NovaReservaDTO dto) {
        if (dto == null) {
            throw new IllegalArgumentException("Os dados da reserva são obrigatórios.");
        }

        Usuario usuario = usuarioAutenticado.obter();
        ReservaRespostaDTO reserva = reservaService
                .criarParaUsuario(usuario.getId(), dto.obraId());

        return ResponseEntity.status(HttpStatus.CREATED).body(reserva);
    }

    @PatchMapping("/{id}/cancelar")
    public ReservaRespostaDTO cancelar(@PathVariable Long id) {
        Usuario usuario = usuarioAutenticado.obter();
        return reservaService.cancelarDoUsuario(id, usuario.getId());
    }
}
