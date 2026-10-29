package com.library.demo.usuario.dominio;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(
    name = "usuarios",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uk_usuario_email",
            columnNames = "email"
        ),
        @UniqueConstraint(
            name = "uk_usuario_nome_usuario",
            columnNames = "nome_usuario"
        ),
        @UniqueConstraint(
            name = "uk_usuario_google_subject",
            columnNames = "google_subject"
        )
    }
)
/**
 * Conta local da biblioteca. Pode autenticar por senha, por identidade Google
 * vinculada, ou por ambas, mantendo perfil e estado ativo em um único registro.
 */
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(
        name = "nome_usuario",
        nullable = false,
        length = RegrasUsuario.NOME_MAXIMO
    )
    private String nomeUsuario;

    @Column(
        nullable = false,
        length = RegrasUsuario.EMAIL_MAXIMO
    )
    private String email;

    @Column(
        nullable = false,
        length = 255
    )
    private String senha;

    @Column(
        name = "google_subject",
        length = 255
    )
    private String googleSubject;

    @Column(
        name = "foto_perfil_url",
        length = 500
    )
    private String fotoPerfilUrl;

    @Column(
        name = "foto_google_url",
        length = 2048
    )
    private String fotoGoogleUrl;

    @Column(
        length = RegrasUsuario.TELEFONE_MAXIMO
    )
    private String telefone;

    @Enumerated(EnumType.STRING)
    @Column(
        nullable = false,
        length = 30
    )
    private PerfilUsuario perfil;

    @Column(nullable = false)
    private Boolean ativo;

    @Column(
        name = "criado_em",
        nullable = false,
        updatable = false
    )
    private LocalDateTime criadoEm;

    @Column(
        name = "atualizado_em",
        nullable = false
    )
    private LocalDateTime atualizadoEm;

    public Usuario() {
    }

    /** Normaliza os dados e define campos padrão no primeiro salvamento. */
    @PrePersist
    public void antesDeSalvar() {
        LocalDateTime agora = LocalDateTime.now();

        criadoEm = agora;
        atualizadoEm = agora;

        if (ativo == null) {
            ativo = true;
        }

        if (perfil == null) {
            perfil = PerfilUsuario.LEITOR;
        }
    }

    /** Reaplica normalizações e atualiza o instante de modificação. */
    @PreUpdate
    public void antesDeAtualizar() {
        atualizadoEm = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getNomeUsuario() {
        return nomeUsuario;
    }

    public void setNomeUsuario(String nomeUsuario) {
        String normalizado = RegrasUsuario.normalizarNome(nomeUsuario);
        if (!RegrasUsuario.nomeValido(normalizado)) {
            throw new IllegalArgumentException(
                    "O nome não pode conter marcação ou caracteres de controle.");
        }
        this.nomeUsuario = normalizado;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getSenha() {
        return senha;
    }

    public void setSenha(String senha) {
        this.senha = senha;
    }

    public String getGoogleSubject() {
        return googleSubject;
    }

    public void setGoogleSubject(String googleSubject) {
        this.googleSubject = googleSubject;
    }

    public String getFotoPerfilUrl() {
        return fotoPerfilUrl;
    }

    public void setFotoPerfilUrl(String fotoPerfilUrl) {
        this.fotoPerfilUrl = fotoPerfilUrl;
    }

    public String getFotoGoogleUrl() {
        return fotoGoogleUrl;
    }

    public void setFotoGoogleUrl(String fotoGoogleUrl) {
        this.fotoGoogleUrl = fotoGoogleUrl;
    }

    /** Prioriza o recorte escolhido pelo usuário e usa o Google como fallback. */
    @Transient
    public String getFotoPerfilUrlResolvida() {
        if (fotoPerfilUrl != null && !fotoPerfilUrl.isBlank()) {
            return fotoPerfilUrl;
        }
        return googleSubject != null && !googleSubject.isBlank()
                && fotoGoogleUrl != null && !fotoGoogleUrl.isBlank()
                ? fotoGoogleUrl
                : null;
    }

    public String getTelefone() {
        return telefone;
    }

    public void setTelefone(String telefone) {
        this.telefone = telefone;
    }

    public PerfilUsuario getPerfil() {
        return perfil;
    }

    public void setPerfil(PerfilUsuario perfil) {
        this.perfil = perfil;
    }

    public Boolean getAtivo() {
        return ativo;
    }

    public void setAtivo(Boolean ativo) {
        this.ativo = ativo;
    }

    public LocalDateTime getCriadoEm() {
        return criadoEm;
    }

    public void setCriadoEm(LocalDateTime criadoEm) {
        this.criadoEm = criadoEm;
    }

    public LocalDateTime getAtualizadoEm() {
        return atualizadoEm;
    }

    public void setAtualizadoEm(LocalDateTime atualizadoEm) {
        this.atualizadoEm = atualizadoEm;
    }
}
