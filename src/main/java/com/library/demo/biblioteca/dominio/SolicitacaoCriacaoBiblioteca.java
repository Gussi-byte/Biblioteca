package com.library.demo.biblioteca.dominio;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import com.library.demo.usuario.dominio.Usuario;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

/**
 * Pedido na fila de análise. Não representa uma biblioteca nem um histórico de decisões.
 * A identidade do solicitante e o instante devem ser fornecidos pelo caso de uso no servidor.
 */
@Entity
@Table(name = "solicitacoes_criacao_biblioteca", uniqueConstraints =
        @UniqueConstraint(name = "uk_solicitacao_criacao_solicitante", columnNames = "solicitante_id"))
public class SolicitacaoCriacaoBiblioteca {
    @Id
    private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "solicitante_id", nullable = false, updatable = false)
    private Usuario solicitante;
    @Embedded
    private DadosBibliotecaSolicitada dados;
    @Column(name = "criado_em", nullable = false, updatable = false)
    private Instant criadoEm;
    @ElementCollection
    @CollectionTable(name = "solicitacao_biblioteca_horarios",
            joinColumns = @JoinColumn(name = "solicitacao_id"),
            uniqueConstraints = @UniqueConstraint(name = "uk_solicitacao_horario_dia",
                    columnNames = {"solicitacao_id", "dia"}))
    @OrderBy("dia ASC")
    private List<HorarioBibliotecaSolicitada> horarios = new ArrayList<>();

    protected SolicitacaoCriacaoBiblioteca() { }

    public SolicitacaoCriacaoBiblioteca(Usuario solicitante, DadosBibliotecaSolicitada dados,
            List<HorarioBibliotecaSolicitada> horarios, Instant criadoEm) {
        if (solicitante == null || solicitante.getId() == null || solicitante.getId() <= 0) {
            throw new IllegalArgumentException("A solicitação exige uma conta persistida.");
        }
        if (dados == null || criadoEm == null) {
            throw new IllegalArgumentException("Os dados da biblioteca e o instante são obrigatórios.");
        }
        if (horarios == null || horarios.size() > 7 || horarios.stream().anyMatch(h -> h == null)) {
            throw new IllegalArgumentException("Informe no máximo sete horários válidos.");
        }
        if (horarios.stream().map(horario -> horario.getDia()).distinct().count() != horarios.size()) {
            throw new IllegalArgumentException("Informe apenas um intervalo por dia.");
        }
        this.id = UUID.randomUUID();
        this.solicitante = solicitante;
        this.dados = dados;
        this.criadoEm = criadoEm;
        this.horarios = new ArrayList<>(horarios.stream()
                .sorted(Comparator.comparingInt((HorarioBibliotecaSolicitada horario) -> horario.getDia())).toList());
    }

    public UUID getId() { return id; }
    public Usuario getSolicitante() { return solicitante; }
    public DadosBibliotecaSolicitada getDados() { return dados; }
    public Instant getCriadoEm() { return criadoEm; }
    public List<HorarioBibliotecaSolicitada> getHorarios() { return List.copyOf(horarios); }
}
