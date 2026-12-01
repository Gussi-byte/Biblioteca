import assert from 'node:assert/strict';
import { randomBytes } from 'node:crypto';
import { readFileSync } from 'node:fs';

// Estes papéis só existem no cluster descartável do ensaio, nunca no banco da aplicação.
export const papeisEnsaio = Object.freeze({ migracao: 'ensaio_migracao', runtime: 'ensaio_runtime', backup: 'ensaio_backup' });
const sqlDiagnostico = readFileSync(new URL('../banco/diagnosticar-privilegios.sql', import.meta.url), 'utf8');

export function prepararPapeis(sqlAdmin) {
  const senhas = Object.fromEntries(Object.values(papeisEnsaio).map(nome => [nome, randomBytes(32).toString('hex')]));
  for (const [nome, senha] of Object.entries(senhas)) {
    sqlAdmin('postgres', `CREATE ROLE ${nome} LOGIN NOSUPERUSER NOCREATEDB NOCREATEROLE NOREPLICATION NOBYPASSRLS NOINHERIT PASSWORD '${senha}';`);
  }
  for (const banco of ['ensaio_origem', 'ensaio_restaurado', 'ensaio_negativo']) {
    sqlAdmin('postgres', `ALTER DATABASE ${banco} OWNER TO ${papeisEnsaio.migracao};
      REVOKE ALL ON DATABASE ${banco} FROM PUBLIC;
      GRANT CONNECT ON DATABASE ${banco} TO ${papeisEnsaio.runtime}, ${papeisEnsaio.backup};`);
    sqlAdmin(banco, `ALTER SCHEMA public OWNER TO ensaio_migracao;
      REVOKE ALL ON SCHEMA public FROM PUBLIC;
      GRANT USAGE ON SCHEMA public TO ${papeisEnsaio.runtime}, ${papeisEnsaio.backup};
      ALTER DEFAULT PRIVILEGES FOR ROLE ${papeisEnsaio.migracao} IN SCHEMA public
        GRANT SELECT ON TABLES TO ${papeisEnsaio.backup};
      ALTER DEFAULT PRIVILEGES FOR ROLE ${papeisEnsaio.migracao} IN SCHEMA public
        GRANT SELECT ON SEQUENCES TO ${papeisEnsaio.backup};`);
  }
  return senhas;
}

export function concederRuntime(sqlMigracao, tabelas, banco = 'ensaio_origem') {
  // Lista vinda do inventário do ensaio; histórico de migrations nunca recebe DML do runtime.
  for (const tabela of tabelas) assert.match(tabela, /^[a-z][a-z0-9_]*$/);
  for (const tabela of tabelas) {
    if (tabela === 'flyway_schema_history') continue;
    sqlMigracao(banco, `GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE public."${tabela}" TO ${papeisEnsaio.runtime};`);
  }
  sqlMigracao(banco, `GRANT USAGE ON ALL SEQUENCES IN SCHEMA public TO ${papeisEnsaio.runtime};`);
}

export function verificarPapeis(sqlComo, sqlMigracao, sqlAdmin) {
  const banco = 'ensaio_origem';
  const diagnosticos = Object.fromEntries(Object.keys(papeisEnsaio).map(papel => [papel, JSON.parse(sqlComo(papel, banco, sqlDiagnostico))]));
  for (const diagnostico of Object.values(diagnosticos)) {
    const { flags } = diagnostico;
    assert.equal(flags.superusuario || flags.criar_roles || flags.criar_bancos || flags.replicacao || flags.ignorar_rls, false);
    assert.deepEqual(diagnostico.membro_roles_sensiveis, []);
    assert.deepEqual(diagnostico.roles_acessiveis, []);
  }
  assert.equal(diagnosticos.runtime.banco_atual.criar, false);
  assert.equal(diagnosticos.runtime.banco_atual.temporarias, false);
  assert.equal(diagnosticos.runtime.schemas.some(schema => schema.criar), false);
  assert.equal(diagnosticos.runtime.tabelas_ate_200.some(tabela => tabela.truncar || tabela.criar_trigger), false);
  assert.equal(diagnosticos.backup.tabelas_ate_200.some(tabela => tabela.inserir || tabela.alterar_dados || tabela.excluir_dados), false);

  // Conexões autenticadas de verdade: não simular os usuários com SET ROLE do superusuário.
  sqlComo('runtime', banco, `BEGIN;
    UPDATE usuarios SET telefone='(00) 00000-0000' WHERE id=1;
    INSERT INTO usuarios (nome_usuario,email,senha,perfil,ativo,criado_em,atualizado_em)
      VALUES ('Ensaio CRUD','crud@example.invalid','nao-autenticavel','LEITOR',TRUE,now(),now());
    DELETE FROM usuarios WHERE email='crud@example.invalid';
    SELECT count(*) FROM usuarios;
    ROLLBACK;`);

  // Toda recusa deve ser de privilégio (42501), não erro de sintaxe ou de fixture.
  const recusas = [
    ['runtime', 'CREATE ROLE papel_indevido'],
    ['runtime', 'CREATE DATABASE banco_indevido'],
    ['runtime', 'CREATE TABLE public.tabela_indevida (id integer)'],
    ['runtime', 'CREATE TEMP TABLE temporaria_indevida (id integer)'],
    ['runtime', 'ALTER TABLE public.usuarios ADD COLUMN indevida integer'],
    ['runtime', 'TRUNCATE public.usuarios CASCADE'],
    ['runtime', 'SELECT rolpassword FROM pg_authid'],
    ['runtime', `SET ROLE ${papeisEnsaio.migracao}`],
    ['backup', 'UPDATE public.usuarios SET ativo=false'],
    ['backup', 'ALTER TABLE public.usuarios ADD COLUMN indevida integer'],
  ];
  for (const [papel, comando] of recusas) {
    const resultado = sqlComo(papel, banco, `${comando};`, true);
    assert.equal(resultado.status, 3, `Ação restrita foi aceita: ${papel}.`);
    assert.equal(resultado.stderr.match(/\b([0-9]{2}[0-9A-Z]{3})\b/)?.[1], '42501', `Recusa não corresponde a privilégio: ${papel}, ${comando.split(' ').slice(0, 2).join(' ')}.`);
  }

  // Objetos futuros não liberam acesso ao runtime por defaults amplos.
  sqlMigracao(banco, 'CREATE TABLE public.objeto_futuro (id integer); INSERT INTO public.objeto_futuro VALUES (1);');
  assert.equal(sqlComo('backup', banco, 'SELECT count(*) FROM public.objeto_futuro;'), '1');
  assert.equal(sqlComo('runtime', banco, 'SELECT * FROM public.objeto_futuro;', true).status, 3);
  sqlMigracao(banco, 'DROP TABLE public.objeto_futuro;');
  // Um nome customizado iniciado em pg sem underscore não pode sumir da auditoria.
  sqlAdmin('postgres', `CREATE ROLE pgensaio_auditoria NOLOGIN CREATEDB;
    GRANT pgensaio_auditoria TO ${papeisEnsaio.runtime};`);
  const herdado = JSON.parse(sqlComo('runtime', banco, sqlDiagnostico));
  assert.ok(herdado.roles_acessiveis.some(role => role.nome === 'pgensaio_auditoria' && role.criar_bancos));
  sqlAdmin('postgres', `REVOKE pgensaio_auditoria FROM ${papeisEnsaio.runtime}; DROP ROLE pgensaio_auditoria;`);
  const bootstrap = JSON.parse(sqlAdmin(banco, sqlDiagnostico));
  assert.equal(bootstrap.flags.superusuario, true, 'O diagnóstico deve reconhecer também a configuração privilegiada.');
  return { diagnosticos, recusasVerificadas: recusas.length, conexoesReais: true,
    observacao: 'SQL das migrations com papel migrador; backup somente leitura; runtime DML sem DDL. Não executa motor Flyway/JPA.' };
}
