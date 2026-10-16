-- Vincula o catálogo legado à primeira instituição sem alterar os registros.

ALTER TABLE obras ADD COLUMN biblioteca_id BIGINT;

UPDATE obras
SET biblioteca_id = (
    SELECT id
    FROM bibliotecas
    WHERE slug = 'biblioteca-municipal'
);

ALTER TABLE obras ALTER COLUMN biblioteca_id SET NOT NULL;

ALTER TABLE obras
    ADD CONSTRAINT fk_obras_biblioteca
    FOREIGN KEY (biblioteca_id) REFERENCES bibliotecas (id);

CREATE INDEX idx_obras_biblioteca
    ON obras (biblioteca_id);
