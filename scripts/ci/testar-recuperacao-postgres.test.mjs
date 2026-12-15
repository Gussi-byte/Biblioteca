import { concederRuntime } from './papeis-postgres.mjs';
import assert from 'node:assert/strict';
import test from 'node:test';
import { spawnSync } from 'node:child_process';
import { mkdtempSync, mkdirSync, rmSync, writeFileSync, readFileSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { basename, dirname, join, resolve } from 'node:path';
import { argumentosValidos, migrationsPublicadas } from './testar-recuperacao-postgres.mjs';

function temporario(t) {
  const pasta = mkdtempSync(join(tmpdir(), 'biblioteca-restore-contrato-'));
  t.after(() => {
    assert.equal(dirname(resolve(pasta)), resolve(tmpdir()));
    assert.match(basename(pasta), /^biblioteca-restore-contrato-/);
    rmSync(pasta, { recursive: true, force: true });
  });
  return pasta;
}

// O inventário usa SQL real do projeto e a variante certa de V15, sem alterar migrations.
test('ensaio seleciona todas as migrations PostgreSQL previstas pelo deploy em ordem', () => {
  const migrations = migrationsPublicadas();
  const workflow = readFileSync(new URL('../../.github/workflows/deploy.yml', import.meta.url), 'utf8');
  const ultimaVersao = Number(workflow.match(/EXPECTED_FLYWAY_VERSION: "([0-9]+)"/)?.[1]);
  assert.ok(Number.isInteger(ultimaVersao) && ultimaVersao > 0);
  assert.deepEqual(migrations.map(item => item.versao), Array.from({ length: ultimaVersao }, (_, i) => i + 1));
  assert.match(migrations[14].caminho.replaceAll('\\', '/'), /migration-postgresql\/V15__/);
  assert.equal(migrations.some(item => item.caminho.includes('migration-h2')), false);
});

// Sequência faltante ou duplicada não pode produzir uma falsa prova de recuperação.
for (const [nome, versoes] of [['lacuna', [1, 3]], ['duplicidade', [1, 1]]]) {
  test(`inventário recusa ${nome} nas migrations`, t => {
    const pasta = temporario(t);
    for (const diretorio of ['migration', 'migration-postgresql']) mkdirSync(join(pasta, 'src/main/resources/db', diretorio), { recursive: true });
    for (const [i, versao] of versoes.entries()) writeFileSync(join(pasta, 'src/main/resources/db', i === 0 ? 'migration' : 'migration-postgresql', `V${versao}__teste.sql`), 'SELECT 1;');
    assert.throws(() => migrationsPublicadas(pasta), /ausentes ou duplicadas/);
  });
}

// Só o diretório dos executáveis é configurável. Não há parâmetro de host, dump ou destino real.
test('CLI exige execução explícita e recusa parâmetros de conexão externa', t => {
  const pasta = temporario(t);
  for (const ferramenta of ['initdb', 'pg_ctl', 'psql', 'pg_dump', 'pg_restore']) writeFileSync(join(pasta, ferramenta + (process.platform === 'win32' ? '.exe' : '')), '');
  assert.equal(argumentosValidos(['--executar', '--bin', pasta]), resolve(pasta));
  for (const args of [[], ['--bin', pasta], ['--executar', '--bin', pasta, '--host=remoto']]) {
    assert.throws(() => argumentosValidos(args));
  }
});

test('ferramenta ausente impede criar o cluster', t => {
  assert.throws(() => argumentosValidos(['--executar', '--bin', temporario(t)]), /Ferramenta ausente/);
});

test('executar sem confirmação falha sem iniciar PostgreSQL', () => {
  const resultado = spawnSync(process.execPath, ['scripts/ci/testar-recuperacao-postgres.mjs'], { encoding: 'utf8', timeout: 10_000 });
  assert.ifError(resultado.error);
  assert.equal(resultado.status, 1);
  assert.match(resultado.stderr, /Use --executar/);
  assert.equal(resultado.stdout, '');
});

// A aplicação pode manipular os dados de negócio, mas não o histórico das migrations.
test('grant de runtime exclui o histórico Flyway e não concede TRUNCATE ou DDL', () => {
  const chamadas = [];
  concederRuntime((banco, sql) => chamadas.push({ banco, sql }), ['usuarios', 'flyway_schema_history']);
  assert.equal(chamadas.length, 2);
  assert.ok(chamadas.every(item => item.banco === 'ensaio_origem'));
  assert.match(chamadas[0].sql, /SELECT, INSERT, UPDATE, DELETE ON TABLE public."usuarios"/);
  assert.doesNotMatch(chamadas.map(item => item.sql).join('\n'), /flyway_schema_history|TRUNCATE|CREATE|ALL PRIVILEGES/);
});

// Uma entrada malformada deve ser recusada antes do primeiro GRANT, sem SQL parcial.
test('lista de grants recusa identificadores malformados antes de executar SQL', () => {
  const chamadas = [];
  for (const nome of ['usuarios; DROP TABLE usuarios', 'schema.usuarios', '"usuarios"']) {
    assert.throws(() => concederRuntime((...args) => chamadas.push(args), ['usuarios', nome]));
  }
  assert.deepEqual(chamadas, []);
});

// Remover o ensaio ou torná-lo opcional não pode deixar o gate de testes verde.
test('CI exige restauração real no gate de testes e publica somente o resumo', () => {
  const workflow = readFileSync(new URL('../../.github/workflows/deploy.yml', import.meta.url), 'utf8');
  const testes = workflow.split('  testes:')[1].split('  validar-imagem-pr:')[0];
  const etapas = testes.split(/^      - name:/m);
  const ensaio = etapas.find(etapa => etapa.includes('run: node scripts/ci/testar-recuperacao-postgres.mjs --executar'));
  assert.ok(ensaio, 'O gate deve executar dump/restore real, além dos testes de contrato.');
  assert.ok(ensaio.includes('--bin /usr/lib/postgresql/16/bin > recuperacao-postgres.json'));
  assert.doesNotMatch(ensaio, /if:|continue-on-error:|\|\|/);
  const artefato = etapas.find(etapa => etapa.includes('name: recuperacao-postgres'));
  assert.ok(artefato);
  assert.match(artefato, /path: recuperacao-postgres\.json\s+retention-days: 7/);
  assert.doesNotMatch(artefato, /\.dump|postgres\.log|senha-sintetica/);
});
