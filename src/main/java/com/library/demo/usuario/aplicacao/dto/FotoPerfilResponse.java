package com.library.demo.usuario.aplicacao.dto;

import com.library.demo.usuario.dominio.Usuario;

/** Foto da identidade central, sem depender de vínculo ou expor credenciais. */
public record FotoPerfilResponse(String nomeUsuario, String fotoPerfilUrl, boolean fotoPersonalizada) {
    public static FotoPerfilResponse de(Usuario usuario) {
        return new FotoPerfilResponse(usuario.getNomeUsuario(), usuario.getFotoPerfilUrlResolvida(),
                usuario.getFotoPerfilUrl() != null && !usuario.getFotoPerfilUrl().isBlank());
    }
}
