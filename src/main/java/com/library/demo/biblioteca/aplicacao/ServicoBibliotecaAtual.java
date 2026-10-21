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

    public ServicoBibliotecaAtual(
            BibliotecaRepository bibliotecas,
            PropriedadesContextoBiblioteca propriedades) {
        this.bibliotecas = bibliotecas;
        this.propriedades = propriedades;
    }

    @Transactional(readOnly = true)
    public Biblioteca obter() {
        String slug = propriedades.getSlugPadrao();
        return bibliotecas.findBySlugAndAtivaTrue(slug)
                .orElseThrow(() -> new IllegalStateException(
                        "A biblioteca ativa configurada não foi encontrada: " + slug));
    }
}
