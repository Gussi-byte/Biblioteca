package com.library.demo.reserva.dominio;

import java.time.LocalDateTime;
import java.util.Objects;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import com.library.demo.acervo.compatibilidade.Obra;
import com.library.demo.acervo.dominio.RegistroAcervo;
import com.library.demo.biblioteca.dominio.Biblioteca;
import com.library.demo.usuario.dominio.Usuario;

/**
 * Agregado que controla o ciclo de vida de uma reserva. As transições ficam
 * concentradas aqui para impedir estados ou datas incompatíveis.
 */
@Entity
@Table(name = "reservas", indexes = {
        @Index(name = "idx_reserva_usuario_status", columnList = "usuario_id,status"),
        @Index(name = "idx_reserva_obra_status", columnList = "obra_id,status"),
        @Index(name = "idx_reserva_status_expira_em", columnList = "status,expira_em")
})
public class Reserva {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Version
    private long version;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "obra_id", nullable = false)
    private Obra obra;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "biblioteca_id", nullable = false)
    private Biblioteca biblioteca;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "registro_acervo_id", nullable = false)
    private RegistroAcervo registroAcervo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatusReserva status;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private LocalDateTime criadoEm;

    @Column(name = "aprovado_em")
    private LocalDateTime aprovadoEm;

    @Column(name = "expira_em")
    private LocalDateTime expiraEm;

    @Column(name = "cancelado_em")
    private LocalDateTime canceladoEm;

    @Column(name = "rejeitado_em")
    private LocalDateTime rejeitadoEm;

    @Column(name = "atendido_em")
    private LocalDateTime atendidoEm;

    @Column(name = "aviso_expiracao_enviado_em")
    private LocalDateTime avisoExpiracaoEnviadoEm;

    protected Reserva() {
        // Construtor exigido pelo JPA.
    }

    private Reserva(Builder builder) {
        this.obra = Objects.requireNonNull(
                builder.obra,
                "A obra da reserva é obrigatória.");

        this.usuario = Objects.requireNonNull(
                builder.usuario,
                "O usuário da reserva é obrigatório.");

        this.registroAcervo = Objects.requireNonNull(
                builder.registroAcervo,
                "O registro de acervo da reserva é obrigatório.");
        this.biblioteca = Objects.requireNonNull(
                registroAcervo.getBiblioteca(),
                "A biblioteca do registro de acervo é obrigatória.");
        validarBibliotecaDaObra();

        this.criadoEm = builder.criadoEm;
        this.status = StatusReserva.PENDENTE;
    }

    public static Builder builder() {
        return new Builder();
    }

    @PrePersist
    void prePersist() {
        if (criadoEm == null) {
            criadoEm = LocalDateTime.now();
        }

        if (status == null) {
            status = StatusReserva.PENDENTE;
        }
    }

    public void aprovar(LocalDateTime agora, LocalDateTime expiraEm) {
        // Aprovação inicia a janela em que o leitor pode retirar a obra.
        Objects.requireNonNull(agora, "A data de aprovação é obrigatória.");
        Objects.requireNonNull(expiraEm, "A data de expiração é obrigatória.");

        if (!status.permiteAprovacao()) {
            throw new IllegalStateException(
                    "Somente reservas pendentes podem ser aprovadas.");
        }

        if (!expiraEm.isAfter(agora)) {
            throw new IllegalArgumentException(
                    "A data de expiração deve ser posterior à aprovação.");
        }

        status = StatusReserva.APROVADA;
        aprovadoEm = agora;
        this.expiraEm = expiraEm;
    }

    public void rejeitar(LocalDateTime agora) {
        Objects.requireNonNull(agora, "A data de rejeição é obrigatória.");

        if (!status.permiteRejeicao()) {
            throw new IllegalStateException(
                    "Somente reservas pendentes podem ser rejeitadas.");
        }

        status = StatusReserva.REJEITADA;
        rejeitadoEm = agora;
    }

    public void cancelar(LocalDateTime agora) {
        // Cancelamento é permitido tanto ao leitor quanto à administração.
        Objects.requireNonNull(agora, "A data de cancelamento é obrigatória.");

        if (!status.permiteCancelamento()) {
            throw new IllegalStateException(
                    "Esta reserva não pode ser cancelada.");
        }

        status = StatusReserva.CANCELADA;
        canceladoEm = agora;
    }

    public void expirar(LocalDateTime agora) {
        // Somente reservas aprovadas e vencidas podem passar para EXPIRADA.
        Objects.requireNonNull(agora, "A data de expiração é obrigatória.");

        if (!status.sujeitaExpiracao()) {
            throw new IllegalStateException(
                    "Somente reservas aprovadas podem expirar.");
        }

        if (!estaExpiradaEm(agora)) {
            throw new IllegalStateException(
                    "A reserva ainda está dentro do prazo de retirada.");
        }

        status = StatusReserva.EXPIRADA;
    }

    public void marcarComoAtendida(LocalDateTime agora) {
        Objects.requireNonNull(agora, "A data de atendimento é obrigatória.");

        if (!status.permiteAtendimento()) {
            throw new IllegalStateException(
                    "Somente reservas aprovadas podem ser atendidas.");
        }

        status = StatusReserva.ATENDIDA;
        atendidoEm = agora;
    }

    public void registrarAvisoExpiracao(LocalDateTime agora) {
        Objects.requireNonNull(
                agora,
                "A data do aviso de expiração é obrigatória.");

        if (status != StatusReserva.APROVADA) {
            throw new IllegalStateException(
                    "Somente reservas aprovadas podem receber aviso de expiração.");
        }

        if (expiraEm == null) {
            throw new IllegalStateException(
                    "A reserva aprovada não possui prazo de expiração.");
        }

        if (avisoExpiracaoEnviadoEm == null) {
            avisoExpiracaoEnviadoEm = agora;
        }
    }

    public boolean estaExpiradaEm(LocalDateTime instante) {
        Objects.requireNonNull(
                instante,
                "O instante de comparação é obrigatório.");

        return status.sujeitaExpiracao()
                && expiraEm != null
                && !expiraEm.isAfter(instante);
    }

    public Long getId() {
        return id;
    }

    public Obra getObra() {
        return obra;
    }

    public Biblioteca getBiblioteca() {
        return biblioteca;
    }

    public RegistroAcervo getRegistroAcervo() {
        return registroAcervo;
    }

    public Usuario getUsuario() {
        return usuario;
    }

    public StatusReserva getStatus() {
        return status;
    }

    public LocalDateTime getCriadoEm() {
        return criadoEm;
    }

    public LocalDateTime getAprovadoEm() {
        return aprovadoEm;
    }

    public LocalDateTime getExpiraEm() {
        return expiraEm;
    }

    public LocalDateTime getCanceladoEm() {
        return canceladoEm;
    }

    public LocalDateTime getRejeitadoEm() {
        return rejeitadoEm;
    }

    public LocalDateTime getAtendidoEm() {
        return atendidoEm;
    }

    public LocalDateTime getAvisoExpiracaoEnviadoEm() {
        return avisoExpiracaoEnviadoEm;
    }

    public static final class Builder {

        private Obra obra;
        private RegistroAcervo registroAcervo;
        private Usuario usuario;
        private LocalDateTime criadoEm;

        private Builder() {
        }

        public Builder obra(Obra obra) {
            this.obra = obra;
            return this;
        }

        public Builder usuario(Usuario usuario) {
            this.usuario = usuario;
            return this;
        }

        public Builder registroAcervo(RegistroAcervo registroAcervo) {
            this.registroAcervo = registroAcervo;
            return this;
        }

        public Builder criadoEm(LocalDateTime criadoEm) {
            this.criadoEm = criadoEm;
            return this;
        }

        public Reserva build() {
            return new Reserva(this);
        }
    }

    private void validarBibliotecaDaObra() {
        if (obra.getBiblioteca() == null || registroAcervo.getObraLegada() == null) {
            throw new IllegalArgumentException(
                    "A obra precisa pertencer ao registro de acervo da reserva.");
        }

        Long bibliotecaObra = obra.getBiblioteca() == null
                ? null
                : obra.getBiblioteca().getId();
        Long bibliotecaRegistro = biblioteca.getId();
        if (bibliotecaObra != null && bibliotecaRegistro != null
                && !bibliotecaObra.equals(bibliotecaRegistro)) {
            throw new IllegalArgumentException(
                    "A obra e o registro devem pertencer à mesma biblioteca.");
        }

        Obra obraDoRegistro = registroAcervo.getObraLegada();
        if (obra != obraDoRegistro && (obra.getId() == null
                || !obra.getId().equals(obraDoRegistro.getId()))) {
            throw new IllegalArgumentException(
                    "A obra precisa pertencer ao registro de acervo da reserva.");
        }
    }
}
