package com.library.demo.usuario.seguranca;

import java.util.Comparator;
import java.util.List;

import org.springframework.security.core.AuthenticatedPrincipal;
import org.springframework.security.core.session.SessionInformation;
import org.springframework.security.core.session.SessionRegistryImpl;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.authentication.session.SessionAuthenticationException;
import org.springframework.stereotype.Component;

import com.library.demo.configuracao.PropriedadesSessoes;
import com.library.demo.usuario.persistencia.UsuarioRepository;

/** Agrupa login local/OIDC/Remember-Me pelo ID global, independentemente de roles. */
@Component
public class RegistroSessoesConta extends SessionRegistryImpl {
    private final UsuarioRepository usuarios;
    private final PropriedadesSessoes propriedades;
    private final Object registro = new Object();

    public RegistroSessoesConta(UsuarioRepository usuarios, PropriedadesSessoes propriedades) {
        this.usuarios = usuarios;
        this.propriedades = propriedades;
    }

    @Override
    public List<SessionInformation> getAllSessions(Object principal, boolean incluirExpiradas) {
        return super.getAllSessions(conta(principal), incluirExpiradas);
    }

    @Override
    public void registerNewSession(String sessaoId, Object principal) {
        Long contaId = conta(principal);
        // A consulta de identidade fica fora da seção crítica. A inclusão e a
        // expiração são atômicas mesmo quando dois logins passam juntos pelo DSL.
        synchronized (registro) {
            super.registerNewSession(sessaoId, contaId);
            List<SessionInformation> anteriores = super.getAllSessions(contaId, false).stream()
                    .filter(sessao -> !sessao.getSessionId().equals(sessaoId))
                    .sorted(Comparator.comparing(sessao -> sessao.getLastRequest()))
                    .toList();
            int excedentes = anteriores.size() + 1 - propriedades.getMaximoPorConta();
            for (int i = 0; i < excedentes; i++) {
                anteriores.get(i).expireNow();
            }
        }
    }

    private Long conta(Object principal) {
        if (principal instanceof Long id) return id;
        String identidade;
        if (principal instanceof UserDetails usuario) identidade = usuario.getUsername();
        else if (principal instanceof AuthenticatedPrincipal usuario) identidade = usuario.getName();
        else if (principal instanceof String valor) identidade = valor;
        else throw new SessionAuthenticationException("A identidade da sessão não foi reconhecida.");
        return usuarios.findByIdentidade(identidade)
                .filter(usuario -> Boolean.TRUE.equals(usuario.getAtivo()))
                .map(usuario -> usuario.getId())
                .orElseThrow(() -> new SessionAuthenticationException("A conta da sessão não está disponível."));
    }
}
