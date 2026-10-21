package com.library.demo.biblioteca.dominio;

/** Indica que a conta não possui acesso ativo à biblioteca selecionada. */
public class ExcecaoAcessoBiblioteca extends RuntimeException {

    public ExcecaoAcessoBiblioteca(String mensagem) {
        super(mensagem);
    }
}
