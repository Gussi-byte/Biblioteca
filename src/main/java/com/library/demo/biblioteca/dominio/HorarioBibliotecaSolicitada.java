package com.library.demo.biblioteca.dominio;

import java.time.LocalTime;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

/** Um intervalo por dia, numerado de domingo (0) a sábado (6), no mesmo dia. */
@Embeddable
public class HorarioBibliotecaSolicitada {
    @Column(nullable = false)
    private int dia;
    @Column(nullable = false)
    private LocalTime inicio;
    @Column(nullable = false)
    private LocalTime fim;

    protected HorarioBibliotecaSolicitada() { }

    public HorarioBibliotecaSolicitada(int dia, LocalTime inicio, LocalTime fim) {
        if (dia < 0 || dia > 6) throw new IllegalArgumentException("O dia deve estar entre domingo e sábado.");
        if (inicio == null || fim == null || !inicio.isBefore(fim)) {
            throw new IllegalArgumentException("O fechamento deve ser depois da abertura, no mesmo dia.");
        }
        if (inicio.getSecond() != 0 || inicio.getNano() != 0 || fim.getSecond() != 0 || fim.getNano() != 0) {
            throw new IllegalArgumentException("Informe horários com precisão de minutos.");
        }
        this.dia = dia;
        this.inicio = inicio;
        this.fim = fim;
    }

    public int getDia() { return dia; }
    public LocalTime getInicio() { return inicio; }
    public LocalTime getFim() { return fim; }
}
