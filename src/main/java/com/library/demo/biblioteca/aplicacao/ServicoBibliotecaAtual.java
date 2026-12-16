package com.library.demo.biblioteca.aplicacao;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.library.demo.biblioteca.configuracao.PropriedadesContextoBiblioteca;
import com.library.demo.biblioteca.dominio.Biblioteca;
import com.library.demo.biblioteca.persistencia.BibliotecaRepository;

/** Resolve a instituição ativa usada pelos casos de uso ainda sem seleção própria. */
@Service
public class ServicoBibliotecaAtual {

    private final BibliotecaRepository bibliotecas;
    private final PropriedadesContextoBiblioteca propriedades;
    private final ContextoBiblioteca contexto;
    private final AcessoBibliotecaPrivada acesso;

    public ServicoBibliotecaAtual(
            BibliotecaRepository bibliotecas,
            PropriedadesContextoBiblioteca propriedades,
            ContextoBiblioteca contexto, AcessoBibliotecaPrivada acesso) {
        this.bibliotecas = bibliotecas;
        this.propriedades = propriedades;
        this.contexto = contexto;
        this.acesso = acesso;
    }

    @Transactional(readOnly = true)
    public Biblioteca obter() {
        String slug = contexto.slugSelecionado()
                .orElseGet(propriedades::getSlugPadrao);
        Biblioteca biblioteca = bibliotecas.findBySlugAndAtivaTrue(slug)
                .orElseThrow(() -> new IllegalStateException(
                        "A biblioteca ativa configurada não foi encontrada: " + slug));
        acesso.exigir(biblioteca);
        return biblioteca;
    }

    @Transactional(readOnly = true)
    public Biblioteca obterParaEntrada(String slug) {
        Biblioteca biblioteca = bibliotecas.findBySlugAndAtivaTrue(slug)
                .orElseThrow(() -> new com.library.demo.biblioteca.dominio.ExcecaoAcessoBiblioteca("Biblioteca indisponível."));
        acesso.exigir(biblioteca);
        return biblioteca;
    }

    public boolean ehBibliotecaPadrao(Biblioteca biblioteca) {
        return biblioteca != null
                && propriedades.getSlugPadrao().equals(biblioteca.getSlug());
    }
}
