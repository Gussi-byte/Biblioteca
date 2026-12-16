-- Somente criadores identificados pela biblioteca recebem o novo cargo institucional.
UPDATE usuario_biblioteca
SET perfil = 'DONO', atualizado_em = CURRENT_TIMESTAMP
WHERE EXISTS (
    SELECT 1 FROM bibliotecas
    WHERE bibliotecas.id = usuario_biblioteca.biblioteca_id
      AND bibliotecas.proprietario_id = usuario_biblioteca.usuario_id
);
