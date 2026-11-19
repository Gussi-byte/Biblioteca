CREATE TABLE preferencias_portal_usuario (
    usuario_id BIGINT PRIMARY KEY REFERENCES usuarios(id) ON DELETE CASCADE,
    tema VARCHAR(6) NOT NULL,
    CONSTRAINT ck_preferencia_portal_tema CHECK (tema IN ('CLARO', 'ESCURO'))
);
