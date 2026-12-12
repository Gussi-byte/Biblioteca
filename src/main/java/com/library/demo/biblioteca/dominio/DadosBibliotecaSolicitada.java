package com.library.demo.biblioteca.dominio;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;

/** Apresentação validada de uma biblioteca solicitada, ainda sem publicação. */
@Embeddable
public class DadosBibliotecaSolicitada {
    @Column(nullable = false, length = 150)
    private String nome;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private VisibilidadeBiblioteca visibilidade;
    @Column(length = 600)
    private String descricao;
    @Column(nullable = false, length = 100)
    private String pais;
    @Column(nullable = false, length = 120)
    private String cidade;
    @Column(length = 60)
    private String regiao;
    @Column(length = 180)
    private String endereco;

    protected DadosBibliotecaSolicitada() { }

    public DadosBibliotecaSolicitada(String nome, VisibilidadeBiblioteca visibilidade,
            String descricao, String pais, String cidade, String regiao, String endereco) {
        if (visibilidade == null) throw new IllegalArgumentException("Informe a visibilidade da biblioteca.");
        this.nome = texto(nome, 150, "nome", true, false);
        this.visibilidade = visibilidade;
        this.descricao = texto(descricao, 600, "descrição", false, true);
        this.pais = texto(pais, 100, "país", true, false);
        this.cidade = texto(cidade, 120, "cidade", true, false);
        this.regiao = texto(regiao, 60, "região", false, false);
        this.endereco = texto(endereco, 180, "endereço", false, false);
    }

    private static String texto(String valor, int maximo, String campo, boolean obrigatorio, boolean multilinha) {
        String normalizado = valor == null ? "" : valor.strip();
        if (normalizado.isEmpty()) {
            if (obrigatorio) throw new IllegalArgumentException("Informe o campo " + campo + ".");
            return null;
        }
        if (normalizado.length() > maximo) {
            throw new IllegalArgumentException("O campo " + campo + " excede " + maximo + " caracteres.");
        }
        boolean controle = normalizado.codePoints().anyMatch(c -> Character.isISOControl(c)
                && !(multilinha && (c == '\n' || c == '\r' || c == '\t')));
        if (controle) throw new IllegalArgumentException("O campo " + campo + " contém caracteres de controle.");
        return normalizado;
    }

    public String getNome() { return nome; }
    public VisibilidadeBiblioteca getVisibilidade() { return visibilidade; }
    public String getDescricao() { return descricao; }
    public String getPais() { return pais; }
    public String getCidade() { return cidade; }
    public String getRegiao() { return regiao; }
    public String getEndereco() { return endereco; }
}
