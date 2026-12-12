package com.library.demo.acervo.aplicacao.dto.item;

import com.library.demo.acervo.compatibilidade.Obra;
import com.library.demo.acervo.compatibilidade.StatusObra;
import com.library.demo.catalogo.dominio.TipoObra;

/** Metadados editáveis do formulário; identidade, instituição e capa são do servidor. */
public record DadosObraRequest(
        String titulo,
        String subtitulo,
        String descricao,
        StatusObra status,
        TipoObra tipo,
        Integer anoPublicacao,
        String isbn,
        String edicao,
        String volume,
        String idioma,
        Integer quantidadePaginas,
        String codigoCdu) {

    public static DadosObraRequest vazio() {
        return new DadosObraRequest(null, null, null, StatusObra.DISPONIVEL,
                TipoObra.LIVRO, null, null, null, null, null, null, null);
    }

    /** Cria sempre uma instância sem ID; a edição carrega a entidade pelo ID da rota. */
    public Obra paraObra() {
        Obra obra = new Obra();
        obra.setTitulo(titulo);
        obra.setSubtitulo(subtitulo);
        obra.setDescricao(descricao);
        obra.setStatus(status == null ? StatusObra.DISPONIVEL : status);
        obra.setTipo(tipo == null ? TipoObra.LIVRO : tipo);
        obra.setAnoPublicacao(anoPublicacao);
        obra.setIsbn(isbn);
        obra.setEdicao(edicao);
        obra.setVolume(volume);
        obra.setIdioma(idioma);
        obra.setQuantidadePaginas(quantidadePaginas);
        obra.setCodigoCdu(codigoCdu);
        return obra;
    }
}
