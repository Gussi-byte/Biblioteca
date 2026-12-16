package com.library.demo.biblioteca.aplicacao.dto;

import com.library.demo.biblioteca.dominio.Biblioteca;

/** Dados públicos mínimos de uma instituição exibida no portal. */
public record BibliotecaPortalResponse(
        String nome,
        String slug,
        String descricao,
        String localizacao,
        String cidade,
        String pais,
        long quantidadeObras, Long id,
        com.library.demo.biblioteca.dominio.VisibilidadeBiblioteca visibilidade,
        String regiao, java.util.List<HorarioBibliotecaResponse> horarios, String imagemUrl) {

    public java.util.List<HorarioBibliotecaResponse.DiaSemana> semanaFuncionamento() {
        return HorarioBibliotecaResponse.semana(horarios);
    }

    public static BibliotecaPortalResponse de(
            Biblioteca biblioteca,
            long quantidadeObras) {
        return de(biblioteca, quantidadeObras, false);
    }

    public static BibliotecaPortalResponse de(Biblioteca biblioteca, long quantidadeObras, boolean temImagem) {
        return new BibliotecaPortalResponse(
                biblioteca.getNome(),
                biblioteca.getSlug(),
                biblioteca.getDescricao(),
                biblioteca.getLocalizacao(),
                biblioteca.getCidade(),
                biblioteca.getPais(),
                quantidadeObras, biblioteca.getId(), biblioteca.getVisibilidade(), biblioteca.getRegiao(),
                biblioteca.getHorarios().stream().map(h ->
                    new HorarioBibliotecaResponse(h.getDia(), h.getInicio(), h.getFim())).toList(),
                temImagem ? "/portal/bibliotecas/" + biblioteca.getId() + "/imagem" : null);
    }
}
