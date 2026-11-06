package com.library.demo.biblioteca.web.sessao;

import java.util.Optional;

import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import com.library.demo.biblioteca.aplicacao.ContextoBiblioteca;

import jakarta.servlet.http.HttpSession;

/** Mantém na sessão a instituição escolhida no portal público. */
@Component
public class ContextoBibliotecaSessao implements ContextoBiblioteca {

    private static final String BIBLIOTECA_SELECIONADA =
            ContextoBibliotecaSessao.class.getName() + ".BIBLIOTECA_SELECIONADA";

    public void selecionar(HttpSession sessao, String slug) {
        if (sessao == null) {
            throw new IllegalArgumentException("A sessão é obrigatória.");
        }
        if (slug == null || !slug.matches("[a-z0-9]+(?:-[a-z0-9]+)*")) {
            throw new IllegalArgumentException("O identificador da biblioteca é inválido.");
        }

        sessao.setAttribute(BIBLIOTECA_SELECIONADA, slug);
    }

    @Override
    public Optional<String> slugSelecionado() {
        if (!(RequestContextHolder.getRequestAttributes()
                instanceof ServletRequestAttributes atributos)) {
            return Optional.empty();
        }

        HttpSession sessao = atributos.getRequest().getSession(false);
        if (sessao == null) {
            return Optional.empty();
        }

        Object valor = sessao.getAttribute(BIBLIOTECA_SELECIONADA);
        return valor instanceof String slug && !slug.isBlank()
                ? Optional.of(slug)
                : Optional.empty();
    }
}
