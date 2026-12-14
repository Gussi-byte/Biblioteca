package com.library.demo.catalogo.infraestrutura.catalogoexterno.openlibrary;

import java.net.URI;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.library.demo.catalogo.aplicacao.dto.PaginaResponse;
import com.library.demo.catalogo.aplicacao.dto.externo.EdicaoExternaResumoResponse;
import com.library.demo.catalogo.aplicacao.dto.externo.ObraExternaDetalheResponse;
import com.library.demo.catalogo.aplicacao.dto.externo.ObraExternaResumoResponse;
import com.library.demo.catalogo.dominio.TipoObra;
import com.library.demo.catalogo.infraestrutura.catalogoexterno.openlibrary.RespostasOpenLibrary.DocumentoEdicao;
import com.library.demo.catalogo.infraestrutura.catalogoexterno.openlibrary.RespostasOpenLibrary.DocumentoPesquisa;
import com.library.demo.catalogo.infraestrutura.catalogoexterno.openlibrary.RespostasOpenLibrary.EdicoesResponse;
import com.library.demo.catalogo.infraestrutura.catalogoexterno.openlibrary.RespostasOpenLibrary.ObraResponse;
import com.library.demo.catalogo.infraestrutura.catalogoexterno.openlibrary.RespostasOpenLibrary.PesquisaResponse;
import com.library.demo.catalogo.infraestrutura.catalogoexterno.openlibrary.RespostasOpenLibrary.Referencia;
import com.library.demo.compartilhado.excecao.ExcecaoRecursoNaoEncontrado;
import com.library.demo.compartilhado.excecao.ExcecaoServicoExternoIndisponivel;

import tools.jackson.databind.JsonNode;

/** Converte dados do provedor sem HTTP, persistência ou configuração mutável. */
final class MapeadorRespostaOpenLibrary {

    private static final Pattern ANO =
            Pattern.compile("(?<!\\d)(1\\d{3}|20\\d{2}|2100)(?!\\d)");
    private static final Pattern VOLUME = Pattern.compile(
            "(?iu)\\b(?:vol(?:ume)?|tomo)\\s*[.:º°-]?\\s*([\\p{L}\\d]+)");
    private static final Pattern PAGINAS = Pattern.compile("(?<!\\d)(\\d{1,5})(?!\\d)");

    private final MapeadorCategoriasOpenLibrary mapeadorCategorias;

    MapeadorRespostaOpenLibrary(MapeadorCategoriasOpenLibrary mapeadorCategorias) {
        this.mapeadorCategorias = mapeadorCategorias;
    }

    PaginaResponse<ObraExternaResumoResponse> mapearPesquisa(
            PesquisaResponse resposta, int pagina, int tamanho, URI urlBase, URI urlCapas) {
        if (resposta == null) {
            throw new ExcecaoServicoExternoIndisponivel(
                    "A Open Library retornou uma pesquisa sem os dados obrigatórios.");
        }
        List<ObraExternaResumoResponse> itens = lista(resposta.documentos())
                .stream()
                .filter(Objects::nonNull)
                .map(documento -> mapearObra(documento, urlBase, urlCapas))
                .filter(Objects::nonNull)
                .toList();
        validarPaginaRecebida(resposta.documentos(), itens, resposta.total());
        return pagina(itens, pagina, tamanho, Math.max(0, resposta.total()));
    }

    ObraExternaDetalheResponse mapearDetalheObra(
            String obraExternaId, ObraResponse resposta, URI urlBase, URI urlCapas) {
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
                montarUrlCapa(capaId, urlCapas),
                urlBase
                        .resolve("/works/" + obraExternaId)
                        .toString());
    }

    PaginaResponse<EdicaoExternaResumoResponse> mapearEdicoes(
            EdicoesResponse resposta, String obraExternaId, int pagina, int tamanho,
            URI urlBase, URI urlCapas) {
        if (resposta == null) {
            throw new ExcecaoServicoExternoIndisponivel(
                    "A Open Library retornou uma lista de edições sem os dados obrigatórios.");
        }
        List<EdicaoExternaResumoResponse> itens = lista(resposta.edicoes())
                .stream()
                .filter(Objects::nonNull)
                .map(edicao -> mapearEdicao(obraExternaId, edicao, urlBase, urlCapas))
                .filter(Objects::nonNull)
                .sorted((primeira, segunda) -> compararEdicoes(primeira, segunda))
                .toList();
        validarPaginaRecebida(resposta.edicoes(), itens, resposta.total());
        return pagina(itens, pagina, tamanho, Math.max(0, resposta.total()));
    }

    EdicaoExternaResumoResponse mapearDetalheEdicao(
            String obraExternaId, String edicaoExternaId, DocumentoEdicao resposta,
            URI urlBase, URI urlCapas) {

        if (resposta == null) {
            throw new ExcecaoServicoExternoIndisponivel(
                    "A Open Library retornou uma edição sem os dados obrigatórios.");
        }
        if (!pertenceAObra(resposta, obraExternaId)) {
            throw new ExcecaoRecursoNaoEncontrado(
                    "A edição não pertence à obra selecionada na Open Library.");
        }

        EdicaoExternaResumoResponse edicao = mapearEdicao(
                obraExternaId,
                resposta, urlBase, urlCapas);
        if (edicao == null || !edicaoExternaId.equals(edicao.idExterno())) {
            throw new ExcecaoServicoExternoIndisponivel(
                    "A Open Library retornou uma edição sem os dados obrigatórios.");
        }
        return edicao;
    }

    private ObraExternaResumoResponse mapearObra(DocumentoPesquisa documento, URI urlBase, URI urlCapas) {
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
                montarUrlCapa(documento.capaId(), urlCapas),
                urlBase.resolve("/works/" + id).toString());
    }

    private EdicaoExternaResumoResponse mapearEdicao(
            String obraExternaId,
            DocumentoEdicao edicao, URI urlBase, URI urlCapas) {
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
                montarUrlCapa(capaId, urlCapas),
                urlBase.resolve("/books/" + id).toString());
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

    private String montarUrlCapa(Long capaId, URI urlCapas) {
        if (capaId == null || capaId <= 0) {
            return null;
        }
        return urlCapas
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

    private void validarPaginaRecebida(List<?> recebidos, List<?> itens, long total) {
        boolean listaObrigatoriaAusente = recebidos == null && total > 0;
        boolean somenteRegistrosInvalidos = recebidos != null && !recebidos.isEmpty() && itens.isEmpty();
        if (listaObrigatoriaAusente || somenteRegistrosInvalidos) {
            throw new ExcecaoServicoExternoIndisponivel(
                    "A Open Library retornou uma página sem registros válidos.");
        }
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

}
