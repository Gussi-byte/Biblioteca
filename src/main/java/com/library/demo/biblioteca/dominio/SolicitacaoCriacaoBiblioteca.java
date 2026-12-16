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
 * Pedido e decisão com retenção limitada. Não representa uma biblioteca.
 * A identidade do solicitante e o instante devem ser fornecidos pelo caso de uso no servidor.
 */
@Entity
@Table(name = "solicitacoes_criacao_biblioteca", uniqueConstraints =
        @UniqueConstraint(name = "uk_pedido_pendente_conta", columnNames = {"solicitante_id", "pendencia"}))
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

    @jakarta.persistence.Enumerated(jakarta.persistence.EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoSolicitacaoBiblioteca estado = EstadoSolicitacaoBiblioteca.PENDENTE;
    @Column private Boolean pendencia = true;
    @Column(name = "chave_envio", nullable = false, updatable = false) private UUID chaveEnvio;
    @Column(nullable = false, length = 64, updatable = false) private String impressao = "";
    @Column(name = "decidido_em") private Instant decididoEm;
    @Column(name = "moderador_id") private Long moderadorId;
    @Column(length = 500) private String motivo;
    @jakarta.persistence.Enumerated(jakarta.persistence.EnumType.STRING)
    @Column(name = "categoria_recusa", length = 30) private CategoriaRecusaBiblioteca categoriaRecusa;
    @Column(name = "biblioteca_id") private Long bibliotecaId;
    @Column(name = "aviso_suporte_em") private Instant avisoSuporteEm;
    @Column(name = "aviso_resultado_em") private Instant avisoResultadoEm;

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
        this.chaveEnvio = this.id;
        this.solicitante = solicitante;
        this.dados = dados;
        this.criadoEm = criadoEm;
        this.horarios = new ArrayList<>(horarios.stream()
                .sorted(Comparator.comparingInt((HorarioBibliotecaSolicitada horario) -> horario.getDia())).toList());
    }

    public void identificarEnvio(UUID chave, String impressao) {
        if (chave == null || impressao == null || !impressao.matches("[a-f0-9]{64}"))
            throw new IllegalArgumentException("Identificação do envio inválida.");
        this.chaveEnvio = chave;
        this.impressao = impressao;
    }

    public void encerrar(EstadoSolicitacaoBiblioteca destino, Long moderadorId,
            Long bibliotecaId, String motivo, Instant instante) {
        encerrar(destino, moderadorId, bibliotecaId, motivo, null, instante);
    }

    public void encerrar(EstadoSolicitacaoBiblioteca destino, Long moderadorId,
            Long bibliotecaId, String motivo, CategoriaRecusaBiblioteca categoriaRecusa, Instant instante) {
        if (estado != EstadoSolicitacaoBiblioteca.PENDENTE || destino == null
                || destino == EstadoSolicitacaoBiblioteca.PENDENTE || instante == null)
            throw new IllegalStateException("O pedido não pode receber esta decisão.");
        if (destino == EstadoSolicitacaoBiblioteca.APROVADA && bibliotecaId == null)
            throw new IllegalArgumentException("A aprovação exige a biblioteca criada.");
        if ((destino == EstadoSolicitacaoBiblioteca.APROVADA || destino == EstadoSolicitacaoBiblioteca.RECUSADA)
                && moderadorId == null) throw new IllegalArgumentException("A decisão exige um administrador.");
        String texto = motivo == null ? null : motivo.strip();
        if (texto != null && (texto.length() > 500 || texto.codePoints()
                .anyMatch(c -> Character.isISOControl(c) && c != '\n' && c != '\r' && c != '\t')))
            throw new IllegalArgumentException("A observação deve ter até 500 caracteres válidos.");
        if (destino == EstadoSolicitacaoBiblioteca.RECUSADA && (texto == null || texto.isBlank()))
            throw new IllegalArgumentException("Informe o motivo da recusa.");
        if (destino == EstadoSolicitacaoBiblioteca.RECUSADA && categoriaRecusa == null)
            throw new IllegalArgumentException("Selecione uma categoria para a recusa.");
        if (destino != EstadoSolicitacaoBiblioteca.RECUSADA && categoriaRecusa != null)
            throw new IllegalArgumentException("A categoria só pode ser informada na recusa.");
        estado = destino;
        pendencia = null;
        this.moderadorId = moderadorId;
        this.bibliotecaId = bibliotecaId;
        this.motivo = texto;
        this.categoriaRecusa = categoriaRecusa;
        decididoEm = instante;
    }
    public boolean avisoSuportePendente() { return avisoSuporteEm == null; }
    public boolean avisoResultadoPendente() { return avisoResultadoEm == null; }
    public void marcarAviso(boolean resultado, Instant agora) {
        if (resultado) avisoResultadoEm = agora; else avisoSuporteEm = agora;
    }
    public EstadoSolicitacaoBiblioteca getEstado() { return estado; }
    public UUID getChaveEnvio() { return chaveEnvio; }
    public String getImpressao() { return impressao; }
    public Instant getDecididoEm() { return decididoEm; }
    public Long getModeradorId() { return moderadorId; }
    public String getMotivo() { return motivo; }
    public CategoriaRecusaBiblioteca getCategoriaRecusa() { return categoriaRecusa; }
    public Long getBibliotecaId() { return bibliotecaId; }
    public UUID getId() { return id; }
    public Usuario getSolicitante() { return solicitante; }
    public DadosBibliotecaSolicitada getDados() { return dados; }
    public Instant getCriadoEm() { return criadoEm; }
    public List<HorarioBibliotecaSolicitada> getHorarios() { return List.copyOf(horarios); }
}
