-- Dados institucionais exibidos somente para bibliotecas publicadas no portal.

ALTER TABLE bibliotecas
    ADD COLUMN descricao VARCHAR(600),
    ADD COLUMN localizacao VARCHAR(180),
    ADD COLUMN cidade VARCHAR(120),
    ADD COLUMN pais VARCHAR(100);

UPDATE bibliotecas
SET descricao = 'Biblioteca pública dedicada ao acesso à leitura, cultura e informação.',
    localizacao = 'Unidade principal',
    cidade = 'Pires do Rio - GO',
    pais = 'Brasil',
    atualizado_em = CURRENT_TIMESTAMP
WHERE slug = 'biblioteca-municipal';
