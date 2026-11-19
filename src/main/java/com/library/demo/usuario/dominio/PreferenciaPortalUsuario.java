package com.library.demo.usuario.dominio;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Linha própria para não sobrescrever dados do perfil ao mudar a aparência. */
@Entity
@Table(name = "preferencias_portal_usuario")
public class PreferenciaPortalUsuario {
    @Id
    @Column(name = "usuario_id")
    private Long usuarioId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 6)
    private TemaPortal tema;

    protected PreferenciaPortalUsuario() { }

    public PreferenciaPortalUsuario(Long usuarioId, TemaPortal tema) {
        this.usuarioId = usuarioId;
        this.tema = tema;
    }

    public TemaPortal getTema() {
        return tema;
    }

    public void setTema(TemaPortal tema) {
        this.tema = tema;
    }
}
