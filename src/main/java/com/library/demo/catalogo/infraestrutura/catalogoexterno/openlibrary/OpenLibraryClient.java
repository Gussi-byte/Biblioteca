package com.library.demo.catalogo.infraestrutura.catalogoexterno.openlibrary;

import java.time.Duration;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import com.library.demo.catalogo.aplicacao.CatalogoExternoGateway;
import com.library.demo.catalogo.aplicacao.dto.PaginaResponse;
import com.library.demo.catalogo.aplicacao.dto.externo.CapaExternaResponse;
import com.library.demo.catalogo.aplicacao.dto.externo.EdicaoExternaResumoResponse;
import com.library.demo.catalogo.aplicacao.dto.externo.ObraExternaDetalheResponse;
import com.library.demo.catalogo.aplicacao.dto.externo.ObraExternaResumoResponse;
import com.library.demo.catalogo.infraestrutura.catalogoexterno.openlibrary.RespostasOpenLibrary.DocumentoEdicao;
import com.library.demo.catalogo.infraestrutura.catalogoexterno.openlibrary.RespostasOpenLibrary.EdicoesResponse;
import com.library.demo.catalogo.infraestrutura.catalogoexterno.openlibrary.RespostasOpenLibrary.ObraResponse;
import com.library.demo.catalogo.infraestrutura.catalogoexterno.openlibrary.RespostasOpenLibrary.PesquisaResponse;
import com.library.demo.compartilhado.excecao.ExcecaoRecursoNaoEncontrado;
import com.library.demo.compartilhado.excecao.ExcecaoServicoExternoIndisponivel;

/** Adaptador HTTP de baixo volume para pesquisa e edicoes da Open Library. */
@Component
public class OpenLibraryClient implements CatalogoExternoGateway {

    private static final String CAMPOS_PESQUISA = String.join(",",
            "key", "title", "subtitle", "author_name", "first_publish_year",
            "edition_count", "subject", "cover_i");

    private final RestClient cliente;
    private final PropriedadesOpenLibrary propriedades;
    private final MapeadorRespostaOpenLibrary mapeador;
    private final OpenLibraryCoverClient capas;
    private final Object controleFrequencia = new Object();
    private long proximaConsultaNanos;

    public OpenLibraryClient(
            @Qualifier("openLibraryRestClient") RestClient cliente,
            PropriedadesOpenLibrary propriedades,
            MapeadorCategoriasOpenLibrary mapeadorCategorias,
            OpenLibraryCoverClient capas) {
        this.cliente = cliente;
        this.propriedades = propriedades;
        this.mapeador = new MapeadorRespostaOpenLibrary(mapeadorCategorias);
        this.capas = capas;
    }

    @Override
    public PaginaResponse<ObraExternaResumoResponse> pesquisarObras(
            String termo,
            int pagina,
            int tamanho) {
        exigirHabilitado();
        int inicio = pagina * tamanho;
        PesquisaResponse resposta = executar(() -> cliente.get()
                .uri(construtor -> construtor
                        .path("/search.json")
                        .queryParam(
                                termo.length() < 3 ? "title" : "q",
                                escaparSintaxePesquisa(termo))
                        .queryParam("lang", "pt")
                        .queryParam("fields", CAMPOS_PESQUISA)
                        .queryParam("offset", inicio)
                        .queryParam("limit", tamanho)
                        .build())
                .retrieve()
                .body(PesquisaResponse.class));

        return mapeador.mapearPesquisa(resposta, pagina, tamanho,
                propriedades.getUrlBase(), propriedades.getUrlCapas());
    }

    @Override
    public ObraExternaDetalheResponse detalharObra(String obraExternaId) {
        exigirHabilitado();
        ObraResponse resposta = executar(() -> cliente.get()
                .uri("/works/{obraId}.json", obraExternaId)
                .retrieve()
                .body(ObraResponse.class));

        return mapeador.mapearDetalheObra(obraExternaId, resposta,
                propriedades.getUrlBase(), propriedades.getUrlCapas());
    }

    @Override
    public PaginaResponse<EdicaoExternaResumoResponse> listarEdicoes(
            String obraExternaId,
            int pagina,
            int tamanho) {
        exigirHabilitado();
        int inicio = pagina * tamanho;
        EdicoesResponse resposta = executar(() -> cliente.get()
                .uri(construtor -> construtor
                        .path("/works/{obraId}/editions.json")
                        .queryParam("offset", inicio)
                        .queryParam("limit", tamanho)
                        .build(obraExternaId))
                .retrieve()
                .body(EdicoesResponse.class));

        return mapeador.mapearEdicoes(resposta, obraExternaId, pagina, tamanho,
                propriedades.getUrlBase(), propriedades.getUrlCapas());
    }

    @Override
    public EdicaoExternaResumoResponse detalharEdicao(
            String obraExternaId,
            String edicaoExternaId) {
        exigirHabilitado();
        DocumentoEdicao resposta = executar(() -> cliente.get()
                .uri("/books/{edicaoId}.json", edicaoExternaId)
                .retrieve()
                .body(DocumentoEdicao.class));

        return mapeador.mapearDetalheEdicao(obraExternaId, edicaoExternaId, resposta,
                propriedades.getUrlBase(), propriedades.getUrlCapas());
    }

    @Override
    public CapaExternaResponse baixarCapa(String identificadorCapa) {
        exigirHabilitado();
        aguardarJanelaDeUso();
        return capas.baixar(identificadorCapa);
    }

    private String escaparSintaxePesquisa(String termo) {
        String reservados = "+-&|!(){}[]^\"~*?:\\/";
        StringBuilder seguro = new StringBuilder(termo.length());
        for (int indice = 0; indice < termo.length(); indice++) {
            char caractere = termo.charAt(indice);
            if (reservados.indexOf(caractere) >= 0) {
                seguro.append('\\');
            }
            seguro.append(caractere);
        }
        return seguro.toString();
    }

    private void exigirHabilitado() {
        if (!propriedades.isHabilitado()) {
            throw new ExcecaoServicoExternoIndisponivel(
                    "A consulta a Open Library esta desabilitada.");
        }
    }

    private <T> T executar(ConsultaHttp<T> consulta) {
        aguardarJanelaDeUso();
        try {
            return consulta.executar();
        } catch (HttpClientErrorException.NotFound erro) {
            throw new ExcecaoRecursoNaoEncontrado(
                    "Obra nao encontrada na Open Library.");
        } catch (RestClientException erro) {
            throw new ExcecaoServicoExternoIndisponivel(
                    "A Open Library nao respondeu no momento. Tente novamente em instantes.",
                    erro);
        }
    }

    private void aguardarJanelaDeUso() {
        Duration intervalo = propriedades.getIntervaloMinimo();
        if (intervalo.isZero()) {
            return;
        }

        synchronized (controleFrequencia) {
            long espera = proximaConsultaNanos - System.nanoTime();
            if (espera > 0) {
                try {
                    Thread.sleep(Math.max(1, Duration.ofNanos(espera).toMillis()));
                } catch (InterruptedException erro) {
                    Thread.currentThread().interrupt();
                    throw new ExcecaoServicoExternoIndisponivel(
                            "A consulta a Open Library foi interrompida.", erro);
                }
            }
            proximaConsultaNanos = System.nanoTime() + intervalo.toNanos();
        }
    }

    @FunctionalInterface
    private interface ConsultaHttp<T> {
        T executar();
    }

}
