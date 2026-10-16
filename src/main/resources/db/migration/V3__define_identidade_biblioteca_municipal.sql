-- Define a primeira identidade institucional sem trocar a chave da biblioteca.
-- Os vínculos criados na V2 continuam apontando para o mesmo registro.

UPDATE bibliotecas
SET nome = 'Biblioteca Municipal',
    slug = 'biblioteca-municipal',
    atualizado_em = CURRENT_TIMESTAMP
WHERE slug = 'biblioteca-padrao';
