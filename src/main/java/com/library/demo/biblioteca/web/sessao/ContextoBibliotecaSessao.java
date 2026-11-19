package com.library.demo.biblioteca.web.sessao;

import java.util.Optional;

import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import com.library.demo.biblioteca.aplicacao.ContextoBiblioteca;

import jakarta.servlet.http.HttpSession;
import jakarta.servlet.http.HttpServletRequest;
import com.library.demo.usuario.seguranca.ContextoNavegacao;

/** Mantém na sessão a instituição escolhida no portal público. */
@Component
public class ContextoBibliotecaSessao implements ContextoBiblioteca {

    private static final String BIBLIOTECA_SELECIONADA =
            ContextoBibliotecaSessao.class.getName() + ".BIBLIOTECA_SELECIONADA";
    private static final String SNAPSHOT = ContextoBibliotecaSessao.class.getName() + ".snapshot";

    public void selecionar(HttpSession sessao, String slug) {
        if (sessao == null) {
            throw new IllegalArgumentException("A sessão é obrigatória.");
        }
        if (slug == null || !slug.matches("[a-z0-9]+(?:-[a-z0-9]+)*")) {
            throw new IllegalArgumentException("O identificador da biblioteca é inválido.");
        }

        synchronized (sessao) {
            if (!slug.equals(sessao.getAttribute(BIBLIOTECA_SELECIONADA))) ContextoNavegacao.renovar(sessao);
            sessao.setAttribute(BIBLIOTECA_SELECIONADA, slug);
            if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes atributos
                    && atributos.getRequest().getSession(false) == sessao) {
                atributos.getRequest().setAttribute(SNAPSHOT, new Selecao(Optional.of(slug)));
            }
        }
    }

    @Override
    public Optional<String> slugSelecionado() {
        if (!(RequestContextHolder.getRequestAttributes()
                instanceof ServletRequestAttributes atributos)) {
            return Optional.empty();
        }

        HttpServletRequest requisicao = atributos.getRequest();
        if (!(requisicao.getAttribute(SNAPSHOT) instanceof Selecao)) prepararRequisicao(requisicao);
        return ((Selecao) requisicao.getAttribute(SNAPSHOT)).slug();
    }

    public void prepararRequisicao(HttpServletRequest requisicao) {
        HttpSession sessao = requisicao.getSession(false);
        if (sessao == null) {
            requisicao.setAttribute(SNAPSHOT, new Selecao(Optional.empty()));
            return;
        }

        Object valor = sessao.getAttribute(BIBLIOTECA_SELECIONADA);
        requisicao.setAttribute(SNAPSHOT, new Selecao(valor instanceof String slug && !slug.isBlank()
                ? Optional.of(slug) : Optional.empty()));
    }

    private record Selecao(Optional<String> slug) { }
}
