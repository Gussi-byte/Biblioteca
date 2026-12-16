-- Pedidos anteriores mantêm sua justificativa; a categoria passa a ser exigida pela aplicação.
ALTER TABLE solicitacoes_criacao_biblioteca ADD COLUMN categoria_recusa VARCHAR(30);
ALTER TABLE solicitacoes_criacao_biblioteca ADD CONSTRAINT ck_pedido_categoria_recusa CHECK (
    categoria_recusa IS NULL OR (estado = 'RECUSADA' AND categoria_recusa IN (
        'INFORMACAO_INCOMPLETA', 'DADOS_INAPROPRIADOS', 'DADOS_SENSIVEIS')));
