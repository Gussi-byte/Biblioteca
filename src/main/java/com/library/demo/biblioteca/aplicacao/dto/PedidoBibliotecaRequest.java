package com.library.demo.biblioteca.aplicacao.dto;

import java.time.LocalTime;
import java.util.List;
import java.util.UUID;
import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.library.demo.biblioteca.dominio.*;

/** Entrada fechada: não recebe conta, gestor, instituição, cargo ou decisão. */
public record PedidoBibliotecaRequest(UUID chaveEnvio, String nome, VisibilidadeBiblioteca visibilidade,
        String descricao, String pais, String cidade, String regiao, String endereco,
        List<Horario> horarios, String imagemBase64) {
    @JsonAnySetter
    public void recusarCampo(String chave, Object valor) {
        throw new IllegalArgumentException("O pedido contém um campo não permitido.");
    }
    public record Horario(Integer dia, LocalTime inicio, LocalTime fim) {
        public Horario {
            if (dia == null) throw new IllegalArgumentException("Informe o dia do horário.");
        }
        @JsonAnySetter
        public void recusarCampo(String chave, Object valor) {
            throw new IllegalArgumentException("O horário contém um campo não permitido.");
        }
    }
    public DadosBibliotecaSolicitada dados() {
        return new DadosBibliotecaSolicitada(nome, visibilidade, descricao, pais, cidade, regiao, endereco);
    }
    public List<HorarioBibliotecaSolicitada> horariosValidados() {
        if (horarios == null || horarios.size() > 7 || horarios.stream().anyMatch(h -> h == null))
            throw new IllegalArgumentException("Informe no máximo sete horários válidos.");
        return horarios.stream().map(h -> new HorarioBibliotecaSolicitada(h.dia(), h.inicio(), h.fim())).toList();
    }
}
