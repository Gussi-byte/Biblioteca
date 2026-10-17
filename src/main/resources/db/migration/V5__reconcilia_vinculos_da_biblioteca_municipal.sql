-- Repara a lacuna entre o cadastro de usuários e a associação institucional.
-- Vínculos existentes, inclusive os desativados, são preservados sem alterações.

INSERT INTO usuario_biblioteca (
    usuario_id,
    biblioteca_id,
    perfil,
    ativo,
    criado_em,
    atualizado_em
)
SELECT
    usuario.id,
    biblioteca.id,
    usuario.perfil,
    usuario.ativo,
    CURRENT_TIMESTAMP,
    CURRENT_TIMESTAMP
FROM usuarios usuario
CROSS JOIN bibliotecas biblioteca
WHERE biblioteca.slug = 'biblioteca-municipal'
  AND NOT EXISTS (
      SELECT 1
      FROM usuario_biblioteca vinculo
      WHERE vinculo.usuario_id = usuario.id
        AND vinculo.biblioteca_id = biblioteca.id
  );
