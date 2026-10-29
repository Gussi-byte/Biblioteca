package com.library.demo.catalogo.infraestrutura.catalogoexterno.openlibrary;

import java.net.URI;
import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/** Configuracao de acesso de baixo volume a Open Library. */
@Component
@ConfigurationProperties(prefix = "biblioteca.catalogo-externo.open-library")
public class PropriedadesOpenLibrary {

    private boolean habilitado = true;
    private URI urlBase = URI.create("https://openlibrary.org");
    private URI urlCapas = URI.create("https://covers.openlibrary.org");
    private String userAgent = "BibliotecaHub/0.3.0";
    private String contato;
    private Duration tempoConexao = Duration.ofSeconds(3);
    private Duration tempoLeitura = Duration.ofSeconds(8);
    private Duration intervaloMinimo = Duration.ofSeconds(1);

    public boolean isHabilitado() {
        return habilitado;
    }

    public void setHabilitado(boolean habilitado) {
        this.habilitado = habilitado;
    }

    public URI getUrlBase() {
        return urlBase;
    }

    public void setUrlBase(URI urlBase) {
        this.urlBase = exigirHttps(urlBase, "A URL base da Open Library e obrigatoria.");
    }

    public URI getUrlCapas() {
        return urlCapas;
    }

    public void setUrlCapas(URI urlCapas) {
        this.urlCapas = exigirHttps(urlCapas, "A URL de capas da Open Library e obrigatoria.");
    }

    public String getUserAgent() {
        return userAgent;
    }

    public void setUserAgent(String userAgent) {
        this.userAgent = limparCabecalho(userAgent, "O User-Agent da Open Library e obrigatorio.");
    }

    public String getContato() {
        return contato;
    }

    public void setContato(String contato) {
        this.contato = contato == null || contato.isBlank()
                ? null
                : limparCabecalho(contato, "O contato da Open Library e invalido.");
    }

    public Duration getTempoConexao() {
        return tempoConexao;
    }

    public void setTempoConexao(Duration tempoConexao) {
        this.tempoConexao = exigirDuracaoPositiva(tempoConexao, "tempo de conexao");
    }

    public Duration getTempoLeitura() {
        return tempoLeitura;
    }

    public void setTempoLeitura(Duration tempoLeitura) {
        this.tempoLeitura = exigirDuracaoPositiva(tempoLeitura, "tempo de leitura");
    }

    public Duration getIntervaloMinimo() {
        return intervaloMinimo;
    }

    public void setIntervaloMinimo(Duration intervaloMinimo) {
        if (intervaloMinimo == null || intervaloMinimo.isNegative()) {
            throw new IllegalArgumentException("O intervalo minimo da Open Library e invalido.");
        }
        this.intervaloMinimo = intervaloMinimo;
    }

    public String montarUserAgent() {
        return contato == null ? userAgent : userAgent + " (" + contato + ")";
    }

    private URI exigirHttps(URI valor, String mensagem) {
        if (valor == null || valor.getHost() == null
                || !"https".equalsIgnoreCase(valor.getScheme())) {
            throw new IllegalArgumentException(mensagem);
        }
        return valor;
    }

    private Duration exigirDuracaoPositiva(Duration valor, String campo) {
        if (valor == null || valor.isZero() || valor.isNegative()) {
            throw new IllegalArgumentException("O " + campo + " da Open Library e invalido.");
        }
        return valor;
    }

    private String limparCabecalho(String valor, String mensagem) {
        if (valor == null || valor.isBlank()
                || valor.indexOf('\r') >= 0 || valor.indexOf('\n') >= 0) {
            throw new IllegalArgumentException(mensagem);
        }
        return valor.trim();
    }
}
