package com.library.demo.catalogo.infraestrutura.catalogoexterno.openlibrary;

import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.library.demo.catalogo.aplicacao.CatalogoExternoGateway;
import com.library.demo.catalogo.aplicacao.dto.PaginaResponse;
import com.library.demo.catalogo.aplicacao.dto.externo.CapaExternaResponse;
import com.library.demo.catalogo.aplicacao.dto.externo.EdicaoExternaResumoResponse;
import com.library.demo.catalogo.aplicacao.dto.externo.ObraExternaDetalheResponse;
import com.library.demo.catalogo.aplicacao.dto.externo.ObraExternaResumoResponse;
import com.library.demo.catalogo.dominio.TipoObra;
import com.library.demo.compartilhado.excecao.ExcecaoRecursoNaoEncontrado;
import com.library.demo.compartilhado.excecao.ExcecaoServicoExternoIndisponivel;

import tools.jackson.databind.JsonNode;

/** Adaptador HTTP de baixo volume para pesquisa e edicoes da Open Library. */
@Component
public class OpenLibraryClient implements CatalogoExternoGateway {

    private static final String CAMPOS_PESQUISA = String.join(",",
            "key", "title", "subtitle", "author_name", "first_publish_year",
            "edition_count", "subject", "cover_i");
    private static final Pattern ANO =
            Pattern.compile("(?<!\\d)(1\\d{3}|20\\d{2}|2100)(?!\\d)");
    private static final Pattern VOLUME = Pattern.compile(
            "(?iu)\\b(?:vol(?:ume)?|tomo)\\s*[.:º°-]?\\s*([\\p{L}\\d]+)");
    private static final Pattern PAGINAS = Pattern.compile("(?<!\\d)(\\d{1,5})(?!\\d)");

    private final RestClient cliente;
    private final PropriedadesOpenLibrary propriedades;
    private final MapeadorCategoriasOpenLibrary mapeadorCategorias;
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
        this.mapeadorCategorias = mapeadorCategorias;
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

        List<ObraExternaResumoResponse> itens = lista(
                resposta == null ? null : resposta.documentos())
                .stream()
                .map(this::mapearObra)
                .filter(Objects::nonNull)
                .toList();
        long total = resposta == null ? 0 : Math.max(0, resposta.total());
        return pagina(itens, pagina, tamanho, total);
    }

    @Override
    public ObraExternaDetalheResponse detalharObra(String obraExternaId) {
        exigirHabilitado();
        ObraResponse resposta = executar(() -> cliente.get()
                .uri("/works/{obraId}.json", obraExternaId)
                .retrieve()
                .body(ObraResponse.class));
        if (resposta == null || limpar(resposta.titulo()) == null) {
            throw new ExcecaoServicoExternoIndisponivel(
                    "A Open Library retornou uma obra sem os dados obrigatorios.");
        }

        Long capaId = lista(resposta.capas()).stream()
                .filter(Objects::nonNull)
                .filter(valor -> valor > 0)
                .findFirst()
                .orElse(null);
        return new ObraExternaDetalheResponse(
                obraExternaId,
                limitar(resposta.titulo(), 255),
                limitar(resposta.subtitulo(), 255),
                extrairDescricao(resposta.descricao()),
                inferirTipo(resposta.assuntos()),
                extrairAno(resposta.primeiraPublicacao()),
                mapeadorCategorias.mapear(resposta.assuntos()),
                identificadorCapa(capaId),
                montarUrlCapa(capaId),
                propriedades.getUrlBase()
                        .resolve("/works/" + obraExternaId)
                        .toString());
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

        List<EdicaoExternaResumoResponse> itens = lista(
                resposta == null ? null : resposta.edicoes())
                .stream()
                .map(edicao -> mapearEdicao(obraExternaId, edicao))
                .filter(Objects::nonNull)
                .sorted((primeira, segunda) -> compararEdicoes(primeira, segunda))
                .toList();
        long total = resposta == null ? 0 : Math.max(0, resposta.total());
        return pagina(itens, pagina, tamanho, total);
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
        if (resposta == null || !pertenceAObra(resposta, obraExternaId)) {
            throw new ExcecaoRecursoNaoEncontrado(
                    "A edição não pertence à obra selecionada na Open Library.");
        }

        EdicaoExternaResumoResponse edicao = mapearEdicao(
                obraExternaId,
                resposta);
        if (edicao == null || !edicaoExternaId.equals(edicao.idExterno())) {
            throw new ExcecaoServicoExternoIndisponivel(
                    "A Open Library retornou uma edição sem os dados obrigatórios.");
        }
        return edicao;
    }

    @Override
    public CapaExternaResponse baixarCapa(String identificadorCapa) {
        exigirHabilitado();
        aguardarJanelaDeUso();
        return capas.baixar(identificadorCapa);
    }

    private ObraExternaResumoResponse mapearObra(DocumentoPesquisa documento) {
        String id = extrairId(documento.chave(), "W");
        String titulo = limitar(documento.titulo(), 255);
        if (id == null || titulo == null) {
            return null;
        }
        return new ObraExternaResumoResponse(
                id,
                titulo,
                limitar(documento.subtitulo(), 255),
                textosValidos(documento.autores()),
                inferirTipo(documento.assuntos()),
                documento.primeiraPublicacao(),
                documento.quantidadeEdicoes(),
                mapeadorCategorias.mapear(documento.assuntos()),
                identificadorCapa(documento.capaId()),
                montarUrlCapa(documento.capaId()),
                propriedades.getUrlBase().resolve("/works/" + id).toString());
    }

    private EdicaoExternaResumoResponse mapearEdicao(
            String obraExternaId,
            DocumentoEdicao edicao) {
        String id = extrairId(edicao.chave(), "M");
        String titulo = limitar(edicao.titulo(), 255);
        if (id == null || titulo == null) {
            return null;
        }
        Long capaId = lista(edicao.capas()).stream()
                .filter(Objects::nonNull)
                .filter(valor -> valor > 0)
                .findFirst()
                .orElse(null);
        return new EdicaoExternaResumoResponse(
                id,
                obraExternaId,
                titulo,
                limitar(edicao.subtitulo(), 255),
                primeiro(edicao.editoras()),
                primeiroIsbn(edicao.isbn13(), edicao.isbn10()),
                limitar(edicao.nomeEdicao(), 255),
                extrairVolume(edicao.nomeEdicao(), edicao.series()),
                extrairAno(edicao.dataPublicacao()),
                mapearIdioma(edicao.idiomas()),
                mapearFormato(edicao.formatoFisico()),
                edicao.quantidadePaginas() == null
                        ? extrairPaginas(edicao.paginacao())
                        : edicao.quantidadePaginas(),
                identificadorCapa(capaId),
                montarUrlCapa(capaId),
                propriedades.getUrlBase().resolve("/books/" + id).toString());
    }

    private TipoObra inferirTipo(List<String> assuntos) {
        for (String assunto : lista(assuntos)) {
            String valor = assunto == null ? "" : assunto.toLowerCase(Locale.ROOT);
            if (valor.equals("periodicals") || valor.equals("magazines")) {
                return TipoObra.REVISTA;
            }
            if (valor.equals("newspapers")) {
                return TipoObra.JORNAL;
            }
            if (valor.equals("articles")) {
                return TipoObra.ARTIGO;
            }
        }
        return TipoObra.LIVRO;
    }

    private String mapearIdioma(List<Referencia> idiomas) {
        String codigo = lista(idiomas).stream()
                .filter(Objects::nonNull)
                .map(referencia -> referencia.chave())
                .filter(Objects::nonNull)
                .map(chave -> chave.substring(chave.lastIndexOf('/') + 1))
                .findFirst()
                .orElse("");
        return switch (codigo) {
            case "por" -> "Portugu\u00eas";
            case "eng" -> "Ingl\u00eas";
            case "spa" -> "Espanhol";
            case "fre", "fra" -> "Franc\u00eas";
            default -> "Outro";
        };
    }

    private Integer extrairAno(String data) {
        if (data == null) {
            return null;
        }
        Matcher resultado = ANO.matcher(data);
        return resultado.find() ? Integer.valueOf(resultado.group(1)) : null;
    }

    private String extrairVolume(String nomeEdicao, List<String> series) {
        String volume = extrairVolume(nomeEdicao);
        if (volume != null) {
            return volume;
        }
        return lista(series).stream()
                .map(valor -> extrairVolume(valor))
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(null);
    }

    private String extrairVolume(String valor) {
        String texto = limpar(valor);
        if (texto == null) {
            return null;
        }
        Matcher resultado = VOLUME.matcher(texto);
        return resultado.find() ? "Volume " + resultado.group(1) : null;
    }

    private Integer extrairPaginas(String paginacao) {
        String texto = limpar(paginacao);
        if (texto == null) {
            return null;
        }
        Matcher resultado = PAGINAS.matcher(texto);
        Integer paginas = null;
        while (resultado.find()) {
            paginas = Integer.valueOf(resultado.group(1));
        }
        return paginas;
    }

    private String mapearFormato(String formato) {
        String valor = limpar(formato);
        if (valor == null) {
            return null;
        }
        return switch (valor.toLowerCase(Locale.ROOT)) {
            case "hardcover", "hardback" -> "Capa dura";
            case "paperback" -> "Brochura";
            case "mass market paperback" -> "Brochura de bolso";
            case "ebook", "e-book" -> "Livro digital";
            default -> limitar(valor, 80);
        };
    }

    private String primeiroIsbn(List<String> isbn13, List<String> isbn10) {
        String isbn = primeiro(isbn13);
        return isbn == null ? primeiro(isbn10) : isbn;
    }

    private String primeiro(List<String> valores) {
        return lista(valores).stream()
                .map(valor -> limitar(valor, 255))
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(null);
    }

    private List<String> textosValidos(List<String> valores) {
        return lista(valores).stream()
                .map(valor -> limitar(valor, 255))
                .filter(Objects::nonNull)
                .distinct()
                .limit(30)
                .toList();
    }

    private String montarUrlCapa(Long capaId) {
        if (capaId == null || capaId <= 0) {
            return null;
        }
        return propriedades.getUrlCapas()
                .resolve("/b/id/" + capaId + "-M.jpg?default=false")
                .toString();
    }

    private String identificadorCapa(Long capaId) {
        return capaId == null || capaId <= 0 ? null : capaId.toString();
    }

    private boolean pertenceAObra(
            DocumentoEdicao edicao,
            String obraExternaId) {
        return lista(edicao.obras()).stream()
                .filter(Objects::nonNull)
                .map(referencia -> referencia.chave())
                .filter(Objects::nonNull)
                .map(chave -> chave.substring(chave.lastIndexOf('/') + 1))
                .anyMatch(obraExternaId::equals);
    }

    private String extrairId(String chave, String sufixo) {
        if (chave == null) {
            return null;
        }
        String id = chave.substring(chave.lastIndexOf('/') + 1);
        return id.matches("OL[0-9]+" + sufixo) ? id : null;
    }

    private String limpar(String valor) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        String higienizado = valor
                .replaceAll("[\\p{Cntrl}&&[^\\r\\n\\t]]", "")
                .trim();
        return higienizado.isBlank() ? null : higienizado;
    }

    private String limitar(String valor, int tamanhoMaximo) {
        String limpo = limpar(valor);
        if (limpo == null || limpo.length() <= tamanhoMaximo) {
            return limpo;
        }
        return limpo.substring(0, tamanhoMaximo).trim();
    }

    private String extrairDescricao(JsonNode descricao) {
        if (descricao == null || descricao.isNull()) {
            return null;
        }
        if (descricao.isString()) {
            return normalizarDescricao(descricao.stringValue());
        }
        JsonNode valor = descricao.get("value");
        return valor != null && valor.isString()
                ? normalizarDescricao(valor.stringValue())
                : null;
    }

    private String normalizarDescricao(String descricao) {
        String texto = limitar(descricao, 10_000);
        if (texto == null) {
            return null;
        }
        return texto
                .replaceAll("(?m)^\\s*>\\s?", "")
                .replaceAll("\\*\\*([^*]+)\\*\\*", "$1")
                .replaceAll("__([^_]+)__", "$1")
                .trim();
    }

    private int compararEdicoes(
            EdicaoExternaResumoResponse primeira,
            EdicaoExternaResumoResponse segunda) {
        int idioma = Boolean.compare(
                !"Portugu\u00eas".equals(primeira.idioma()),
                !"Portugu\u00eas".equals(segunda.idioma()));
        if (idioma != 0) {
            return idioma;
        }

        Integer primeiroAno = primeira.anoPublicacao();
        Integer segundoAno = segunda.anoPublicacao();
        if (primeiroAno == null) {
            return segundoAno == null ? 0 : 1;
        }
        if (segundoAno == null) {
            return -1;
        }
        return segundoAno.compareTo(primeiroAno);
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

    private <T> PaginaResponse<T> pagina(
            List<T> itens,
            int pagina,
            int tamanho,
            long total) {
        long quantidadePaginas = total == 0
                ? 0
                : (long) Math.ceil((double) total / tamanho);
        int totalPaginas = (int) Math.min(Integer.MAX_VALUE, quantidadePaginas);
        return new PaginaResponse<>(itens, pagina, tamanho, total, totalPaginas);
    }

    private <T> List<T> lista(List<T> valores) {
        return valores == null ? List.of() : valores;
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

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record PesquisaResponse(
            @JsonAlias({"numFound", "num_found"}) long total,
            @JsonProperty("docs") List<DocumentoPesquisa> documentos) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record DocumentoPesquisa(
            @JsonProperty("key") String chave,
            @JsonProperty("title") String titulo,
            @JsonProperty("subtitle") String subtitulo,
            @JsonProperty("author_name") List<String> autores,
            @JsonProperty("first_publish_year") Integer primeiraPublicacao,
            @JsonProperty("edition_count") Integer quantidadeEdicoes,
            @JsonProperty("subject") List<String> assuntos,
            @JsonProperty("cover_i") Long capaId) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record ObraResponse(
            @JsonProperty("title") String titulo,
            @JsonProperty("subtitle") String subtitulo,
            @JsonProperty("description") JsonNode descricao,
            @JsonProperty("first_publish_date") String primeiraPublicacao,
            @JsonProperty("subjects") List<String> assuntos,
            @JsonProperty("covers") List<Long> capas) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record EdicoesResponse(
            @JsonAlias({"size", "numFound", "num_found"}) long total,
            @JsonProperty("entries") List<DocumentoEdicao> edicoes) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record DocumentoEdicao(
            @JsonProperty("key") String chave,
            @JsonProperty("title") String titulo,
            @JsonProperty("subtitle") String subtitulo,
            @JsonProperty("publishers") List<String> editoras,
            @JsonProperty("isbn_13") List<String> isbn13,
            @JsonProperty("isbn_10") List<String> isbn10,
            @JsonProperty("edition_name") String nomeEdicao,
            @JsonProperty("publish_date") String dataPublicacao,
            @JsonProperty("languages") List<Referencia> idiomas,
            @JsonProperty("physical_format") String formatoFisico,
            @JsonProperty("pagination") String paginacao,
            @JsonProperty("series") List<String> series,
            @JsonProperty("number_of_pages") Integer quantidadePaginas,
            @JsonProperty("covers") List<Long> capas,
            @JsonProperty("works") List<Referencia> obras) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record Referencia(@JsonProperty("key") String chave) {
    }
}
