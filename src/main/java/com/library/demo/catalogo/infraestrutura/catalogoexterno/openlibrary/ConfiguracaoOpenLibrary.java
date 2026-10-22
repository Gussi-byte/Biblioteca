package com.library.demo.catalogo.infraestrutura.catalogoexterno.openlibrary;

import java.net.http.HttpClient;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/** Cria o cliente HTTP identificado e com tempos limite explicitos. */
@Configuration(proxyBeanMethods = false)
public class ConfiguracaoOpenLibrary {

    @Bean
    @Qualifier("openLibraryRestClient")
    RestClient openLibraryRestClient(PropriedadesOpenLibrary propriedades) {
        HttpClient clienteHttp = HttpClient.newBuilder()
                .connectTimeout(propriedades.getTempoConexao())
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();
        JdkClientHttpRequestFactory fabrica = new JdkClientHttpRequestFactory(clienteHttp);
        fabrica.setReadTimeout(propriedades.getTempoLeitura());

        return RestClient.builder()
                .baseUrl(propriedades.getUrlBase().toString())
                .requestFactory(fabrica)
                .defaultHeader(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE)
                .defaultHeader(HttpHeaders.USER_AGENT, propriedades.montarUserAgent())
                .build();
    }

    @Bean
    @Qualifier("openLibraryCoverRestClient")
    RestClient openLibraryCoverRestClient(PropriedadesOpenLibrary propriedades) {
        HttpClient clienteHttp = HttpClient.newBuilder()
                .connectTimeout(propriedades.getTempoConexao())
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();
        JdkClientHttpRequestFactory fabrica = new JdkClientHttpRequestFactory(clienteHttp);
        fabrica.setReadTimeout(propriedades.getTempoLeitura());

        return RestClient.builder()
                .baseUrl(propriedades.getUrlCapas().toString())
                .requestFactory(fabrica)
                .defaultHeader(HttpHeaders.ACCEPT, MediaType.IMAGE_JPEG_VALUE)
                .defaultHeader(HttpHeaders.USER_AGENT, propriedades.montarUserAgent())
                .build();
    }
}
