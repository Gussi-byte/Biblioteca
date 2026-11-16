import assert from 'node:assert/strict';
import test from 'node:test';
import { readFileSync, mkdtempSync, mkdirSync, writeFileSync, utimesSync, readdirSync, rmSync, symlinkSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { resolve, dirname, basename, join } from 'node:path';
import { fileURLToPath } from 'node:url';
import { spawnSync } from 'node:child_process';

const raiz = fileURLToPath(new URL('../../', import.meta.url));
const bash = process.env.BASH_PATH || 'bash';
const sha = 'a'.repeat(40);
const ambiente = { ...process.env, GITHUB_REF: 'refs/heads/main', GITHUB_SHA: sha, GITHUB_REPOSITORY: 'teste/biblioteca' };
const caminhoBash = caminho => caminho.replaceAll('\\', '/').replace(/^([A-Za-z]):/, (_, disco) => `/${disco.toLowerCase()}`);
const executar = (codigo, env = {}, args = []) => spawnSync(bash, ['-c', codigo, 'teste', ...args], {
  cwd: raiz, env: { ...ambiente, ...env }, encoding: 'utf8', timeout: 10_000,
});
function conferir(resultado, status = 0) {
  assert.ifError(resultado.error);
  assert.equal(resultado.status, status, resultado.stdout + resultado.stderr);
}
function validarRef(env = {}) {
  return executar('gh() { if [[ ${FALHA_API:-false} == true ]]; then return 73; fi; printf "%s\\n" "$SHA_REMOTO"; }; export -f gh; source "$1"',
    { SHA_REMOTO: sha, ...env }, [caminhoBash(join(raiz, 'scripts/ci/validar-ref-producao.sh'))]);
}

test('publicação aceita somente o SHA atual de main e falha se a API não responder', () => {
  conferir(validarRef());
  conferir(validarRef({ SHA_REMOTO: 'b'.repeat(40) }), 1);
  conferir(validarRef({ FALHA_API: 'true' }), 73);
});

test('refs não integradas e parâmetros inválidos são recusados sem consultar a API', () => {
  for (const env of [
    { GITHUB_REF: 'refs/heads/fix/nao-integrada' }, { GITHUB_REF: 'refs/pull/1/merge' },
    { GITHUB_SHA: '' }, { GITHUB_REPOSITORY: '../outro' },
  ]) conferir(validarRef({ FALHA_API: 'true', ...env }), 1);
});

test('fingerprint ausente ou malformada bloqueia a operação sem imprimir seu valor', () => {
  const script = caminhoBash(join(raiz, 'scripts/ci/validar-fingerprint-ssh.sh'));
  for (const valor of ['', 'fingerprint-invalida-nao-exibir', 'SHA256:abc', `SHA256:${'a'.repeat(43)}\n`]) {
    const resultado = executar('source "$1"', { SERVER_FINGERPRINT: valor }, [script]);
    conferir(resultado, 1);
    if (valor) assert.equal((resultado.stdout + resultado.stderr).includes(valor), false);
  }
  conferir(executar('source "$1"', { SERVER_FINGERPRINT: `SHA256:${'a'.repeat(43)}` }, [script]));
});

const retencao = readFileSync(join(raiz, '.github/workflows/retencao-backups.yml'), 'utf8');
const partes = retencao.split('          script: |');
assert.equal(partes.length, 2, 'O teste deve executar o bloco remoto real de retenção.');
const scriptRetencao = partes[1].split(/\r?\n/).map(linha => linha.startsWith('            ') ? linha.slice(12) : linha).join('\n');
assert.equal(scriptRetencao.includes('${{'), false, 'Configurações remotas devem chegar por env, não interpoladas como código.');

function fixture(t) {
  const temporario = mkdtempSync(join(tmpdir(), 'biblioteca-protecoes-'));
  const backups = join(temporario, 'backups');
  mkdirSync(backups);
  t.after(() => {
    // Exclusão recursiva limitada ao diretório sintético criado por este teste.
    assert.equal(dirname(resolve(temporario)), resolve(tmpdir()));
    assert.match(basename(temporario), /^biblioteca-protecoes-/);
    rmSync(temporario, { recursive: true, force: true });
  });
  const criar = (nome, dias, conteudo = 'dump-sintetico-nao-restauravel') => {
    writeFileSync(join(backups, nome), conteudo);
    const data = new Date(Date.now() - dias * 86_400_000);
    utimesSync(join(backups, nome), data, data);
  };
  const rodar = (env = {}) => executar(scriptRetencao, {
    BACKUP_DIRECTORY: caminhoBash(backups), BACKUP_RETENTION_DAYS: '30', BACKUP_DRY_RUN: 'false', ...env,
  });
  return { backups, criar, rodar };
}

test('retenção preserva a única cópia, mesmo vencida', t => {
  const f = fixture(t);
  f.criar('biblioteca_pre_flyway_unica.dump', 100);
  conferir(f.rodar());
  assert.deepEqual(readdirSync(f.backups), ['biblioteca_pre_flyway_unica.dump']);
});

test('retenção remove só vencidos fora das três cópias não vazias mais recentes', t => {
  const f = fixture(t);
  for (const dias of [1, 40, 50, 60, 70, 80]) f.criar(`biblioteca_pre_flyway_${dias}.dump`, dias);
  conferir(f.rodar());
  assert.deepEqual(readdirSync(f.backups).sort(), [1, 40, 50].map(d => `biblioteca_pre_flyway_${d}.dump`).sort());
});

test('simulação de retenção não apaga arquivos e dump vazio não substitui cópia preservada', t => {
  const f = fixture(t);
  for (const dias of [40, 50, 60, 70]) f.criar(`biblioteca_pre_flyway_${dias}.dump`, dias);
  f.criar('biblioteca_pre_flyway_vazio.dump', 1, '');
  const antes = readdirSync(f.backups).sort();
  conferir(f.rodar({ BACKUP_DRY_RUN: 'true' }));
  assert.deepEqual(readdirSync(f.backups).sort(), antes);
  conferir(f.rodar());
  assert.deepEqual(readdirSync(f.backups).sort(), antes.filter(n => !n.includes('_70.')));
});

test('retenção não alcança arquivos alheios, nomes fora do padrão ou subdiretórios', t => {
  const f = fixture(t);
  f.criar('documento.txt', 100);
  f.criar('biblioteca_pre_flyway_nome inesperado.dump', 100);
  if (process.platform !== 'win32') f.criar('biblioteca_pre_flyway_nome\ninesperado.dump', 100);
  mkdirSync(join(f.backups, 'subpasta'));
  writeFileSync(join(f.backups, 'subpasta', 'biblioteca_pre_flyway_interno.dump'), 'preservar');
  const antes = readdirSync(f.backups).sort();
  conferir(f.rodar());
  assert.deepEqual(readdirSync(f.backups).sort(), antes);
  for (const dias of ['0', '-1', '10000', '30;exit 0']) conferir(f.rodar({ BACKUP_RETENTION_DAYS: dias }), 1);
  conferir(f.rodar({ BACKUP_DRY_RUN: '' }), 1);
  conferir(f.rodar({ BACKUP_DIRECTORY: '/' }), 1);
});

test('retenção recusa diretório que seja link simbólico', t => {
  const f = fixture(t);
  const destino = join(dirname(f.backups), 'destino');
  mkdirSync(destino);
  const link = join(destino, 'backups');
  try { symlinkSync(f.backups, link, 'dir'); }
  catch (erro) {
    if (process.platform === 'win32' && erro.code === 'EPERM') { t.skip('Criar symlink exige permissão local; CI Linux cobre este cenário.'); return; }
    throw erro;
  }
  conferir(f.rodar({ BACKUP_DIRECTORY: caminhoBash(link) }), 1);
});

test('falha ao inventariar backups bloqueia exclusão, em vez de tratar lista como vazia', t => {
  const f = fixture(t);
  f.criar('biblioteca_pre_flyway_preservado.dump', 100);
  const resultado = executar(`find() { return 74; }; ${scriptRetencao}`, {
    BACKUP_DIRECTORY: caminhoBash(f.backups), BACKUP_RETENTION_DAYS: '30', BACKUP_DRY_RUN: 'false',
  });
  conferir(resultado, 74);
  assert.deepEqual(readdirSync(f.backups), ['biblioteca_pre_flyway_preservado.dump']);
});

test('prontidão exige sucesso e HTML completo nas quatro rotas antes de aprovar', () => {
  const script = caminhoBash(join(raiz, 'scripts/docker/verificar-prontidao.sh'));
  const simular = modo => executar('wget() { local url="${@: -1}"; printf "PROBE %s\\n" "$url" >&2; if [[ $url == */portal/bibliotecas && $MODO == erro ]]; then return 8; fi; if [[ $url == */cadastro && $MODO == incompleto ]]; then printf "<html>parcial"; else printf "<html>teste</html>"; fi; }; source "$1"',
    { MODO: modo }, [script]);
  const saudavel = simular('saudavel');
  conferir(saudavel);
  assert.equal((saudavel.stderr.match(/PROBE /g) || []).length, 4);
  conferir(simular('erro'), 1);
  conferir(simular('incompleto'), 1);
});

test('toda conexão SSH/SCP declara fingerprint e workflows remotos compartilham trava', () => {
  for (const nome of ['deploy.yml', 'retencao-backups.yml']) {
    const yaml = readFileSync(join(raiz, '.github/workflows', nome), 'utf8');
    assert.match(yaml, /^concurrency:\r?\n/m);
    assert.match(yaml, /biblioteca-producao/);
    for (const etapa of yaml.split(/^      - name:/m).slice(1)) {
      if (/uses: appleboy\/(?:ssh|scp)-action@/.test(etapa))
        assert.match(etapa, /fingerprint: \$\{\{ secrets\.SERVER_FINGERPRINT \}\}/);
    }
  }
  const deploy = readFileSync(join(raiz, '.github/workflows/deploy.yml'), 'utf8');
  assert.match(deploy, /cancel-in-progress: \$\{\{ github\.event_name == 'pull_request' \}\}/);
  assert.match(deploy, /diagnostico-uploads:\s+if:.*github\.ref == 'refs\/heads\/main'/);
  assert.match(deploy, /promover-imagem:\s+needs: \[build-and-push, deploy\]/);
  const gate = deploy.indexOf('docker exec "$CONTAINER_NAME" sh /usr/local/bin/verificar-prontidao.sh');
  assert.ok(gate > deploy.indexOf('trap restaurar_aplicacao_anterior ERR'));
  assert.ok(gate < deploy.lastIndexOf('trap - ERR'));
});
