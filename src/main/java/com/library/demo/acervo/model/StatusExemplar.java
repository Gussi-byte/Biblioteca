package com.library.demo.acervo.model;

/** Estados iniciais dos exemplares durante a transição do modelo legado. */
public enum StatusExemplar {
    DISPONIVEL,
    EMPRESTADO,
    RESERVADO,
    REVISAO,
    RASCUNHO;

    public static StatusExemplar aPartirDe(StatusObra status) {
        return status == null
                ? DISPONIVEL
                : valueOf(status.name());
    }
}
