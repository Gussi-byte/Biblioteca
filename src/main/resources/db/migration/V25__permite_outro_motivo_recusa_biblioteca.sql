ALTER TABLE solicitacoes_criacao_biblioteca DROP CONSTRAINT ck_pedido_categoria_recusa;
ALTER TABLE solicitacoes_criacao_biblioteca ADD CONSTRAINT ck_pedido_categoria_recusa CHECK (
    categoria_recusa IS NULL OR (estado = 'RECUSADA' AND categoria_recusa IN (
        'INFORMACAO_INCOMPLETA', 'DADOS_INAPROPRIADOS', 'DADOS_SENSIVEIS', 'OUTRO')));
