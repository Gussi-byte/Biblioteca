-- O indicador semanal evita varrer todas as contas.
CREATE INDEX ix_engajamento_usuario_criacao ON usuarios(criado_em);
