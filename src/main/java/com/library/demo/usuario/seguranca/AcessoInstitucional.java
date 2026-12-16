package com.library.demo.usuario.seguranca;

import java.util.Arrays;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import com.library.demo.biblioteca.aplicacao.ServicoBibliotecaAtual;
import com.library.demo.biblioteca.dominio.ExcecaoAcessoBiblioteca;
import com.library.demo.biblioteca.persistencia.VinculoUsuarioBibliotecaRepository;
import com.library.demo.usuario.dominio.PerfilUsuario;

/** O cargo da sessão limita a entrada; a conta e o vínculo atuais confirmam a permissão. */
@Component
public class AcessoInstitucional {
    private final FachadaUsuarioAutenticado contas;
    private final ServicoBibliotecaAtual bibliotecaAtual;
    private final VinculoUsuarioBibliotecaRepository vinculos;

    public AcessoInstitucional(FachadaUsuarioAutenticado contas, ServicoBibliotecaAtual bibliotecaAtual,
            VinculoUsuarioBibliotecaRepository vinculos) {
        this.contas = contas; this.bibliotecaAtual = bibliotecaAtual; this.vinculos = vinculos;
    }

    @Transactional(readOnly = true)
    public boolean permitido(Authentication autenticacao, PerfilUsuario... perfis) {
        if (autenticacao == null || Arrays.stream(perfis).noneMatch(perfil -> autenticacao.getAuthorities()
                .stream().anyMatch(papel -> papel.getAuthority().equals("ROLE_" + perfil.name())))) return false;
        var conta = contas.localizar(autenticacao).filter(u -> Boolean.TRUE.equals(u.getAtivo()));
        if (conta.isEmpty()) return false;
        try {
            var biblioteca = bibliotecaAtual.obter();
            return vinculos.findByUsuarioIdAndBibliotecaIdAndAtivoTrue(conta.get().getId(), biblioteca.getId())
                    .filter(v -> Arrays.asList(perfis).contains(v.getPerfil())).isPresent();
        } catch (ExcecaoAcessoBiblioteca e) {
            return false;
        }
    }
}
