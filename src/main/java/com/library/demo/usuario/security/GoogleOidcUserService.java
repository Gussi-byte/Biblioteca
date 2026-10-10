package com.library.demo.usuario.security;

import java.util.List;

import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserRequest;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserService;
import org.springframework.security.oauth2.core.oidc.user.DefaultOidcUser;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.stereotype.Service;

import com.library.demo.usuario.model.Usuario;
import com.library.demo.usuario.service.GoogleAccountService;

/**
 * Converte a identidade OIDC do Google em uma conta local conforme o contexto
 * salvo na sessão e devolve ao Spring as permissões dessa conta.
 */
@Service
public class GoogleOidcUserService {

    private final OidcUserService delegate = new OidcUserService();
    private final GoogleAccountService googleAccountService;

    public GoogleOidcUserService(GoogleAccountService googleAccountService) {
        this.googleAccountService = googleAccountService;
    }

    public OidcUser loadUser(OidcUserRequest userRequest) {
        OidcUser usuarioGoogle = delegate.loadUser(userRequest);

        GoogleOAuthSession.Contexto contexto = GoogleOAuthSession.consultar();
        Usuario usuarioLocal = switch (contexto.fluxo()) {
            case LOGIN -> googleAccountService.autenticar(
                    usuarioGoogle.getSubject(),
                    usuarioGoogle.getEmail(),
                    usuarioGoogle.getEmailVerified(),
                    usuarioGoogle.getPicture());
            case CADASTRO -> googleAccountService.cadastrar(
                    usuarioGoogle.getSubject(),
                    usuarioGoogle.getEmail(),
                    usuarioGoogle.getEmailVerified(),
                    usuarioGoogle.getFullName(),
                    usuarioGoogle.getPicture());
            case VINCULO -> googleAccountService.vincular(
                    contexto.usuarioId(),
                    usuarioGoogle.getSubject(),
                    usuarioGoogle.getEmail(),
                    usuarioGoogle.getEmailVerified(),
                    usuarioGoogle.getPicture());
        };

        List<SimpleGrantedAuthority> autoridades = List.of(
                new SimpleGrantedAuthority(
                        "ROLE_" + usuarioLocal.getPerfil().name()));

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
