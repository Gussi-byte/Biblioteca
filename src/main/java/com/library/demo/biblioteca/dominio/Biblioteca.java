package com.library.demo.biblioteca.dominio;

import java.util.List;
import java.util.ArrayList;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.OrderBy;
import com.library.demo.usuario.dominio.Usuario;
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
import jakarta.persistence.UniqueConstraint;

/** Instituição que possui acervo, usuários vinculados e configurações próprias. */
@Entity
@Table(
        name = "bibliotecas",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_biblioteca_slug",
                columnNames = "slug"))
public class Biblioteca {

    public static final String NOME_PADRAO = "Biblioteca Municipal";
    public static final String SLUG_PADRAO = "biblioteca-municipal";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String nome;

    @Column(nullable = false, length = 100)
    private String slug;

    @Column(nullable = false)
    private Boolean ativa;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private VisibilidadeBiblioteca visibilidade;

    @Column(length = 600)
    private String descricao;

    @Column(length = 180)
    private String localizacao;

    @Column(length = 120)
    private String cidade;

    @Column(length = 100)
    private String pais;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private LocalDateTime criadoEm;

    @Column(name = "atualizado_em", nullable = false)
    private LocalDateTime atualizadoEm;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "proprietario_id")
    private Usuario proprietario;
    @Column(length = 60) private String regiao;
    @Enumerated(EnumType.STRING) @Column(length = 30) private ClassificacaoBiblioteca classificacao;
    @ElementCollection
    @CollectionTable(name = "biblioteca_horarios",
            joinColumns = @JoinColumn(name = "biblioteca_id"))
    @OrderBy("dia ASC")
    private List<HorarioBibliotecaSolicitada> horarios = new ArrayList<>();

    public void inaugurar(Usuario gestor, DadosBibliotecaSolicitada dados,
            ClassificacaoBiblioteca classificacao, List<HorarioBibliotecaSolicitada> horarios) {
        if (proprietario != null || gestor == null || gestor.getId() == null || classificacao == null)
            throw new IllegalArgumentException("A inauguração exige gestor e classificação válidos.");
        proprietario = gestor;
        this.classificacao = classificacao;
        this.visibilidade = dados.getVisibilidade();
        this.regiao = dados.getRegiao();
        atualizarDadosPublicos(dados.getDescricao(), dados.getEndereco(), dados.getCidade(), dados.getPais());
        this.horarios = new ArrayList<>(horarios);
    }
    public Long getProprietarioId() { return proprietario == null ? null : proprietario.getId(); }
    public String getNomeProprietario() { return proprietario == null ? null : proprietario.getNomeUsuario(); }
    public String getRegiao() { return regiao; }
    public ClassificacaoBiblioteca getClassificacao() { return classificacao; }
    public List<HorarioBibliotecaSolicitada> getHorarios() { return List.copyOf(horarios); }

    protected Biblioteca() {
        // Construtor exigido pelo JPA.
    }

    public Biblioteca(String nome, String slug) {
        alterarNome(nome);
        alterarSlug(slug);
        this.ativa = true;
        this.visibilidade = VisibilidadeBiblioteca.PRIVADA;
    }

    public void alterarNome(String nome) {
        if (nome == null || nome.isBlank()) {
            throw new IllegalArgumentException("O nome da biblioteca é obrigatório.");
        }

        String normalizado = nome.strip();
        if (normalizado.length() > 150) {
            throw new IllegalArgumentException(
                    "O nome da biblioteca deve possuir no máximo 150 caracteres.");
        }
        this.nome = normalizado;
    }

    public void alterarSlug(String slug) {
        if (slug == null || !slug.matches("[a-z0-9]+(?:-[a-z0-9]+)*")) {
            throw new IllegalArgumentException(
                    "O identificador da biblioteca deve usar letras minúsculas, números e hífens.");
        }
        if (slug.length() > 100) {
            throw new IllegalArgumentException(
                    "O identificador da biblioteca deve possuir no máximo 100 caracteres.");
        }
        this.slug = slug;
    }

    public void ativar() {
        ativa = true;
    }

    public void desativar() {
        ativa = false;
    }

    public void publicar() {
        visibilidade = VisibilidadeBiblioteca.PUBLICA;
    }

    public void tornarPrivada() {
        visibilidade = VisibilidadeBiblioteca.PRIVADA;
    }

    public void atualizarDadosPublicos(
            String descricao,
            String localizacao,
            String cidade,
            String pais) {
        this.descricao = normalizarOpcional(descricao, 600, "descrição");
        this.localizacao = normalizarOpcional(localizacao, 180, "localização");
        this.cidade = normalizarOpcional(cidade, 120, "cidade");
        this.pais = normalizarOpcional(pais, 100, "país");
    }

    private String normalizarOpcional(String valor, int limite, String campo) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        String normalizado = valor.strip();
        if (normalizado.length() > limite) {
            throw new IllegalArgumentException(
                    "O campo " + campo + " excede " + limite + " caracteres.");
        }
        return normalizado;
    }

    @PrePersist
    protected void registrarCriacao() {
        LocalDateTime agora = LocalDateTime.now();
        criadoEm = agora;
        atualizadoEm = agora;
        if (ativa == null) {
            ativa = true;
        }
        if (visibilidade == null) {
            visibilidade = VisibilidadeBiblioteca.PRIVADA;
        }
    }

    @PreUpdate
    protected void registrarAtualizacao() {
        atualizadoEm = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public String getSlug() {
        return slug;
    }

    public Boolean getAtiva() {
        return ativa;
    }

    public VisibilidadeBiblioteca getVisibilidade() {
        return visibilidade;
    }

    public String getDescricao() {
        return descricao;
    }

    public String getLocalizacao() {
        return localizacao;
    }

    public String getCidade() {
        return cidade;
    }

    public String getPais() {
        return pais;
    }

    public LocalDateTime getCriadoEm() {
        return criadoEm;
    }

    public LocalDateTime getAtualizadoEm() {
        return atualizadoEm;
    }
}
