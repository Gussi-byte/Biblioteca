-- Preserva as categorias do cadastro legado no catálogo bibliográfico.
-- A relação é compartilhada porque descreve a obra, não a cópia local.

CREATE TABLE obra_bibliografica_categoria (
    obra_bibliografica_id BIGINT NOT NULL,
    categoria_id BIGINT NOT NULL,
    CONSTRAINT pk_obra_bibliografica_categoria
        PRIMARY KEY (obra_bibliografica_id, categoria_id),
    CONSTRAINT fk_obra_bibliografica_categoria_obra
        FOREIGN KEY (obra_bibliografica_id)
        REFERENCES obras_bibliograficas (id)
        ON DELETE CASCADE,
    CONSTRAINT fk_obra_bibliografica_categoria_categoria
        FOREIGN KEY (categoria_id) REFERENCES categorias (id)
);

CREATE INDEX idx_obra_bibliografica_categoria_categoria
    ON obra_bibliografica_categoria (categoria_id);

INSERT INTO obra_bibliografica_categoria (
    obra_bibliografica_id,
    categoria_id
)
SELECT DISTINCT
    bibliografica.id,
    legado.categoria_id
FROM obras_bibliograficas bibliografica
JOIN obra_categoria legado
  ON legado.obra_id = bibliografica.obra_legada_id;
