package com.library.demo.biblioteca.aplicacao;

import java.util.Optional;

/**
 * Porta de leitura da biblioteca escolhida pelo usuário durante a navegação.
 * Fora de uma requisição web, a ausência de seleção preserva o contexto padrão.
 */
public interface ContextoBiblioteca {

    Optional<String> slugSelecionado();
}
