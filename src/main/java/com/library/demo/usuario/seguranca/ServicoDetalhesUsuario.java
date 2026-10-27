package com.library.demo.usuario.seguranca;

import com.library.demo.biblioteca.dominio.ExcecaoAcessoBiblioteca;
import com.library.demo.biblioteca.dominio.VinculoUsuarioBiblioteca;
import com.library.demo.biblioteca.aplicacao.ServicoVinculoBiblioteca;
import com.library.demo.usuario.dominio.Usuario;
import com.library.demo.usuario.persistencia.UsuarioRepository;

import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

/**
 * Adapta a conta local ao Spring Security para o login com e-mail e senha.
 */
@Service
public class ServicoDetalhesUsuario implements UserDetailsService {

    private final UsuarioRepository repositorioUsuario;
    private final ServicoVinculoBiblioteca servicoVinculo;

    public ServicoDetalhesUsuario(
            UsuarioRepository repositorioUsuario,
            ServicoVinculoBiblioteca servicoVinculo) {
        this.repositorioUsuario = repositorioUsuario;
        this.servicoVinculo = servicoVinculo;
    }

    @Override
    public UserDetails loadUserByUsername(String email)
            throws UsernameNotFoundException {

        Usuario usuario = repositorioUsuario
                .findByEmailIgnoreCase(email)
                .orElseThrow(() ->
                        new UsernameNotFoundException(
                                "Usuário não encontrado"));

        if (usuario.getSenha() == null || usuario.getSenha().isBlank()) {
            throw new UsernameNotFoundException(
                    "Esta conta utiliza login pelo Google");
        }

        VinculoUsuarioBiblioteca vinculo;
        try {
            vinculo = servicoVinculo.obterVinculoAtual(usuario);
        } catch (ExcecaoAcessoBiblioteca excecao) {
            throw new UsernameNotFoundException(
                    "Usuário não encontrado",
                    excecao);
        }

        return User.builder()
                .username(usuario.getEmail())
                .password(usuario.getSenha())
                .roles(Boolean.TRUE.equals(vinculo.getAtivo())
                        ? vinculo.getPerfil().name()
                        : "SUSPENSO")
                .disabled(!usuario.getAtivo())
                .build();
    }
}
