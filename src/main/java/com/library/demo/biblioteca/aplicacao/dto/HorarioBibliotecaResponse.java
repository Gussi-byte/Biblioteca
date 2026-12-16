package com.library.demo.biblioteca.aplicacao.dto;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

public record HorarioBibliotecaResponse(int dia, LocalTime inicio, LocalTime fim) {
    private static final List<String> DIAS = List.of("Domingo", "Segunda-feira", "Terça-feira",
            "Quarta-feira", "Quinta-feira", "Sexta-feira", "Sábado");
    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm");
    public String rotulo() {
        return DIAS.get(dia) + ": " + inicio.format(HORA) + "–" + fim.format(HORA);
    }

    /** Ausência de cadastro não significa que a biblioteca esteja fechada. */
    public static List<DiaSemana> semana(List<HorarioBibliotecaResponse> horarios) {
        return java.util.stream.IntStream.range(0, 7).mapToObj(posicao -> {
            int numero = (posicao + 1) % 7;
            return horarios.stream().filter(horario -> horario.dia() == numero).findFirst()
                    .map(horario -> new DiaSemana(DIAS.get(numero), horario.inicio().format(HORA), horario.fim().format(HORA)))
                    .orElseGet(() -> new DiaSemana(DIAS.get(numero), null, null));
        }).toList();
    }

    public record DiaSemana(String nome, String inicio, String fim) {
        public boolean informado() { return inicio != null; }
    }
}
