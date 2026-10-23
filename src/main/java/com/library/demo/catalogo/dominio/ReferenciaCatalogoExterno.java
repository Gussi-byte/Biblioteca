package com.library.demo.catalogo.dominio;

import java.time.LocalDateTime;
import java.util.Objects;

import com.library.demo.integracao.dominio.IntegracaoExterna;
import com.library.demo.integracao.dominio.TipoIntegracaoExterna;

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
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

/** Liga a identidade remota de um item à obra ou edição criada localmente. */
@Entity
@Table(
        name = "referencias_catalogo_externo",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_referencia_catalogo_provedor_recurso",
                columnNames = {
                    "integracao_externa_id",
                    "tipo_recurso",
                    "identificador_externo"
                }))
public class ReferenciaCatalogoExterno {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "integracao_externa_id", nullable = false)
    private IntegracaoExterna integracaoExterna;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_recurso", nullable = false, length = 20)
    private TipoRecursoCatalogoExterno tipoRecurso;

    @Column(name = "identificador_externo", nullable = false, length = 160)
    private String identificadorExterno;

    @Column(name = "identificador_capa", length = 128)
    private String identificadorCapa;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "obra_bibliografica_id")
    private ObraBibliografica obraBibliografica;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "edicao_id")
    private Edicao edicao;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private LocalDateTime criadoEm;

    protected ReferenciaCatalogoExterno() {
        // Construtor exigido pelo JPA.
    }

    public static ReferenciaCatalogoExterno paraObra(
            IntegracaoExterna integracao,
            String identificadorExterno,
            String identificadorCapa,
            ObraBibliografica obra) {
        ReferenciaCatalogoExterno referencia = nova(
                integracao,
                TipoRecursoCatalogoExterno.OBRA,
                identificadorExterno,
                identificadorCapa);
        referencia.obraBibliografica = Objects.requireNonNull(
                obra,
                "A obra bibliográfica é obrigatória.");
        return referencia;
    }

    public static ReferenciaCatalogoExterno paraEdicao(
            IntegracaoExterna integracao,
            String identificadorExterno,
            String identificadorCapa,
            Edicao edicao) {
        ReferenciaCatalogoExterno referencia = nova(
                integracao,
                TipoRecursoCatalogoExterno.EDICAO,
                identificadorExterno,
                identificadorCapa);
        referencia.edicao = Objects.requireNonNull(
                edicao,
                "A edição é obrigatória.");
        return referencia;
    }

    private static ReferenciaCatalogoExterno nova(
            IntegracaoExterna integracao,
            TipoRecursoCatalogoExterno tipoRecurso,
            String identificadorExterno,
            String identificadorCapa) {
        Objects.requireNonNull(integracao, "A integração externa é obrigatória.");
        if (integracao.getTipo() != TipoIntegracaoExterna.CATALOGO) {
            throw new IllegalArgumentException(
                    "Somente uma integração de catálogo pode identificar obras e edições.");
        }

        ReferenciaCatalogoExterno referencia = new ReferenciaCatalogoExterno();
        referencia.integracaoExterna = integracao;
        referencia.tipoRecurso = tipoRecurso;
        referencia.identificadorExterno = referencia.normalizarObrigatorio(
                identificadorExterno,
                160,
                "O identificador externo é obrigatório.");
        referencia.identificadorCapa = referencia.normalizarOpcional(
                identificadorCapa,
                128,
                "O identificador da capa deve possuir no máximo 128 caracteres.");
        return referencia;
    }

    private String normalizarObrigatorio(String valor, int limite, String mensagem) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException(mensagem);
        }
        String normalizado = valor.strip();
        if (normalizado.length() > limite) {
            throw new IllegalArgumentException(mensagem);
        }
        return normalizado;
    }

    private String normalizarOpcional(String valor, int limite, String mensagem) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        String normalizado = valor.strip();
        if (normalizado.length() > limite) {
            throw new IllegalArgumentException(mensagem);
        }
        return normalizado;
    }

    @PrePersist
    protected void registrarCriacao() {
        criadoEm = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public IntegracaoExterna getIntegracaoExterna() {
        return integracaoExterna;
    }

    public TipoRecursoCatalogoExterno getTipoRecurso() {
        return tipoRecurso;
    }

    public String getIdentificadorExterno() {
        return identificadorExterno;
    }

    public String getIdentificadorCapa() {
        return identificadorCapa;
    }

    public ObraBibliografica getObraBibliografica() {
        return obraBibliografica;
    }

    public Edicao getEdicao() {
        return edicao;
    }

    public LocalDateTime getCriadoEm() {
        return criadoEm;
    }
}
