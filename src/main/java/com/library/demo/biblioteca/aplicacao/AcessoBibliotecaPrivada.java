package com.library.demo.biblioteca.aplicacao;

import java.util.Optional;
import com.library.demo.biblioteca.dominio.*;
import com.library.demo.biblioteca.persistencia.VinculoUsuarioBibliotecaRepository;
import com.library.demo.usuario.seguranca.FachadaUsuarioAutenticado;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/** Revalida conta e vínculo atuais, inclusive nas consultas do acervo. */
@Component
public class AcessoBibliotecaPrivada {
    private final FachadaUsuarioAutenticado contas;
    private final VinculoUsuarioBibliotecaRepository vinculos;
    public AcessoBibliotecaPrivada(FachadaUsuarioAutenticado contas, VinculoUsuarioBibliotecaRepository vinculos) {
        this.contas = contas; this.vinculos = vinculos;
    }
    public Optional<Long> contaAtiva(Authentication autenticacao) {
        return contas.localizar(autenticacao).filter(u -> Boolean.TRUE.equals(u.getAtivo())).map(u -> u.getId());
    }
    public boolean permitido(Biblioteca biblioteca, Authentication autenticacao) {
        return biblioteca.getVisibilidade() == VisibilidadeBiblioteca.PUBLICA
                || contaAtiva(autenticacao).filter(id ->
                    vinculos.existsByUsuarioIdAndBibliotecaIdAndAtivoTrue(id, biblioteca.getId())).isPresent();
    }
    public void exigir(Biblioteca biblioteca) {
        if (!permitido(biblioteca, SecurityContextHolder.getContext().getAuthentication()))
            throw new ExcecaoAcessoBiblioteca("Esta biblioteca exige um vínculo autorizado.");
    }
}
