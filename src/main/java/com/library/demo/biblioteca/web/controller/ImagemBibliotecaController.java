package com.library.demo.biblioteca.web.controller;

import java.util.UUID;
import com.library.demo.biblioteca.aplicacao.ConsultaImagemBiblioteca;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/portal")
public class ImagemBibliotecaController {
    private final ConsultaImagemBiblioteca consulta;
    public ImagemBibliotecaController(ConsultaImagemBiblioteca consulta) { this.consulta = consulta; }
    @GetMapping("/bibliotecas/{id}/imagem")
    public ResponseEntity<byte[]> publica(@PathVariable Long id, Authentication autenticacao) {
        return imagem(consulta.daBiblioteca(id, autenticacao));
    }
    @GetMapping("/administracao/bibliotecas/solicitacoes/{id}/imagem")
    public ResponseEntity<byte[]> pedido(@PathVariable UUID id, Authentication autenticacao) {
        return imagem(consulta.doPedido(id, autenticacao));
    }
    private ResponseEntity<byte[]> imagem(byte[] conteudo) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).contentType(MediaType.IMAGE_JPEG)
                .header("X-Content-Type-Options", "nosniff").body(conteudo);
    }
}
