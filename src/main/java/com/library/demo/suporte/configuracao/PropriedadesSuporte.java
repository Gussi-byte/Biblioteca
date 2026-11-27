package com.library.demo.suporte.configuracao;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/** Endereços fixos do canal; credenciais SMTP são configuradas fora do código. */
@Component
@ConfigurationProperties(prefix = "biblioteca.suporte")
public class PropriedadesSuporte {
    private boolean habilitado;
    private String remetente = "";
    private String destinatario = "";

    public boolean isHabilitado() { return habilitado; }
    public void setHabilitado(boolean habilitado) { this.habilitado = habilitado; }
    public String getRemetente() { return remetente; }
    public void setRemetente(String remetente) { this.remetente = remetente; }
    public String getDestinatario() { return destinatario; }
    public void setDestinatario(String destinatario) { this.destinatario = destinatario; }
}
