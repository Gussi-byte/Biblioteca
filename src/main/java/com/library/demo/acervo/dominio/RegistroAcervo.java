package com.library.demo.acervo.dominio;

import java.util.Objects;

import com.library.demo.acervo.compatibilidade.Obra;
import com.library.demo.biblioteca.dominio.Biblioteca;
import com.library.demo.catalogo.dominio.Edicao;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

/** Vínculo entre uma edição compartilhada e o acervo de uma biblioteca. */
@Entity
@Table(name = "registros_acervo")
public class RegistroAcervo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "biblioteca_id", nullable = false)
    private Biblioteca biblioteca;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "edicao_id", nullable = false)
    private Edicao edicao;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "obra_legada_id", unique = true)
    private Obra obraLegada;

    @Column(length = 64)
    private String codigoCdu;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private SituacaoRegistroAcervo situacao;

    protected RegistroAcervo() {
        // Construtor exigido pelo JPA.
    }

    private RegistroAcervo(Obra obra, Edicao edicao) {
        this.obraLegada = Objects.requireNonNull(obra, "A obra legada é obrigatória.");
        this.biblioteca = Objects.requireNonNull(
                obra.getBiblioteca(),
                "A biblioteca da obra é obrigatória.");
        this.edicao = Objects.requireNonNull(edicao, "A edição é obrigatória.");
        this.situacao = SituacaoRegistroAcervo.ATIVO;
        sincronizarDadosLocais(obra);
    }

    public static RegistroAcervo vincular(Obra obra, Edicao edicao) {
        return new RegistroAcervo(obra, edicao);
    }

    public static RegistroAcervo registrar(
            Biblioteca biblioteca,
            Edicao edicao,
            String codigoCdu) {
        RegistroAcervo registro = new RegistroAcervo();
        registro.biblioteca = Objects.requireNonNull(
                biblioteca,
                "A biblioteca é obrigatória.");
        registro.edicao = Objects.requireNonNull(edicao, "A edição é obrigatória.");
        registro.codigoCdu = registro.limpar(codigoCdu);
        registro.situacao = SituacaoRegistroAcervo.RASCUNHO;
        return registro;
    }

    public void alterarSituacao(SituacaoRegistroAcervo situacao) {
        this.situacao = Objects.requireNonNull(
                situacao,
                "A situação do registro é obrigatória.");
    }

    public void sincronizarDadosLocais(Obra obra) {
        if (obra == null || obra.getBiblioteca() == null
                || biblioteca != null
                && biblioteca.getId() != null
                && obra.getBiblioteca().getId() != null
                && !biblioteca.getId().equals(obra.getBiblioteca().getId())) {
            throw new IllegalArgumentException("O registro e a obra devem pertencer à mesma biblioteca.");
        }
        codigoCdu = limpar(obra.getCodigoCdu());
    }

    private String limpar(String valor) {
        return valor == null || valor.isBlank() ? null : valor.trim();
    }

    public Long getId() {
        return id;
    }

    public Biblioteca getBiblioteca() {
        return biblioteca;
    }

    public Edicao getEdicao() {
        return edicao;
    }

    public Obra getObraLegada() {
        return obraLegada;
    }

    public String getCodigoCdu() {
        return codigoCdu;
    }

    public SituacaoRegistroAcervo getSituacao() {
        return situacao;
    }
}
