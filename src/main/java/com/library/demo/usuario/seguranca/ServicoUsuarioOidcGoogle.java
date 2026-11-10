package com.library.demo.usuario.seguranca;

import java.util.List;

import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserRequest;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserService;
import org.springframework.security.oauth2.core.oidc.user.DefaultOidcUser;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.stereotype.Service;

import com.library.demo.biblioteca.aplicacao.ServicoVinculoBiblioteca;
import com.library.demo.usuario.dominio.Usuario;
import com.library.demo.usuario.aplicacao.GoogleAccountService;

/**
 * Converte a identidade OIDC do Google em uma conta local conforme o contexto
 * salvo na sessão e devolve ao Spring as permissões dessa conta.
 */
@Service
public class ServicoUsuarioOidcGoogle {

    private final OidcUserService servicoOidcPadrao = new OidcUserService();
    private final GoogleAccountService servicoContaGoogle;
    private final ServicoVinculoBiblioteca servicoVinculo;

    public ServicoUsuarioOidcGoogle(
            GoogleAccountService servicoContaGoogle,
            ServicoVinculoBiblioteca servicoVinculo) {
        this.servicoContaGoogle = servicoContaGoogle;
        this.servicoVinculo = servicoVinculo;
    }

    public OidcUser loadUser(OidcUserRequest requisicaoUsuario) {
        OidcUser usuarioGoogle = servicoOidcPadrao.loadUser(requisicaoUsuario);

        SessaoOAuthGoogle.Contexto contexto = SessaoOAuthGoogle.consultar();
        Usuario usuarioLocal = switch (contexto.fluxo()) {
            case LOGIN -> servicoContaGoogle.autenticar(
                    usuarioGoogle.getSubject(),
                    usuarioGoogle.getEmail(),
                    usuarioGoogle.getEmailVerified(),
                    usuarioGoogle.getPicture());
            case CADASTRO -> servicoContaGoogle.cadastrar(
                    usuarioGoogle.getSubject(),
                    usuarioGoogle.getEmail(),
                    usuarioGoogle.getEmailVerified(),
                    usuarioGoogle.getFullName(),
                    usuarioGoogle.getPicture());
            case VINCULO -> servicoContaGoogle.vincular(
                    contexto.usuarioId(),
                    usuarioGoogle.getSubject(),
                    usuarioGoogle.getEmail(),
                    usuarioGoogle.getEmailVerified(),
                    usuarioGoogle.getPicture());
        };

        String papel = "PORTAL";
        // Vincular o Google pelo perfil preserva o contexto institucional já aberto.
        if (contexto.fluxo() == SessaoOAuthGoogle.Fluxo.VINCULO) {
            var vinculo = servicoVinculo.obterVinculoAtual(usuarioLocal);
            papel = Boolean.TRUE.equals(vinculo.getAtivo())
                    ? vinculo.getPerfil().name() : "SUSPENSO";
        }
        List<SimpleGrantedAuthority> autoridades = List.of(
                new SimpleGrantedAuthority("ROLE_" + papel));

        if (usuarioGoogle.getUserInfo() == null) {
            return new DefaultOidcUser(
                    autoridades,
                    usuarioGoogle.getIdToken(),
                    "sub");
        }

        return new DefaultOidcUser(
                autoridades,
                usuarioGoogle.getIdToken(),
                usuarioGoogle.getUserInfo(),
                "sub");
    }
}
