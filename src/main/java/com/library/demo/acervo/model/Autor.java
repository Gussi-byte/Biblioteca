package com.library.demo.acervo.model;

import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.*;

/**
 * Autor reutilizável entre obras. O relacionamento inverso permite navegar
 * pelo catálogo sem duplicar o cadastro do mesmo nome.
 */
@Entity
@Table(name = "autores")
public class Autor {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String nome;

    @ManyToMany(mappedBy = "autores", fetch = FetchType.LAZY)
    private List<Obra> obras = new ArrayList<>();

    public Autor() {
    }

    public Autor(String nome) {
        this.nome = nome;
    }

    public Long getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public List<Obra> getObras() {
        return obras;
    }

    public void setObras(List<Obra> obras) {
        this.obras = obras;
    }
}
