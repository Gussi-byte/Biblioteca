package com.library.demo.configuracao;

import java.util.List;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.library.demo.acervo.persistencia.ObraRepository;
import com.library.demo.biblioteca.aplicacao.AcessoBibliotecaPrivada;
import com.library.demo.biblioteca.dominio.Biblioteca;
import com.library.demo.preferencia.persistencia.ImagemMarcaRepository;
import com.library.demo.usuario.persistencia.UsuarioRepository;

/** Autoriza o arquivo pela referência persistida, sem confiar na biblioteca da aba. */
@Service
public class AcessoUpload {
    private final ObraRepository obras;
    private final ImagemMarcaRepository marcas;
    private final UsuarioRepository contas;
    private final AcessoBibliotecaPrivada acesso;

    public AcessoUpload(ObraRepository obras, ImagemMarcaRepository marcas,
            UsuarioRepository contas, AcessoBibliotecaPrivada acesso) {
        this.obras = obras; this.marcas = marcas; this.contas = contas; this.acesso = acesso;
    }

    @Transactional(readOnly = true)
    public boolean permitido(String caminho, Authentication autenticacao) {
        if (caminho.length() > 320 || caminho.contains("%") || caminho.contains("\\")
                || caminho.contains("..") || caminho.startsWith("/")) return false;
        if (caminho.matches("perfis/[1-9][0-9]*/[a-zA-Z0-9-]+[.]png")) {
            // Avatares pertencem à conta global; não são documentos institucionais.
            return contas.existsByFotoPerfilUrlAndAtivoTrue("/uploads/" + caminho);
        }
        List<Biblioteca> bibliotecas;
        if (caminho.matches("branding/[1-9][0-9]*/[a-zA-Z0-9-]+[.](?:png|jpg|jpeg|webp)")) {
            bibliotecas = marcas.bibliotecasDaImagem("/uploads/" + caminho);
        } else if (caminho.matches("[^/]+[.](?i:png|jpg|jpeg|webp)")) {
            bibliotecas = obras.bibliotecasDaCapa(caminho);
        } else return false;
        return !bibliotecas.isEmpty() && bibliotecas.stream()
                .allMatch(b -> Boolean.TRUE.equals(b.getAtiva()) && acesso.permitido(b, autenticacao));
    }
}
