package com.library.demo.engajamento.configuracao;

import java.time.ZoneId;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/** A retenção autorizada é fixa; a coleta pode ser desligada sem remover o schema. */
@Component
@ConfigurationProperties(prefix = "biblioteca.engajamento")
public class PropriedadesEngajamento {
    private boolean habilitado = true;
    private ZoneId fuso = ZoneId.of("America/Sao_Paulo");
    public boolean isHabilitado() { return habilitado; }
    public void setHabilitado(boolean valor) { habilitado = valor; }
    public ZoneId getFuso() { return fuso; }
    public void setFuso(ZoneId valor) { fuso = valor; }
}
