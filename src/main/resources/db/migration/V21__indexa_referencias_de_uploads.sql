-- A autorização de cada leitura consulta a referência persistida do arquivo.
-- Índices não exclusivos preservam referências legadas e não alteram visibilidade.
CREATE INDEX idx_obras_arquivo_capa ON obras (nome_arquivo_capa);
CREATE INDEX idx_imagem_marca_url ON imagem_marca (url);
CREATE INDEX idx_usuarios_foto_perfil ON usuarios (foto_perfil_url);
