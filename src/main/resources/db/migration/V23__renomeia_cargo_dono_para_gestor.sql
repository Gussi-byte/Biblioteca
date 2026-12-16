-- Preserva os vínculos e suas permissões ao atualizar o nome do cargo.
UPDATE usuario_biblioteca SET perfil = 'GESTOR' WHERE perfil = 'DONO';
UPDATE usuarios SET perfil = 'GESTOR' WHERE perfil = 'DONO';

UPDATE historico_gestao_usuarios
SET valor_anterior = 'GESTOR'
WHERE tipo = 'PERFIL' AND valor_anterior = 'DONO';

UPDATE historico_gestao_usuarios
SET valor_novo = 'GESTOR'
WHERE tipo = 'PERFIL' AND valor_novo = 'DONO';
