-- Transforma as preferências visuais globais em configurações institucionais.
-- Os dados existentes continuam pertencendo à Biblioteca Municipal.

ALTER TABLE configuracao_visual
    ADD COLUMN biblioteca_id BIGINT;

UPDATE configuracao_visual
SET biblioteca_id = (
    SELECT id
    FROM bibliotecas
    WHERE slug = 'biblioteca-municipal'
);

ALTER TABLE configuracao_visual
    ALTER COLUMN biblioteca_id SET NOT NULL;

ALTER TABLE configuracao_visual
    ADD CONSTRAINT uk_configuracao_visual_biblioteca
        UNIQUE (biblioteca_id);

ALTER TABLE configuracao_visual
    ADD CONSTRAINT fk_configuracao_visual_biblioteca
        FOREIGN KEY (biblioteca_id) REFERENCES bibliotecas (id);

ALTER TABLE imagem_marca
    ADD COLUMN biblioteca_id BIGINT;

ALTER TABLE imagem_marca
    ADD COLUMN codigo VARCHAR(64);

UPDATE imagem_marca
SET biblioteca_id = (
        SELECT id
        FROM bibliotecas
        WHERE slug = 'biblioteca-municipal'
    ),
    codigo = id;

ALTER TABLE imagem_marca
    ALTER COLUMN biblioteca_id SET NOT NULL;

ALTER TABLE imagem_marca
    ALTER COLUMN codigo SET NOT NULL;

ALTER TABLE imagem_marca
    ADD CONSTRAINT uk_imagem_marca_biblioteca_codigo
        UNIQUE (biblioteca_id, codigo);

ALTER TABLE imagem_marca
    ADD CONSTRAINT fk_imagem_marca_biblioteca
        FOREIGN KEY (biblioteca_id) REFERENCES bibliotecas (id);

CREATE INDEX idx_imagem_marca_biblioteca
    ON imagem_marca (biblioteca_id);
