-- Executada somente após todas as migrations, no cluster descartável do ensaio.
-- As tabelas de engajamento e pedidos também precisam conter dados no dump.
UPDATE emprestimos SET reserva_id = 1;
UPDATE bibliotecas SET proprietario_id = 1, classificacao = 'COMUNITARIA' WHERE id = 1;
INSERT INTO biblioteca_horarios(biblioteca_id, dia, inicio, fim) VALUES (1, 0, '09:00', '17:00');
INSERT INTO preferencias_portal_usuario VALUES (1, 'ESCURO');

INSERT INTO engajamento_controle (id, iniciado_em, ultima_amostra)
VALUES (1, '2026-12-01T13:00:00Z', '2026-12-01T13:05:00Z');
INSERT INTO engajamento_sessoes
    (id, usuario_id, inicio, ultimo_sinal, ultima_atividade, segundos, etapa, entrou_biblioteca)
VALUES ('00000000-0000-4000-8000-000000000001', 1, '2026-12-01T13:00:00Z',
    '2026-12-01T13:05:00Z', '2026-12-01T13:05:00Z', 300, 4, TRUE);
INSERT INTO engajamento_paginas_hora (hora, pagina, visualizacoes)
VALUES ('2026-12-01T13:00:00Z', 'PORTAL_BIBLIOTECAS', 7);
INSERT INTO engajamento_uso_hora
    (hora, sessoes, medidas, segundos, galeria, biblioteca, reserva, entradas)
VALUES ('2026-12-01T13:00:00Z', 1, 1, 300, 1, 1, 1, 1);
INSERT INTO engajamento_picos_hora (hora, pico)
VALUES ('2026-12-01T13:00:00Z', 1);

INSERT INTO solicitacoes_criacao_biblioteca
    (id, solicitante_id, chave_envio, nome, visibilidade, descricao, pais, cidade, regiao, endereco, criado_em)
VALUES ('00000000-0000-4000-8000-000000000002', 1, '00000000-0000-4000-8000-000000000002', 'Biblioteca de ensaio', 'PUBLICA',
    'Pedido fictício para recuperação.', 'Brasil', 'Recife', 'PE', 'Endereço fictício', '2026-12-01T10:00:00-03:00');
INSERT INTO solicitacao_biblioteca_horarios (solicitacao_id, dia, inicio, fim)
VALUES ('00000000-0000-4000-8000-000000000002', 1, '08:00', '17:00');
