-- Somente o cluster descartável criado por testar-recuperacao-postgres.mjs.
-- Os IDs são gerados pelo banco para também verificar a recuperação das sequências.
INSERT INTO usuarios (nome_usuario, email, senha, perfil, ativo, criado_em, atualizado_em)
VALUES ('Leitor de Ensaio', 'leitor@example.invalid', 'nao-autenticavel', 'LEITOR', TRUE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
       ('Equipe de Ensaio', 'equipe@example.invalid', 'nao-autenticavel', 'ADMINISTRADOR', TRUE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);
INSERT INTO obras (titulo, descricao, status, tipo)
VALUES ('Livro de ensaio', 'Registro fictício para recuperação — acentuação preservada.', 'DISPONIVEL', 'LIVRO');
INSERT INTO reservas (version, obra_id, usuario_id, status, criado_em)
VALUES (0, 1, 1, 'ATENDIDA', CURRENT_TIMESTAMP);
INSERT INTO emprestimos (obra_id, usuario_id, data_emprestimo, data_devolucao_prevista, status, criado_em)
VALUES (1, 1, CURRENT_DATE, CURRENT_DATE + 7, 'ATIVO', CURRENT_TIMESTAMP);
INSERT INTO notificacoes (usuario_id, tipo, titulo, mensagem, lida, criado_em)
VALUES (1, 'RESERVA_ATENDIDA', 'Ensaio de recuperação', 'Mensagem fictícia, sem destinatário real.', FALSE, CURRENT_TIMESTAMP);
