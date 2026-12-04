-- Sem hist?rico anterior inventado: coleta ap?s a implanta??o, detalhes 30 dias, totais 90 dias.
CREATE TABLE engajamento_controle (
    id INTEGER PRIMARY KEY CHECK (id = 1),
    iniciado_em TIMESTAMP WITH TIME ZONE NOT NULL,
    ultima_amostra TIMESTAMP WITH TIME ZONE
);
CREATE TABLE engajamento_sessoes (
    id VARCHAR(36) PRIMARY KEY,
    usuario_id BIGINT NOT NULL REFERENCES usuarios(id) ON DELETE CASCADE,
    inicio TIMESTAMP WITH TIME ZONE NOT NULL,
    ultimo_sinal TIMESTAMP WITH TIME ZONE NOT NULL,
    ultima_atividade TIMESTAMP WITH TIME ZONE,
    segundos BIGINT NOT NULL DEFAULT 0 CHECK (segundos >= 0),
    etapa INTEGER NOT NULL DEFAULT 1 CHECK (etapa BETWEEN 1 AND 4),
    entrou_biblioteca BOOLEAN NOT NULL DEFAULT FALSE
);
CREATE INDEX ix_engajamento_sessao_inicio ON engajamento_sessoes(inicio, usuario_id);
CREATE INDEX ix_engajamento_sessao_atividade ON engajamento_sessoes(ultima_atividade);
CREATE TABLE engajamento_paginas_hora (
    hora TIMESTAMP WITH TIME ZONE NOT NULL,
    pagina VARCHAR(40) NOT NULL,
    visualizacoes BIGINT NOT NULL CHECK (visualizacoes >= 0),
    PRIMARY KEY (hora, pagina)
);
CREATE TABLE engajamento_uso_hora (
    hora TIMESTAMP WITH TIME ZONE PRIMARY KEY,
    sessoes BIGINT NOT NULL DEFAULT 0,
    medidas BIGINT NOT NULL DEFAULT 0,
    segundos BIGINT NOT NULL DEFAULT 0,
    galeria BIGINT NOT NULL DEFAULT 0,
    biblioteca BIGINT NOT NULL DEFAULT 0,
    reserva BIGINT NOT NULL DEFAULT 0,
    entradas BIGINT NOT NULL DEFAULT 0,
    CHECK (sessoes >= 0 AND medidas >= 0 AND segundos >= 0 AND galeria >= 0
        AND biblioteca >= 0 AND reserva >= 0 AND entradas >= 0)
);
CREATE TABLE engajamento_picos_hora (
    hora TIMESTAMP WITH TIME ZONE PRIMARY KEY,
    pico BIGINT NOT NULL CHECK (pico >= 0)
);
