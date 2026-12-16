package com.library.demo.biblioteca.dominio;

import java.time.Duration;
import java.time.Instant;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Uma linha bloqueada somente durante comandos curtos, compartilhada entre instâncias. */
@Entity
@Table(name = "controle_criacao_biblioteca")
public class ControleCriacaoBiblioteca {
    @Id private Integer id;
    @Column(name = "janela_inicio", nullable = false) private Instant janelaInicio;
    @Column(nullable = false) private int envios;
    protected ControleCriacaoBiblioteca() { }
    public boolean reservarEnvio(Instant agora, int maximo) {
        if (!agora.isBefore(janelaInicio.plus(Duration.ofHours(1)))) {
            janelaInicio = agora;
            envios = 0;
        }
        if (envios >= maximo) return false;
        envios++;
        return true;
    }
}
