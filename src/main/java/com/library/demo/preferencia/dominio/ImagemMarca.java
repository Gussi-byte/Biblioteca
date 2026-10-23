package com.library.demo.preferencia.dominio;

import java.time.LocalDateTime;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import com.library.demo.biblioteca.dominio.Biblioteca;

/** Imagem disponível na galeria e seus destinos ativos na interface. */
@Entity
@Table(name = "imagem_marca")
public class ImagemMarca {

    @Id
    @Column(name = "id", length = 64)
    private String chave;

    @Column(nullable = false, length = 64)
    private String codigo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "biblioteca_id", nullable = false)
    private Biblioteca biblioteca;

    @Column(nullable = false, length = 60)
    private String nome;

    @Column(nullable = false, length = 320)
    private String url;

    @Column(name = "recurso_padrao", length = 30)
    private String recursoPadrao;

    @Column(name = "texto_alternativo", length = 120)
    private String textoAlternativo;

    @Column(nullable = false, length = 20)
    private String efeito;

    @Column(name = "formato_recorte", nullable = false, length = 20)
    private String formatoRecorte;

    @Column(length = 180)
    private String metadados;

    @Column(nullable = false)
    private boolean removivel;

    @Column(name = "cabecalho_publico_tamanho", length = 20)
    private String cabecalhoPublicoTamanho;

    @Column(name = "menu_administrativo_tamanho", length = 20)
    private String menuAdministrativoTamanho;

    @Column(name = "paginas_acesso_tamanho", length = 20)
    private String paginasAcessoTamanho;

    @Column(name = "rodape_publico_tamanho", length = 20)
    private String rodapePublicoTamanho;

    @Column(name = "atualizado_em", nullable = false)
    private LocalDateTime atualizadoEm;

    protected ImagemMarca() {
        // Construtor exigido pelo JPA.
    }

    private ImagemMarca(String id) {
        this.chave = id;
        this.codigo = id;
    }

    public ImagemMarca(Biblioteca biblioteca, String codigo) {
        if (biblioteca == null || biblioteca.getId() == null) {
            throw new IllegalArgumentException("A biblioteca é obrigatória.");
        }
        if (codigo == null || codigo.isBlank()) {
            throw new IllegalArgumentException("O identificador da imagem é obrigatório.");
        }
        this.chave = UUID.randomUUID().toString();
        this.codigo = codigo.trim();
        this.biblioteca = biblioteca;
    }

    public static ImagemMarca logoGenericaPadrao() {
        ImagemMarca imagem = new ImagemMarca("generica");
        imagem.atualizar(
                "Logo genérica",
                "/img/logo_generica.png",
                "generica",
                "Minha Biblioteca",
                "none",
                "free",
                "Imagem padrão do sistema",
                false,
                "standard",
                "standard",
                "standard",
                "standard");
        return imagem;
    }

    public void atualizar(
            String nome,
            String url,
            String recursoPadrao,
            String textoAlternativo,
            String efeito,
            String formatoRecorte,
            String metadados,
            boolean removivel,
            String cabecalhoPublicoTamanho,
            String menuAdministrativoTamanho,
            String paginasAcessoTamanho,
            String rodapePublicoTamanho) {
        this.nome = nome;
        this.url = url;
        this.recursoPadrao = recursoPadrao;
        this.textoAlternativo = textoAlternativo;
        this.efeito = efeito;
        this.formatoRecorte = formatoRecorte;
        this.metadados = metadados;
        this.removivel = removivel;
        this.cabecalhoPublicoTamanho = cabecalhoPublicoTamanho;
        this.menuAdministrativoTamanho = menuAdministrativoTamanho;
        this.paginasAcessoTamanho = paginasAcessoTamanho;
        this.rodapePublicoTamanho = rodapePublicoTamanho;
        this.atualizadoEm = LocalDateTime.now();
    }

    public String tamanhoEm(DestinoImagemMarca destino) {
        return switch (destino) {
            case CABECALHO_PUBLICO -> cabecalhoPublicoTamanho;
            case MENU_ADMINISTRATIVO -> menuAdministrativoTamanho;
            case PAGINAS_ACESSO -> paginasAcessoTamanho;
            case RODAPE_PUBLICO -> rodapePublicoTamanho;
        };
    }

    public void definirTamanho(DestinoImagemMarca destino, String tamanho) {
        switch (destino) {
            case CABECALHO_PUBLICO -> cabecalhoPublicoTamanho = tamanho;
            case MENU_ADMINISTRATIVO -> menuAdministrativoTamanho = tamanho;
            case PAGINAS_ACESSO -> paginasAcessoTamanho = tamanho;
            case RODAPE_PUBLICO -> rodapePublicoTamanho = tamanho;
        }
    }

    @PrePersist
    @PreUpdate
    protected void registrarAtualizacao() {
        atualizadoEm = LocalDateTime.now();
    }

    public String getId() {
        return codigo;
    }

    public Biblioteca getBiblioteca() {
        return biblioteca;
    }

    public String getNome() {
        return nome;
    }

    public String getUrl() {
        return url;
    }

    public String getRecursoPadrao() {
        return recursoPadrao;
    }

    public String getTextoAlternativo() {
        return textoAlternativo;
    }

    public String getEfeito() {
        return efeito;
    }

    public String getFormatoRecorte() {
        return formatoRecorte;
    }

    public String getMetadados() {
        return metadados;
    }

    public boolean isRemovivel() {
        return removivel;
    }

    public String getCabecalhoPublicoTamanho() {
        return cabecalhoPublicoTamanho;
    }

    public String getMenuAdministrativoTamanho() {
        return menuAdministrativoTamanho;
    }

    public String getPaginasAcessoTamanho() {
        return paginasAcessoTamanho;
    }

    public String getRodapePublicoTamanho() {
        return rodapePublicoTamanho;
    }
}
