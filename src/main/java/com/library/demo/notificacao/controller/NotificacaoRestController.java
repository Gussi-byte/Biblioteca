package com.library.demo.notificacao.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.library.demo.notificacao.dto.NotificacaoRespostaDTO;
import com.library.demo.usuario.model.Usuario;
import com.library.demo.usuario.security.UsuarioAutenticadoFacade;
import com.library.demo.notificacao.service.NotificacaoService;

/**
 * API da central de notificações do usuário autenticado. Todas as alterações
 * são filtradas pelo dono para impedir leitura ou exclusão de registros alheios.
 */
@RestController
@RequestMapping("/api/notificacoes")
public class NotificacaoRestController {

        private final NotificacaoService notificacaoService;
        private final UsuarioAutenticadoFacade usuarioAutenticado;

        public NotificacaoRestController(
                        NotificacaoService notificacaoService,
                        UsuarioAutenticadoFacade usuarioAutenticado) {
                this.notificacaoService = notificacaoService;
                this.usuarioAutenticado = usuarioAutenticado;
        }

        @GetMapping
        public List<NotificacaoRespostaDTO> listarMinhas() {

                Usuario usuario = usuarioAutenticado.obter();

                return notificacaoService.listarDoUsuario(
                                usuario.getId());
        }

        @GetMapping("/nao-lidas/contagem")
        public Map<String, Long> contarNaoLidas() {

                Usuario usuario = usuarioAutenticado.obter();

                long quantidade = notificacaoService.contarNaoLidas(
                                usuario.getId());

                return Map.of(
                                "quantidade",
                                quantidade);
        }

        @PatchMapping("/{id}/ler")
        public NotificacaoRespostaDTO marcarComoLida(
                        @PathVariable Long id) {

                Usuario usuario = usuarioAutenticado.obter();

                return notificacaoService.marcarComoLida(
                                id,
                                usuario.getId());
        }

        @PatchMapping("/ler-todas")
        public Map<String, Integer> marcarTodasComoLidas() {

                Usuario usuario = usuarioAutenticado.obter();

                int quantidade = notificacaoService.marcarTodasComoLidas(
                                usuario.getId());

                return Map.of(
                                "quantidade",
                                quantidade);
        }

        @DeleteMapping("/{id}")
        @ResponseStatus(HttpStatus.NO_CONTENT)
        public void excluir(
                        @PathVariable Long id) {

                Usuario usuario = usuarioAutenticado.obter();

                notificacaoService.excluirDoUsuario(
                                id,
                                usuario.getId());
        }
}
