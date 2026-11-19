package com.library.demo.usuario.seguranca;

import java.util.List;
import java.util.Optional;

import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import com.library.demo.biblioteca.dominio.VinculoUsuarioBiblioteca;
import com.library.demo.usuario.dominio.Usuario;
import com.library.demo.usuario.persistencia.UsuarioRepository;

import jakarta.servlet.DispatcherType;
import jakarta.servlet.http.HttpServletRequest;

/**
 * Ponto único para resolver a identidade do Spring Security em uma entidade
 * local, evitando repetir essa lógica nos controllers.
 */
@Component
public class FachadaUsuarioAutenticado {
    private static final String IDENTIDADE_REQUISICAO = FachadaUsuarioAutenticado.class.getName() + ".identidade";

    private final UsuarioRepository repositorioUsuario;

    public FachadaUsuarioAutenticado(UsuarioRepository repositorioUsuario) {
        this.repositorioUsuario = repositorioUsuario;
    }

    public Usuario obter() {
        Authentication autenticacao = SecurityContextHolder
                .getContext()
                .getAuthentication();

        return localizar(autenticacao)
                .orElseThrow(() -> new IllegalStateException(
                        "Não existe usuário autenticado válido na sessão atual."
                ));
    }

    public Optional<Usuario> localizar(Authentication autenticacao) {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes contexto) {
            return localizar(autenticacao, contexto.getRequest());
        }
        return consultarIdentidade(autenticacao);
    }

    /** Reutiliza apenas a identidade de uma leitura administrativa síncrona. */
    public Optional<Usuario> localizar(Authentication autenticacao, HttpServletRequest requisicao) {
        if (autenticacao == null || !autenticacao.isAuthenticated()
                || autenticacao instanceof AnonymousAuthenticationToken || !leituraAdministrativa(requisicao)) {
            return consultarIdentidade(autenticacao);
        }
        String nome = autenticacao.getName();
        Object anterior = requisicao.getAttribute(IDENTIDADE_REQUISICAO);
        if (anterior instanceof IdentidadeResolvida identidade
                && identidade.autenticacao() == autenticacao && identidade.nome().equals(nome)) {
            return identidade.conta();
        }
        var conta = consultarIdentidade(autenticacao);
        requisicao.setAttribute(IDENTIDADE_REQUISICAO, new IdentidadeResolvida(autenticacao, nome, conta));
        return conta;
    }

    private boolean leituraAdministrativa(HttpServletRequest requisicao) {
        String rota = requisicao.getRequestURI().substring(requisicao.getContextPath().length());
        return requisicao.getDispatcherType() == DispatcherType.REQUEST && !requisicao.isAsyncStarted()
                && (requisicao.getMethod().equals("GET") || requisicao.getMethod().equals("HEAD"))
                && (rota.equals("/portal/administracao") || rota.startsWith("/portal/administracao/"));
    }

    private Optional<Usuario> consultarIdentidade(Authentication autenticacao) {
        if (autenticacao == null
                || !autenticacao.isAuthenticated()
                || autenticacao instanceof AnonymousAuthenticationToken) {
            return Optional.empty();
        }

        return repositorioUsuario.findByIdentidade(autenticacao.getName());
    }

    private record IdentidadeResolvida(Authentication autenticacao, String nome, Optional<Usuario> conta) { }

    /** Atualiza a autorização da sessão após a troca de biblioteca no portal. */
    public void atualizarPerfilInstitucional(
            Authentication autenticacao,
            VinculoUsuarioBiblioteca vinculo) {
        if (autenticacao == null || vinculo == null) {
            throw new IllegalArgumentException(
                    "A autenticação e o vínculo institucional são obrigatórios.");
        }

        String papel = Boolean.TRUE.equals(vinculo.getAtivo())
                ? vinculo.getPerfil().name()
                : "SUSPENSO";
        var atualizada = new UsernamePasswordAuthenticationToken(
                autenticacao.getPrincipal(),
                autenticacao.getCredentials(),
                List.of(new SimpleGrantedAuthority("ROLE_" + papel)));
        atualizada.setDetails(autenticacao.getDetails());
        salvarAutenticacao(atualizada, true);
    }

    /** Retira cargos institucionais ao voltar ao portal sem invalidar a sessão. */
    public void atualizarAutorizacaoPortal(Authentication autenticacao) {
        if (localizar(autenticacao).isEmpty()) {
            throw new IllegalStateException("Não existe conta autenticada válida.");
        }
        var atualizada = new UsernamePasswordAuthenticationToken(
                autenticacao.getPrincipal(), autenticacao.getCredentials(),
                List.of(new SimpleGrantedAuthority("ROLE_PORTAL")));
        atualizada.setDetails(autenticacao.getDetails());
        salvarAutenticacao(atualizada, true);
    }

    /** Mantém a sessão local válida quando o próprio usuário troca o e-mail. */
    public void atualizarIdentidadeLocal(
            String emailAnterior,
            String novoEmail) {
        Authentication atual = SecurityContextHolder
                .getContext()
                .getAuthentication();

        if (!(atual instanceof UsernamePasswordAuthenticationToken)
                || emailAnterior == null
                || novoEmail == null
                || !atual.getName().equalsIgnoreCase(emailAnterior)
                || emailAnterior.equalsIgnoreCase(novoEmail)) {
            return;
        }

        UsernamePasswordAuthenticationToken atualizado =
                new UsernamePasswordAuthenticationToken(
                        novoEmail,
                        atual.getCredentials(),
                        atual.getAuthorities());
        atualizado.setDetails(atual.getDetails());
        salvarAutenticacao(atualizado, false);
    }

    private void salvarAutenticacao(Authentication autenticacao, boolean renovarNavegacao) {
        var contexto = new org.springframework.security.core.context.SecurityContextImpl(autenticacao);
        SecurityContextHolder.setContext(contexto);
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes atributos) {
            var sessao = atributos.getRequest().getSession(false);
            if (sessao != null) {
                sessao.setAttribute(org.springframework.security.web.context.HttpSessionSecurityContextRepository
                        .SPRING_SECURITY_CONTEXT_KEY, contexto);
                if (renovarNavegacao) ContextoNavegacao.renovar(sessao);
            }
        }
    }
}
