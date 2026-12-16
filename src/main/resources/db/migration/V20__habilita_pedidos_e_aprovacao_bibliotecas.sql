-- Mantém V19 intacta e transforma a fila em um ciclo com retenção limitada.
ALTER TABLE solicitacoes_criacao_biblioteca DROP CONSTRAINT uk_solicitacao_criacao_solicitante;
ALTER TABLE solicitacoes_criacao_biblioteca ADD COLUMN estado VARCHAR(20) DEFAULT 'PENDENTE' NOT NULL;
ALTER TABLE solicitacoes_criacao_biblioteca ADD COLUMN pendencia BOOLEAN DEFAULT TRUE;
ALTER TABLE solicitacoes_criacao_biblioteca ADD COLUMN chave_envio UUID;
UPDATE solicitacoes_criacao_biblioteca SET chave_envio = id;
ALTER TABLE solicitacoes_criacao_biblioteca ALTER COLUMN chave_envio SET NOT NULL;
ALTER TABLE solicitacoes_criacao_biblioteca ADD COLUMN impressao VARCHAR(64) DEFAULT '' NOT NULL;
ALTER TABLE solicitacoes_criacao_biblioteca ADD COLUMN decidido_em TIMESTAMP WITH TIME ZONE;
ALTER TABLE solicitacoes_criacao_biblioteca ADD COLUMN moderador_id BIGINT REFERENCES usuarios(id) ON DELETE SET NULL;
ALTER TABLE solicitacoes_criacao_biblioteca ADD COLUMN motivo VARCHAR(500);
ALTER TABLE solicitacoes_criacao_biblioteca ADD COLUMN biblioteca_id BIGINT REFERENCES bibliotecas(id) ON DELETE SET NULL;
ALTER TABLE solicitacoes_criacao_biblioteca ADD COLUMN aviso_suporte_em TIMESTAMP WITH TIME ZONE;
ALTER TABLE solicitacoes_criacao_biblioteca ADD COLUMN aviso_resultado_em TIMESTAMP WITH TIME ZONE;
ALTER TABLE solicitacoes_criacao_biblioteca ADD CONSTRAINT uk_pedido_pendente_conta UNIQUE (solicitante_id, pendencia);
ALTER TABLE solicitacoes_criacao_biblioteca ADD CONSTRAINT uk_pedido_chave_conta UNIQUE (solicitante_id, chave_envio);
ALTER TABLE solicitacoes_criacao_biblioteca ADD CONSTRAINT ck_pedido_estado CHECK (
    (estado = 'PENDENTE' AND pendencia IS TRUE AND decidido_em IS NULL)
    OR (estado IN ('APROVADA','RECUSADA','EXPIRADA','CANCELADA') AND pendencia IS NULL AND decidido_em IS NOT NULL));
CREATE INDEX ix_pedido_estado_data ON solicitacoes_criacao_biblioteca(estado, criado_em, id);
CREATE INDEX ix_pedido_retencao ON solicitacoes_criacao_biblioteca(decidido_em, id);

ALTER TABLE bibliotecas ADD COLUMN proprietario_id BIGINT REFERENCES usuarios(id);
ALTER TABLE bibliotecas ADD COLUMN regiao VARCHAR(60);
ALTER TABLE bibliotecas ADD COLUMN classificacao VARCHAR(30);
CREATE INDEX ix_biblioteca_proprietario ON bibliotecas(proprietario_id);

CREATE TABLE biblioteca_horarios (
    biblioteca_id BIGINT NOT NULL REFERENCES bibliotecas(id) ON DELETE CASCADE,
    dia INTEGER NOT NULL CHECK (dia BETWEEN 0 AND 6),
    inicio TIME NOT NULL,
    fim TIME NOT NULL,
    PRIMARY KEY (biblioteca_id, dia),
    CHECK (inicio < fim)
);
CREATE TABLE imagens_biblioteca (
    id UUID PRIMARY KEY,
    solicitacao_id UUID UNIQUE REFERENCES solicitacoes_criacao_biblioteca(id) ON DELETE CASCADE,
    biblioteca_id BIGINT UNIQUE REFERENCES bibliotecas(id) ON DELETE CASCADE,
    conteudo BYTEA NOT NULL,
    CONSTRAINT ck_imagem_biblioteca_origem CHECK (
        (solicitacao_id IS NOT NULL AND biblioteca_id IS NULL)
        OR (solicitacao_id IS NULL AND biblioteca_id IS NOT NULL)),
    CONSTRAINT ck_imagem_biblioteca_bytes CHECK (octet_length(conteudo) BETWEEN 1 AND 524288)
);
CREATE TABLE controle_criacao_biblioteca (
    id INTEGER PRIMARY KEY CHECK (id = 1),
    janela_inicio TIMESTAMP WITH TIME ZONE NOT NULL,
    envios INTEGER NOT NULL CHECK (envios >= 0)
);
INSERT INTO controle_criacao_biblioteca(id, janela_inicio, envios)
VALUES (1, CURRENT_TIMESTAMP, 0);
