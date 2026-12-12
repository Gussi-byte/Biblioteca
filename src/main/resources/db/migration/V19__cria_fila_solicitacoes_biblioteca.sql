-- Somente pedidos pendentes. Nenhuma biblioteca, cargo ou vínculo é criado por esta migration.
CREATE TABLE solicitacoes_criacao_biblioteca (
    id UUID PRIMARY KEY,
    solicitante_id BIGINT NOT NULL,
    nome VARCHAR(150) NOT NULL CHECK (LENGTH(TRIM(nome)) > 0),
    visibilidade VARCHAR(20) NOT NULL CHECK (visibilidade IN ('PUBLICA', 'PRIVADA')),
    descricao VARCHAR(600),
    pais VARCHAR(100) NOT NULL CHECK (LENGTH(TRIM(pais)) > 0),
    cidade VARCHAR(120) NOT NULL CHECK (LENGTH(TRIM(cidade)) > 0),
    regiao VARCHAR(60),
    endereco VARCHAR(180),
    criado_em TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT fk_solicitacao_criacao_conta FOREIGN KEY (solicitante_id)
        REFERENCES usuarios(id) ON DELETE CASCADE,
    CONSTRAINT uk_solicitacao_criacao_solicitante UNIQUE (solicitante_id)
);
CREATE INDEX ix_solicitacao_criacao_data ON solicitacoes_criacao_biblioteca(criado_em, id);

CREATE TABLE solicitacao_biblioteca_horarios (
    solicitacao_id UUID NOT NULL,
    dia INTEGER NOT NULL CHECK (dia BETWEEN 0 AND 6),
    inicio TIME NOT NULL,
    fim TIME NOT NULL,
    CONSTRAINT uk_solicitacao_horario_dia PRIMARY KEY (solicitacao_id, dia),
    CONSTRAINT ck_solicitacao_horario_ordem CHECK (inicio < fim),
    CONSTRAINT fk_solicitacao_horario FOREIGN KEY (solicitacao_id)
        REFERENCES solicitacoes_criacao_biblioteca(id) ON DELETE CASCADE
);
