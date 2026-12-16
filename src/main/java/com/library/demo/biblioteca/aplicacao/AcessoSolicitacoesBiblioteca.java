package com.library.demo.biblioteca.aplicacao;

import com.library.demo.usuario.dominio.Usuario;
import com.library.demo.usuario.seguranca.AcessoAdministrativoPortal;
import com.library.demo.usuario.seguranca.FachadaUsuarioAutenticado;
import org.springframework.security.core.Authentication;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;

/** Conta global ativa; o cargo de uma biblioteca nunca concede revisão de pedidos. */
@Component
public class AcessoSolicitacoesBiblioteca {
    private final FachadaUsuarioAutenticado contas;
    private final AcessoAdministrativoPortal administracao;
    public AcessoSolicitacoesBiblioteca(FachadaUsuarioAutenticado contas, AcessoAdministrativoPortal administracao) {
        this.contas = contas;
        this.administracao = administracao;
    }
    public Usuario conta(Authentication autenticacao) {
        return contas.localizar(autenticacao).filter(u -> Boolean.TRUE.equals(u.getAtivo()))
                .orElseThrow(() -> new AccessDeniedException("Entre com uma conta ativa."));
    }
    public Usuario moderador(Authentication autenticacao) {
        Usuario conta = conta(autenticacao);
        if (!administracao.permitido(conta)) throw new AccessDeniedException("Revisão restrita à administração do portal.");
        return conta;
    }
}
