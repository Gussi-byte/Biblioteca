package com.library.demo.biblioteca.configuracao;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

/** Cotas globais/por conta e retenção; não alteram a capacidade total do PostgreSQL. */
@Component
@Validated
@ConfigurationProperties(prefix = "biblioteca.criacao")
public class PropriedadesCriacaoBiblioteca {
    private boolean habilitada = true;
    @Min(1) @Max(500) private int maximoBibliotecas = 100;
    @Min(1) @Max(500) private int maximoPendentes = 100;
    @Min(100) @Max(10000) private int maximoPedidosRetidos = 2000;
    @Min(1) @Max(100) private int enviosPorHora = 30;
    @Min(1) @Max(10) private int enviosPorContaHora = 3;
    @Min(1) @Max(90) private int diasPendente = 7;
    @Min(1) @Max(180) private int diasEncerrado = 14;
    @Min(1048576) @Max(268435456) private long bytesImagens = 67108864L;
    public boolean isHabilitada() { return habilitada; }
    public void setHabilitada(boolean valor) { habilitada = valor; }
    public int getMaximoBibliotecas() { return maximoBibliotecas; }
    public void setMaximoBibliotecas(int valor) { maximoBibliotecas = valor; }
    public int getMaximoPendentes() { return maximoPendentes; }
    public void setMaximoPendentes(int valor) { maximoPendentes = valor; }
    public int getMaximoPedidosRetidos() { return maximoPedidosRetidos; }
    public void setMaximoPedidosRetidos(int valor) { maximoPedidosRetidos = valor; }
    public int getEnviosPorHora() { return enviosPorHora; }
    public void setEnviosPorHora(int valor) { enviosPorHora = valor; }
    public int getEnviosPorContaHora() { return enviosPorContaHora; }
    public void setEnviosPorContaHora(int valor) { enviosPorContaHora = valor; }
    public int getDiasPendente() { return diasPendente; }
    public void setDiasPendente(int valor) { diasPendente = valor; }
    public int getDiasEncerrado() { return diasEncerrado; }
    public void setDiasEncerrado(int valor) { diasEncerrado = valor; }
    public long getBytesImagens() { return bytesImagens; }
    public void setBytesImagens(long valor) { bytesImagens = valor; }
}
