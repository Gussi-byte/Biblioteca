package com.library.demo.configuracao;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/** Limites conservadores contra abuso do login local. */
@Component
@ConfigurationProperties(prefix = "biblioteca.seguranca.login")
public class PropriedadesProtecaoLogin {

    private int maxFalhasContaOrigem = 5;
    private int maxFalhasOrigem = 20;
    private Duration janela = Duration.ofMinutes(15);
    private Duration bloqueio = Duration.ofMinutes(1);
    private int maxEntradas = 10_000;

    public int getMaxFalhasContaOrigem() {
        return maxFalhasContaOrigem;
    }

    public void setMaxFalhasContaOrigem(int valor) {
        this.maxFalhasContaOrigem = validarLimite(valor, "conta e origem");
    }

    public int getMaxFalhasOrigem() {
        return maxFalhasOrigem;
    }

    public void setMaxFalhasOrigem(int valor) {
        this.maxFalhasOrigem = validarLimite(valor, "origem");
    }

    public Duration getJanela() {
        return janela;
    }

    public void setJanela(Duration janela) {
        this.janela = validarDuracao(janela, "janela");
    }

    public Duration getBloqueio() {
        return bloqueio;
    }

    public void setBloqueio(Duration bloqueio) {
        this.bloqueio = validarDuracao(bloqueio, "bloqueio");
    }

    public int getMaxEntradas() {
        return maxEntradas;
    }

    public void setMaxEntradas(int maxEntradas) {
        if (maxEntradas < 100 || maxEntradas > 100_000) {
            throw new IllegalArgumentException(
                    "O limite de entradas do login deve ficar entre 100 e 100000.");
        }
        this.maxEntradas = maxEntradas;
    }

    private int validarLimite(int valor, String escopo) {
        if (valor < 2 || valor > 100) {
            throw new IllegalArgumentException(
                    "O limite de falhas por " + escopo
                            + " deve ficar entre 2 e 100.");
        }
        return valor;
    }

    private Duration validarDuracao(Duration valor, String campo) {
        if (valor == null || valor.isNegative() || valor.isZero()
                || valor.compareTo(Duration.ofHours(24)) > 0) {
            throw new IllegalArgumentException(
                    "A duração de " + campo
                            + " do login deve ficar entre 1 ms e 24 horas.");
        }
        return valor;
    }
}
