package com.library.demo.biblioteca.persistencia;

/** Projeção dos totais administrativos em uma única consulta agregada. */
public interface ResumoBibliotecas {
    long getTotal();
    long getPublicas();
    long getAtivas();
}
