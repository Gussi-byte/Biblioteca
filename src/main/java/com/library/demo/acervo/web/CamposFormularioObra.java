package com.library.demo.acervo.web;

import java.util.List;
import java.util.Map;
import java.util.Set;

/** Recusa campos fora do contrato antes de importar, gravar arquivo ou abrir o caso de uso. */
public final class CamposFormularioObra {
    private static final Set<String> PERMITIDOS = Set.of(
            "titulo", "subtitulo", "descricao", "status", "tipo", "anoPublicacao",
            "isbn", "edicao", "volume", "idioma", "quantidadePaginas", "codigoCdu",
            "autorNomes", "categoriasNomes", "arquivoCapa", "editora", "codigoTombo",
            "condicao", "localizacao", "observacoes", "obraBibliograficaId", "edicaoCatalogoId",
            "obraExternaId", "edicaoExternaId", "id", "_csrf", "_contexto_navegacao");
    private static final Set<String> SOMENTE_CADASTRO = Set.of(
            "obraBibliograficaId", "edicaoCatalogoId", "obraExternaId", "edicaoExternaId");

    private CamposFormularioObra() {
    }

    public static void validar(Map<String, List<String>> campos, Long idAtualizacao) {
        for (var campo : campos.entrySet()) {
            if (!PERMITIDOS.contains(campo.getKey()) || campo.getValue().size() != 1) {
                throw new IllegalArgumentException("O formulário contém campos não permitidos ou repetidos.");
            }
            String valor = campo.getValue().getFirst();
            if ("id".equals(campo.getKey()) && valor != null && !valor.isBlank()
                    && (idAtualizacao == null || !idAtualizacao.toString().equals(valor))) {
                throw new IllegalArgumentException("A identidade da obra não pode ser alterada pelo formulário.");
            }
            if (idAtualizacao != null && SOMENTE_CADASTRO.contains(campo.getKey())
                    && valor != null && !valor.isBlank()) {
                throw new IllegalArgumentException("A origem do catálogo não pode ser alterada nesta edição.");
            }
        }
    }
}
