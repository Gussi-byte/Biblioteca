package com.library.demo.catalogo.infraestrutura.catalogoexterno.openlibrary;

import java.text.Normalizer;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import org.springframework.stereotype.Component;

/** Converte apenas assuntos conhecidos em categorias controladas em PT-BR. */
@Component
public class MapeadorCategoriasOpenLibrary {

    private static final Map<String, String> CATEGORIA_POR_ASSUNTO = criarMapa();

    public List<String> mapear(Collection<String> assuntos) {
        if (assuntos == null || assuntos.isEmpty()) {
            return List.of();
        }

        Set<String> categorias = new LinkedHashSet<>();
        for (String assunto : assuntos) {
            if (assunto == null || assunto.isBlank()) {
                continue;
            }
            for (String parte : assunto.split("\\s*--\\s*")) {
                String categoria = CATEGORIA_POR_ASSUNTO.get(normalizar(parte));
                if (categoria != null) {
                    categorias.add(categoria);
                }
            }
        }
        return List.copyOf(categorias);
    }

    private static Map<String, String> criarMapa() {
        Map<String, String> mapa = new LinkedHashMap<>();
        adicionar(mapa, "Romance",
                "romance", "romances", "romance fiction", "romantic fiction",
                "romantic novels", "love stories", "love story");
        adicionar(mapa, "Hist\u00f3rico",
                "historia", "history", "historical fiction", "historical novel",
                "historical novels", "historiography", "ficcao historica");
        adicionar(mapa, "Cl\u00e1ssico",
                "classico", "classicos", "classics", "classic literature",
                "literary classics", "literatura classica");
        adicionar(mapa, "Acad\u00eamico",
                "academico", "academic literature", "textbook", "textbooks",
                "study guide", "study guides", "study and teaching",
                "education", "educational works", "livro didatico",
                "livros didaticos");
        return Map.copyOf(mapa);
    }

    private static void adicionar(
            Map<String, String> mapa,
            String categoria,
            String... assuntos) {
        for (String assunto : assuntos) {
            mapa.put(normalizar(assunto), categoria);
        }
    }

    private static String normalizar(String valor) {
        String semAcentos = Normalizer.normalize(valor, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "");
        return semAcentos
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", " ")
                .trim()
                .replaceAll("\\s+", " ");
    }
}
