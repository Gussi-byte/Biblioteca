package com.library.demo.notificacao.web.controller;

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

import com.library.demo.notificacao.aplicacao.dto.NotificacaoResponse;
import com.library.demo.usuario.dominio.Usuario;
import com.library.demo.usuario.seguranca.FachadaUsuarioAutenticado;
import com.library.demo.notificacao.aplicacao.ServicoNotificacao;

/**
 * API da central de notificações do usuário autenticado. Todas as alterações
 * são filtradas pelo dono para impedir leitura ou exclusão de registros alheios.
 */
@RestController
@RequestMapping("/api/notificacoes")
public class ControladorRestNotificacao {

        private final ServicoNotificacao servicoNotificacao;
        private final FachadaUsuarioAutenticado usuarioAutenticado;

        public ControladorRestNotificacao(
                        ServicoNotificacao servicoNotificacao,
                        FachadaUsuarioAutenticado usuarioAutenticado) {
                this.servicoNotificacao = servicoNotificacao;
                this.usuarioAutenticado = usuarioAutenticado;
        }

        @GetMapping
        public List<NotificacaoResponse> listarMinhas() {

                Usuario usuario = usuarioAutenticado.obter();

                return servicoNotificacao.listarDoUsuario(
                                usuario.getId());
        }

        @GetMapping("/nao-lidas/contagem")
        public Map<String, Long> contarNaoLidas() {

                Usuario usuario = usuarioAutenticado.obter();

                long quantidade = servicoNotificacao.contarNaoLidas(
                                usuario.getId());

                return Map.of(
                                "quantidade",
                                quantidade);
        }

        @PatchMapping("/{id}/ler")
        public NotificacaoResponse marcarComoLida(
                        @PathVariable Long id) {

                Usuario usuario = usuarioAutenticado.obter();

                return servicoNotificacao.marcarComoLida(
                                id,
                                usuario.getId());
        }

        @PatchMapping("/ler-todas")
        public Map<String, Integer> marcarTodasComoLidas() {

                Usuario usuario = usuarioAutenticado.obter();

                int quantidade = servicoNotificacao.marcarTodasComoLidas(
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

                servicoNotificacao.excluirDoUsuario(
                                id,
                                usuario.getId());
        }
}
