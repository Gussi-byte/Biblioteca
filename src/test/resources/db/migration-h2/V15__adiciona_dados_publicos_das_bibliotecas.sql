-- Variante de teste equivalente à V15 PostgreSQL, adaptada à sintaxe do H2.

ALTER TABLE bibliotecas
    ADD COLUMN descricao VARCHAR(600);

ALTER TABLE bibliotecas
    ADD COLUMN localizacao VARCHAR(180);

ALTER TABLE bibliotecas
    ADD COLUMN cidade VARCHAR(120);

ALTER TABLE bibliotecas
    ADD COLUMN pais VARCHAR(100);

UPDATE bibliotecas
SET descricao = 'Biblioteca pública dedicada ao acesso à leitura, cultura e informação.',
    localizacao = 'Unidade principal',
    cidade = 'Pires do Rio - GO',
    pais = 'Brasil',
    atualizado_em = CURRENT_TIMESTAMP
WHERE slug = 'biblioteca-municipal';
