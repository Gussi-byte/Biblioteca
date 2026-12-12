package com.library.demo.acervo.dominio;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import com.library.demo.catalogo.dominio.TipoObra;

/** Recorte validado antes de consultar o catálogo institucional. */
public record ConsultaCatalogo(int pagina, int tamanho, String termo, String campo,
        List<TipoObra> tipos, List<String> periodos, List<String> categorias, String ordem) {
    public ConsultaCatalogo {
        validarPaginacao(pagina, tamanho, 36);
        termo = normalizar(termo, 120);
        if (campo == null || ordem == null || !Set.of("livre", "titulo", "autor", "assunto").contains(campo)
                || !Set.of("titulo", "autor", "recentes", "antigos").contains(ordem)) {
            throw new IllegalArgumentException("Campo de busca ou ordenação inválido.");
        }
        if ((tipos != null && tipos.stream().anyMatch(java.util.Objects::isNull)) || (periodos != null && periodos.stream().anyMatch(java.util.Objects::isNull))
                || (categorias != null && categorias.stream().anyMatch(java.util.Objects::isNull))) {
            throw new IllegalArgumentException("Filtros do catálogo inválidos.");
        }
        tipos = tipos == null ? List.of() : List.copyOf(tipos);
        periodos = periodos == null ? List.of() : List.copyOf(periodos);
        categorias = categorias == null ? List.of() : List.copyOf(categorias);
        if (tipos.size() > 4 || periodos.size() > 4 || categorias.size() > 30
                || !Set.of("2020+", "2010-2019", "2000-2009", "antes-2000").containsAll(periodos)) {
            throw new IllegalArgumentException("Filtros do catálogo inválidos.");
        }
        categorias = categorias.stream().map(nome -> normalizar(nome, 255)).distinct().toList();
        if (categorias.contains("")) throw new IllegalArgumentException("Categoria inválida.");
    }

    public static void validarPaginacao(int pagina, int tamanho, int maximo) {
        if (pagina < 0 || tamanho < 1 || tamanho > maximo
                || (long) pagina * tamanho > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("Página ou tamanho inválido.");
        }
    }

    private static String normalizar(String valor, int limite) {
        if (valor == null) return "";
        if (valor.length() > limite) throw new IllegalArgumentException("Texto de busca muito longo.");
        return Normalizer.normalize(valor.strip(), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT);
    }
}
