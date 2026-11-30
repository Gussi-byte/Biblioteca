-- Diagnóstico somente de leitura. Não consulta senhas, conteúdo de tabelas ou segredos.
-- Executar com a identidade que se deseja avaliar; não modificar usuários por este arquivo.
BEGIN READ ONLY;
SET LOCAL statement_timeout = '10s';
SET LOCAL lock_timeout = '5s';
-- Usar built-ins do catálogo, sem funções de schemas graváveis no search_path.
SET LOCAL search_path = pg_catalog;
SELECT jsonb_build_object(
  'usuario_autenticado', session_user,
  'usuario_efetivo', current_user,
  'banco', current_database(),
  'versao_servidor', current_setting('server_version'),
  'search_path_da_auditoria', current_setting('search_path'),
  'flags', (SELECT jsonb_build_object('superusuario', rolsuper, 'criar_roles', rolcreaterole,
    'criar_bancos', rolcreatedb, 'replicacao', rolreplication, 'ignorar_rls', rolbypassrls,
    'heranca', rolinherit) FROM pg_roles WHERE rolname=current_user),
  'banco_atual', (SELECT jsonb_build_object('proprietario', pg_get_userbyid(datdba),
    'conectar', has_database_privilege(current_user, oid, 'CONNECT'),
    'criar', has_database_privilege(current_user, oid, 'CREATE'),
    'temporarias', has_database_privilege(current_user, oid, 'TEMP'))
    FROM pg_database WHERE datname=current_database()),
  'membro_roles_sensiveis', COALESCE((SELECT jsonb_agg(rolname ORDER BY rolname) FROM pg_roles
    WHERE rolname IN ('pg_read_server_files','pg_write_server_files','pg_execute_server_program',
      'pg_read_all_data','pg_write_all_data','pg_signal_backend','pg_checkpoint')
      AND pg_has_role(current_user, oid, 'MEMBER')), '[]'::jsonb),
  'roles_acessiveis', COALESCE((SELECT jsonb_agg(jsonb_build_object('nome',rolname,'superusuario',rolsuper,'criar_roles',rolcreaterole,'criar_bancos',rolcreatedb,'ignorar_rls',rolbypassrls) ORDER BY rolname) FROM pg_roles
    WHERE rolname<>current_user AND rolname !~ '^pg_'
      AND pg_has_role(current_user, oid, 'MEMBER')), '[]'::jsonb),
  'schemas', COALESCE((SELECT jsonb_agg(jsonb_build_object('nome',nspname,
    'proprietario',pg_get_userbyid(nspowner),'uso',has_schema_privilege(current_user,oid,'USAGE'),
    'criar',has_schema_privilege(current_user,oid,'CREATE')) ORDER BY nspname)
    FROM pg_namespace WHERE nspname !~ '^pg_' AND nspname<>'information_schema'), '[]'::jsonb),
  'total_tabelas', (SELECT count(*) FROM pg_class c JOIN pg_namespace n ON n.oid=c.relnamespace
    WHERE c.relkind IN ('r','p','v','m','f') AND n.nspname !~ '^pg_' AND n.nspname<>'information_schema'),
  'tabelas_ate_200', COALESCE((SELECT jsonb_agg(item ORDER BY schema_nome,tabela_nome) FROM (
    SELECT n.nspname AS schema_nome,c.relname AS tabela_nome,jsonb_build_object(
      'schema',n.nspname,'nome',c.relname,'proprietario',pg_get_userbyid(c.relowner),
      'ler',has_table_privilege(current_user,c.oid,'SELECT'),
      'inserir',has_table_privilege(current_user,c.oid,'INSERT'),
      'alterar_dados',has_table_privilege(current_user,c.oid,'UPDATE'),
      'excluir_dados',has_table_privilege(current_user,c.oid,'DELETE'),
      'truncar',has_table_privilege(current_user,c.oid,'TRUNCATE'),
      'criar_trigger',has_table_privilege(current_user,c.oid,'TRIGGER')) AS item
    FROM pg_class c JOIN pg_namespace n ON n.oid=c.relnamespace
    WHERE c.relkind IN ('r','p','v','m','f') AND n.nspname !~ '^pg_' AND n.nspname<>'information_schema'
    ORDER BY n.nspname,c.relname LIMIT 200) itens), '[]'::jsonb),
  'total_sequencias', (SELECT count(*) FROM pg_class c JOIN pg_namespace n ON n.oid=c.relnamespace
    WHERE c.relkind='S' AND n.nspname !~ '^pg_'),
  'sequencias_ate_200', COALESCE((SELECT jsonb_agg(item ORDER BY schema_nome,sequencia_nome) FROM (
    SELECT n.nspname AS schema_nome,c.relname AS sequencia_nome,jsonb_build_object(
      'schema',n.nspname,'nome',c.relname,'proprietario',pg_get_userbyid(c.relowner),
      'uso',has_sequence_privilege(current_user,c.oid,'USAGE'),
      'ler',has_sequence_privilege(current_user,c.oid,'SELECT'),
      'alterar',has_sequence_privilege(current_user,c.oid,'UPDATE')) AS item
    FROM pg_class c JOIN pg_namespace n ON n.oid=c.relnamespace
    WHERE c.relkind='S' AND n.nspname !~ '^pg_'
    ORDER BY n.nspname,c.relname LIMIT 200) itens), '[]'::jsonb),
  'grants_futuros', COALESCE((SELECT jsonb_agg(jsonb_build_object(
    'criador',pg_get_userbyid(d.defaclrole),'schema',COALESCE(n.nspname,'(global)'),
    'tipo_objeto',d.defaclobjtype::text,'acl',d.defaclacl::text) ORDER BY d.defaclrole,d.defaclnamespace,d.defaclobjtype)
    FROM pg_default_acl d LEFT JOIN pg_namespace n ON n.oid=d.defaclnamespace), '[]'::jsonb)
);
COMMIT;
