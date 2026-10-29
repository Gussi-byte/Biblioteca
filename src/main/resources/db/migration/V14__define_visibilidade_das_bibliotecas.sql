-- Instituições privadas não participam da descoberta pública por padrão.

ALTER TABLE bibliotecas
    ADD COLUMN visibilidade VARCHAR(20) DEFAULT 'PRIVADA' NOT NULL;

ALTER TABLE bibliotecas
    ADD CONSTRAINT ck_bibliotecas_visibilidade
    CHECK (visibilidade IN ('PUBLICA', 'PRIVADA'));

UPDATE bibliotecas
SET visibilidade = 'PUBLICA',
    atualizado_em = CURRENT_TIMESTAMP
WHERE slug = 'biblioteca-municipal';
