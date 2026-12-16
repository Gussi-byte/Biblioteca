package com.library.demo.biblioteca.dominio;

import java.util.UUID;
import jakarta.persistence.*;

/** JPEG normalizado. Ao aprovar, muda a referência do pedido para a biblioteca sem copiar bytes. */
@Entity
@Table(name = "imagens_biblioteca")
public class ImagemBiblioteca {
    @Id private UUID id;
    @Column(name = "solicitacao_id", unique = true) private UUID solicitacaoId;
    @Column(name = "biblioteca_id", unique = true) private Long bibliotecaId;
    @Column(nullable = false) private byte[] conteudo;
    protected ImagemBiblioteca() { }
    public ImagemBiblioteca(UUID solicitacaoId, byte[] conteudo) {
        if (solicitacaoId == null || conteudo == null || conteudo.length == 0 || conteudo.length > 524288)
            throw new IllegalArgumentException("Imagem de apresentação inválida.");
        this.id = UUID.randomUUID();
        this.solicitacaoId = solicitacaoId;
        this.conteudo = conteudo.clone();
    }
    public void aprovar(Long bibliotecaId) {
        if (bibliotecaId == null || bibliotecaId <= 0 || this.bibliotecaId != null)
            throw new IllegalArgumentException("Destino da imagem inválido.");
        this.bibliotecaId = bibliotecaId;
        solicitacaoId = null;
    }
    public byte[] getConteudo() { return conteudo.clone(); }
}
