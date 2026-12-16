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

const scriptRetencao = readFileSync(join(raiz, 'scripts/deploy/reter-backups.sh'), 'utf8');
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

test('retenção recusa link em diretório ancestral sem tocar no destino', t => {
  const f = fixture(t);
  const destino = join(dirname(f.backups), 'destino-real');
  const backupsReais = join(destino, 'backups');
  mkdirSync(backupsReais, { recursive: true });
  writeFileSync(join(backupsReais, 'preservar.txt'), 'arquivo-alheio');
  const link = join(dirname(f.backups), 'atalho');
  try { symlinkSync(destino, link, process.platform === 'win32' ? 'junction' : 'dir'); }
  catch (erro) {
    if (['EPERM', 'EACCES', 'ENOTSUP'].includes(erro.code)) return t.skip('Link não permitido neste ambiente.');
    throw erro;
  }
  // Dry-run mantém a regressão sem exclusões, mesmo antes da correção.
  conferir(f.rodar({ BACKUP_DIRECTORY: caminhoBash(join(link, 'backups')), BACKUP_DRY_RUN: 'true' }), 1);
  assert.equal(readFileSync(join(backupsReais, 'preservar.txt'), 'utf8'), 'arquivo-alheio');
});

test('retenção recusa caminho não canônico antes do inventário', t => {
  const f = fixture(t);
  mkdirSync(join(dirname(f.backups), 'intermediario'));
  const naoCanonico = `${caminhoBash(dirname(f.backups))}/intermediario/../backups`;
  conferir(f.rodar({ BACKUP_DIRECTORY: naoCanonico, BACKUP_DRY_RUN: 'true' }), 1);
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

test('prontidão exige sucesso e HTML completo nas cinco rotas antes de aprovar', () => {
  const script = caminhoBash(join(raiz, 'scripts/docker/verificar-prontidao.sh'));
  const simular = modo => executar('wget() { local url="${@: -1}"; printf "PROBE %s\\n" "$url" >&2; if [[ $url == */portal/bibliotecas && $MODO == erro ]]; then return 8; fi; if [[ $url == */cadastro && $MODO == incompleto ]]; then printf "<html>parcial"; else printf "<html>teste</html>"; fi; }; source "$1"',
    { MODO: modo }, [script]);
  const saudavel = simular('saudavel');
  conferir(saudavel);
  assert.equal((saudavel.stderr.match(/PROBE /g) || []).length, 5);
  conferir(simular('erro'), 1);
  conferir(simular('incompleto'), 1);
});

test('gate Java aceita somente o build corrigido e recusa versão antiga, parecida ou indisponível', () => {
  const script = caminhoBash(join(raiz, 'scripts/docker/verificar-java.sh'));
  const simular = versao => executar('java() { if [[ $VERSAO == indisponivel ]]; then return 74; fi; printf "    java.runtime.version = %s\\n" "$VERSAO" >&2; }; source "$1"',
    { VERSAO: versao }, [script]);
  conferir(simular('27.0.1.1+4'));
  for (const versao of ['26.0.2+9', '27.0.1+12', '27.0.1.1+3', '27.0.1.10+4', '', 'indisponivel']) {
    conferir(simular(versao), 1);
  }
});

function preparar(t, arquivo, env = {}) {
  const f = fixture(t);
  const output = join(dirname(f.backups), 'github-output');
  const resultado = spawnSync(process.execPath, ['scripts/ci/preparar-script-remoto.mjs', arquivo], {
    cwd: raiz, env: { ...process.env, GITHUB_OUTPUT: output, ...env }, encoding: 'utf8', timeout: 10_000,
  });
  return { resultado, output };
}

function lerTransporte(output) {
  const linhas = readFileSync(output, 'utf8').trimEnd().split('\n');
  const delimitador = linhas.shift().replace('script<<', '');
  assert.equal(linhas.pop(), delimitador);
  return linhas.join('\n');
}

test('transporte envia Bash literal do checkout, sem incorporar valores de secrets', t => {
  for (const arquivo of ['implantar', 'diagnosticar-uploads', 'reter-backups']) {
    const segredo = 'valor-sintetico-que-nao-pode-entrar-no-script';
    const f = preparar(t, `scripts/deploy/${arquivo}.sh`, { REMEMBER_ME_KEY: segredo });
    conferir(f.resultado);
    assert.equal(f.resultado.stdout, '');
    const output = readFileSync(f.output, 'utf8');
    const script = lerTransporte(f.output);
    assert.match(script, /^bash <<'BIBLIOTECA_BASH_[a-f0-9]{32}'\n/);
    assert.ok(script.includes(readFileSync(join(raiz, `scripts/deploy/${arquivo}.sh`), 'utf8').trimEnd()));
    assert.equal(output.includes(segredo), false);
    conferir(spawnSync(bash, ['-n'], { input: script, encoding: 'utf8', timeout: 10_000 }));
    if (arquivo === 'reter-backups') {
      const backups = join(dirname(f.output), 'backups');
      conferir(executar(script, {
        BACKUP_DIRECTORY: caminhoBash(backups), BACKUP_RETENTION_DAYS: '30', BACKUP_DRY_RUN: 'true',
      }));
      conferir(executar(script, { BACKUP_RETENTION_DAYS: '0' }), 1);
    }
  }
});

// Não invoca Docker real. O wrapper efetivamente enviado por SSH executa o
// script de produção com respostas sintéticas, incluindo falhas na troca.
const dockerSimulado = `
# Respostas controladas: inclusive saída plausível acompanhada de falha do cliente.
resposta_sql() {
  local etapa="$1" padrao="$2" variavel="SQL_$1"
  if [[ \${SQL_FALHA:-} == "$etapa" ]]; then
    printf '%s' "\${!variavel-}"
    printf 'detalhe-sintetico-privado\\n' >&2
    return 75
  fi
  printf '%s\\n' "\${!variavel-$padrao}"
}
# Esperas são instantâneas apenas na fixture; jamais se conecta ao Docker real.
sleep() { :; }
docker() {
  printf '%s\\n' "$*" >> "$CHAMADAS_DOCKER"
  case "$1" in
    login) cat >/dev/null ;;
    network|compose|pull|volume|stop|rename|start|rm|image|container) return 0 ;;
    inspect) printf 'running\\n' ;;
    logs)
      printf 'Started AplicacaoBiblioteca\\n'
      if [[ \${LOG_MODO:-} == extenso ]]; then printf '%100000s\\n' 'fim'; fi
      [[ \${LOG_MODO:-} != falha ]] || return 76 ;;
    run)
      if [[ $* == *verificar-java.sh* ]]; then [[ $CENARIO != java ]] || return 45
      elif [[ $* == *preparar-armazenamento.sh* ]]; then printf '1000:1000 1000\\n'
      elif [[ $* == *'--entrypoint sh'* ]]; then [[ $CENARIO != preflight ]] || return 41
      elif [[ $2 == -d ]]; then [[ $CENARIO != inicializacao ]] || return 42; printf 'novo-container\\n'
      else return 97; fi ;;
    exec)
      if [[ $* == *pg_isready* ]]; then
        [[ \${BANCO_MODO:-} != indisponivel ]] || return 1
        if [[ \${BANCO_MODO:-} == recupera ]]; then
          [[ $(grep -c pg_isready "$CHAMADAS_DOCKER") -ge 3 ]] || return 1
        fi
      elif [[ $* == *to_regclass* ]]; then
        if [[ $CENARIO == legado ]]; then resposta_sql HISTORICO f; else resposta_sql HISTORICO t; fi
      elif [[ $* == *information_schema* ]]; then resposta_sql TABELAS 10
      elif [[ $* == *COALESCE* ]]; then
        if [[ $CENARIO == backup ]]; then resposta_sql VERSAO 15; else resposta_sql VERSAO 16; fi
      elif [[ $* == *pg_dump* ]]; then
        [[ $CENARIO != backup ]] || return 44
        [[ \${DUMP_MODO:-} != vazio ]] || return 0
        printf 'dump-sintetico-nao-restauravel\\n'
      elif [[ $* == *'COUNT(DISTINCT'* ]]; then resposta_sql MIGRACOES 16
      elif [[ $* == *'SELECT type'* ]]; then resposta_sql BASELINE BASELINE
      elif [[ $* == *'id -u'* || $* == *'id -g'* ]]; then printf '1000\\n'
      elif [[ $* == *verificar-java.sh* ]]; then [[ $CENARIO != java-runtime ]] || return 46
      elif [[ $* == *verificar-prontidao.sh* ]]; then [[ $CENARIO != prontidao ]] || return 43
      else printf 'Comando nao simulado: %s\\n' "$*" >&2; return 97; fi ;;
    *) printf 'Comando nao simulado: %s\\n' "$*" >&2; return 97 ;;
  esac
}
export -f docker resposta_sql sleep
`;

function simularDeploy(t, cenario, env = {}) {
  const f = preparar(t, 'scripts/deploy/implantar.sh');
  conferir(f.resultado);
  const pasta = dirname(f.output);
  const chamadas = join(pasta, 'docker-chamadas');
  writeFileSync(chamadas, '');
  // Arquivo temporário evita o limite de comprimento de argumentos no Windows.
  const comandos = join(pasta, 'deploy-simulado.sh');
  writeFileSync(comandos, dockerSimulado + lerTransporte(f.output) + '\n');
  const resultado = executar('source "$1"', {
    CENARIO: cenario, CHAMADAS_DOCKER: caminhoBash(chamadas), INFRA_DIRECTORY: caminhoBash(pasta),
    IMAGE_NAME: 'teste/biblioteca', IMAGE_DIGEST: `sha256:${'a'.repeat(64)}`,
    REMEMBER_ME_KEY: 'chave-sintetica-com-mais-de-trinta-e-dois-caracteres',
    GITHUB_TOKEN: 'token-sintetico', GITHUB_ACTOR: 'teste', DB_USERNAME: 'teste', DB_PASSWORD: 'teste',
    DB_NAME: 'teste', DB_PORT: '5433', APP_PORT: '8080', BIBLIOTECA_SLUG_PADRAO: 'teste',
    FLYWAY_BASELINE_ON_MIGRATE: 'false', EXPECTED_FLYWAY_VERSION: '16', CONTAINER_NAME: 'biblioteca-app',
    ...env,
  }, [caminhoBash(comandos)]);
  return { resultado, chamadas: readFileSync(chamadas, 'utf8'), pasta };
}

test('deploy recusa digest e chave inválidos antes de operar Docker', t => {
  for (const env of [{ IMAGE_DIGEST: 'latest' }, { REMEMBER_ME_KEY: '' }, { REMEMBER_ME_KEY: 'curta' }]) {
    const f = simularDeploy(t, 'normal', env);
    conferir(f.resultado, 1);
    assert.equal(f.chamadas, '');
  }
});

test('preflight, baseline sem autorização e falha de backup preservam aplicação ativa', t => {
  for (const [cenario, status] of [['preflight', 41], ['legado', 1], ['backup', 1], ['java', 45]]) {
    const f = simularDeploy(t, cenario);
    conferir(f.resultado, status);
    assert.doesNotMatch(f.chamadas, /^stop biblioteca-app$/m);
    assert.doesNotMatch(f.chamadas, /^run -d /m);
    if (cenario === 'backup') assert.deepEqual(readdirSync(join(f.pasta, 'backups')), []);
  }
});

test('falhas ao iniciar e validar HTML restauram o contêiner anterior sem recriá-lo', t => {
  for (const [cenario, status] of [['inicializacao', 42], ['prontidao', 43], ['java-runtime', 46]]) {
    const f = simularDeploy(t, cenario);
    conferir(f.resultado, status);
    assert.match(f.chamadas, /^stop biblioteca-app$/m);
    assert.match(f.chamadas, /^rename biblioteca-app-anterior-\S+ biblioteca-app$/m);
    // A recuperação deve ocorrer uma vez no shell principal, nunca também em subshell.
    assert.equal((f.chamadas.match(/^start biblioteca-app$/gm) || []).length, 1);
    assert.equal((f.chamadas.match(/^rm -f biblioteca-app$/gm) || []).length, 1);
    assert.doesNotMatch(f.chamadas, /^image prune/m);
    assert.equal((f.chamadas.match(/^run -d /gm) || []).length, 1);
  }
});

test('deploy saudável mantém restrições e só remove anterior após Flyway e HTML', t => {
  const f = simularDeploy(t, 'normal');
  conferir(f.resultado);
  const novo = f.chamadas.split('\n').find(linha => linha.startsWith('run -d '));
  for (const flag of ['--read-only', '--cap-drop ALL', '--security-opt no-new-privileges=true',
    '--user 1000:1000', '--group-add 1000', 'SESSION_COOKIE_SECURE=true', 'REMEMBER_ME_SECURE_COOKIE=true']) {
    assert.ok(novo.includes(flag), flag);
  }
  const prontidao = f.chamadas.indexOf('exec biblioteca-app sh /usr/local/bin/verificar-prontidao.sh');
  assert.ok(prontidao > f.chamadas.indexOf('COUNT(DISTINCT'));
  assert.ok(prontidao < f.chamadas.indexOf('rm biblioteca-app-anterior-'));
  assert.doesNotMatch(f.chamadas, /^start biblioteca-app$/m);
});

// A troca só pode começar depois de um diagnóstico SQL completo e confiável.
function conferirRecusaAntesDaTroca(f) {
  conferir(f.resultado, 1);
  assert.doesNotMatch(f.chamadas, /^stop biblioteca-app$/m);
  assert.doesNotMatch(f.chamadas, /^run -d /m);
  assert.doesNotMatch(f.chamadas, /pg_dump/);
  assert.doesNotMatch(f.chamadas, /^image prune/m);
  assert.equal((f.resultado.stdout + f.resultado.stderr).includes('detalhe-sintetico-privado'), false);
}

for (const [etapa, plausivel] of [['HISTORICO', 't'], ['TABELAS', '10'], ['VERSAO', '16']]) {
  test(`SQL ${etapa}: falha do cliente bloqueia troca mesmo com saída plausível`, t => {
    conferirRecusaAntesDaTroca(simularDeploy(t, 'normal', { SQL_FALHA: etapa, [`SQL_${etapa}`]: plausivel }));
  });
}

for (const [etapa, invalidos] of [
  ['HISTORICO', ['', 'true', ' t', 't\nf']],
  ['TABELAS', ['', 'dez', '-1', '10\n0', '01', '999999999999999999999999']],
  ['VERSAO', ['', 'erro', '-1', '16\n0', '01', '999999999999999999999999']],
]) {
  test(`SQL ${etapa}: saída vazia ou malformada nunca representa banco válido`, t => {
    for (const valor of invalidos) conferirRecusaAntesDaTroca(simularDeploy(t, 'normal', { [`SQL_${etapa}`]: valor }));
  });
}

test('prontidão do banco esgotada interrompe antes das consultas e da troca', t => {
  const f = simularDeploy(t, 'normal', { BANCO_MODO: 'indisponivel' });
  conferirRecusaAntesDaTroca(f);
  assert.equal((f.chamadas.match(/pg_isready/g) || []).length, 30);
  assert.doesNotMatch(f.chamadas, /\bpsql\b/);
});

test('prontidão transitória permite diagnóstico após o banco responder', t => {
  const f = simularDeploy(t, 'normal', { BANCO_MODO: 'recupera' });
  conferir(f.resultado);
  assert.equal((f.chamadas.match(/pg_isready/g) || []).length, 3);
});

test('versão alvo inválida é recusada antes de operar Docker ou compor SQL', t => {
  for (const valor of ['', '0', '-1', '01', '16;SELECT 1', '999999999999999999999999']) {
    const f = simularDeploy(t, 'normal', { EXPECTED_FLYWAY_VERSION: valor });
    conferirRecusaAntesDaTroca(f);
    assert.equal(f.chamadas, '');
  }
});

test('limites de criação inválidos bloqueiam o deploy antes do Docker', t => {
  for (const alteracao of [
    { BIBLIOTECA_CRIACAO_HABILITADA: 'sim' }, { BIBLIOTECA_CRIACAO_MAX_PENDENTES: '0' },
    { BIBLIOTECA_CRIACAO_BYTES_IMAGENS: '268435457' }, { BIBLIOTECA_CRIACAO_MAX_PENDENTES: '01' },
    { BIBLIOTECA_CRIACAO_DIAS_PENDENTE: '7;echo injetado' },
  ]) {
    const f = simularDeploy(t, 'normal', alteracao);
    conferirRecusaAntesDaTroca(f);
    assert.equal(f.chamadas, '');
  }
});

test('interruptor de criação é propagado sem impedir a subida da aplicação', t => {
  const f = simularDeploy(t, 'normal', { BIBLIOTECA_CRIACAO_HABILITADA: 'false' });
  conferir(f.resultado);
  assert.match(f.chamadas, /run -d .* -e BIBLIOTECA_CRIACAO_HABILITADA /);
});

test('instalação vazia legítima dispensa baseline e dump, sem confundir vazio com erro', t => {
  const f = simularDeploy(t, 'normal', { SQL_HISTORICO: 'f', SQL_TABELAS: '0' });
  conferir(f.resultado);
  assert.doesNotMatch(f.chamadas, /pg_dump|COALESCE|SELECT type/);
  assert.match(f.chamadas, /^run -d .*FLYWAY_BASELINE_ON_MIGRATE=false/m);
});

test('histórico existente com zero tabelas é incoerente e bloqueia a troca', t => {
  conferirRecusaAntesDaTroca(simularDeploy(t, 'normal', { SQL_TABELAS: '0' }));
});

function conferirDumpAntesDaTroca(f) {
  conferir(f.resultado);
  const dump = f.chamadas.indexOf('pg_dump');
  assert.ok(dump >= 0 && dump < f.chamadas.indexOf('stop biblioteca-app'));
  const arquivos = readdirSync(join(f.pasta, 'backups'));
  assert.equal(arquivos.length, 1);
  assert.ok(readFileSync(join(f.pasta, 'backups', arquivos[0]), 'utf8').length > 0);
}

test('upgrade e histórico ainda vazio exigem dump bem-sucedido antes da troca', t => {
  for (const versao of ['0', '15']) conferirDumpAntesDaTroca(simularDeploy(t, 'normal', { SQL_VERSAO: versao }));
});

test('baseline autorizado preserva o dump e confirma BASELINE V1 após iniciar', t => {
  const f = simularDeploy(t, 'legado', { FLYWAY_BASELINE_ON_MIGRATE: 'true' });
  conferirDumpAntesDaTroca(f);
  assert.match(f.chamadas, /SELECT type/);
  assert.match(f.chamadas, /^run -d .*FLYWAY_BASELINE_ON_MIGRATE=true/m);
});

test('dump com sucesso mas sem conteúdo cancela sem parar a aplicação', t => {
  const f = simularDeploy(t, 'normal', { SQL_VERSAO: '15', DUMP_MODO: 'vazio' });
  conferir(f.resultado, 1);
  assert.doesNotMatch(f.chamadas, /^stop biblioteca-app$|^run -d /m);
  assert.deepEqual(readdirSync(join(f.pasta, 'backups')), []);
});

function conferirRollback(f) {
  conferir(f.resultado, 1);
  assert.match(f.chamadas, /^rename biblioteca-app-anterior-\S+ biblioteca-app$/m);
  // A recuperação deve ocorrer uma vez no shell principal, nunca também em subshell.
  assert.equal((f.chamadas.match(/^start biblioteca-app$/gm) || []).length, 1);
  assert.equal((f.chamadas.match(/^rm -f biblioteca-app$/gm) || []).length, 1);
  assert.doesNotMatch(f.chamadas, /^image prune/m);
  assert.equal((f.resultado.stdout + f.resultado.stderr).includes('detalhe-sintetico-privado'), false);
}

test('validação SQL pós-troca exige sucesso do cliente e contagem válida', t => {
  for (const valor of ['', 'erro', '-1', '16\n0', '016', '15', '999999999999999999999999']) {
    conferirRollback(simularDeploy(t, 'normal', { SQL_MIGRACOES: valor }));
  }
  conferirRollback(simularDeploy(t, 'normal', { SQL_FALHA: 'MIGRACOES', SQL_MIGRACOES: '16' }));
});

test('baseline não confirmado ou consulta falha restaura o contêiner anterior', t => {
  for (const valor of ['', 'SQL', 'BASELINE\nSQL']) {
    conferirRollback(simularDeploy(t, 'legado', { FLYWAY_BASELINE_ON_MIGRATE: 'true', SQL_BASELINE: valor }));
  }
  conferirRollback(simularDeploy(t, 'legado', {
    FLYWAY_BASELINE_ON_MIGRATE: 'true', SQL_FALHA: 'BASELINE', SQL_BASELINE: 'BASELINE',
  }));
});

test('consulta automatizada ignora psqlrc, não pede senha e limita esperas SQL', t => {
  const f = simularDeploy(t, 'legado', { FLYWAY_BASELINE_ON_MIGRATE: 'true' });
  conferir(f.resultado);
  const consultas = f.chamadas.split('\n').filter(l => /\bpsql\b/.test(l));
  assert.equal(consultas.length, 4);
  for (const consulta of consultas) {
    assert.match(consulta, /psql -X -w -v ON_ERROR_STOP=1 /);
    assert.match(consulta, /-e PGCONNECT_TIMEOUT=5 /);
    assert.match(consulta, /-e PGOPTIONS=-c statement_timeout=10000 -c lock_timeout=5000 /);
  }
  assert.match(f.chamadas, /pg_isready -t 2 -U /);
});

test('logs extensos não provocam SIGPIPE durante a confirmação de startup', t => {
  conferir(simularDeploy(t, 'normal', { LOG_MODO: 'extenso' }).resultado);
});

test('erro ao obter logs não comprova startup mesmo com marcador na saída', t => {
  const f = simularDeploy(t, 'normal', { LOG_MODO: 'falha' });
  conferirRollback(f);
  assert.doesNotMatch(f.chamadas, /COUNT\(DISTINCT/);
});

test('preparação recusa caminhos fora da lista e ausência de output do runner', t => {
  for (const arquivo of ['../Auth.env', 'Auth.env', 'scripts/deploy/../ci/validar-ref-producao.sh']) {
    conferir(preparar(t, arquivo).resultado, 1);
  }
  conferir(preparar(t, 'scripts/deploy/implantar.sh', { GITHUB_OUTPUT: '' }).resultado, 1);
});

test('scripts de deploy têm LF e sintaxe Bash válida', () => {
  for (const nome of ['implantar', 'diagnosticar-uploads', 'reter-backups']) {
    const codigo = readFileSync(join(raiz, `scripts/deploy/${nome}.sh`), 'utf8');
    assert.equal(codigo.includes('\r'), false);
    assert.equal(codigo.includes('${{'), false);
    conferir(spawnSync(bash, ['-n'], { input: codigo, encoding: 'utf8', timeout: 10_000 }));
  }
});

test('conexões mantêm chave SSH e workflows remotos preservam revisão e trava', () => {
  for (const nome of ['deploy.yml', 'retencao-backups.yml']) {
    const yaml = readFileSync(join(raiz, '.github/workflows', nome), 'utf8');
    assert.match(yaml, /^concurrency:\r?\n/m);
    assert.match(yaml, /biblioteca-producao/);
    assert.match(yaml, /bash scripts\/ci\/validar-ref-producao\.sh/);
    for (const etapa of yaml.split(/^      - name:/m).slice(1)) {
      if (/uses: appleboy\/(?:ssh|scp)-action@/.test(etapa))
        assert.match(etapa, /key: \$\{\{ secrets\.SSH_PRIVATE_KEY \}\}/);
    }
  }
  const deploy = readFileSync(join(raiz, '.github/workflows/deploy.yml'), 'utf8');
  assert.match(deploy, /cancel-in-progress: \$\{\{ github\.event_name == 'pull_request' \}\}/);
  assert.match(deploy, /diagnostico-uploads:\s+if:.*github\.ref == 'refs\/heads\/main'/);
  assert.match(deploy, /promover-imagem:\s+needs: \[build-and-push, deploy\]/);
  const implantacao = readFileSync(join(raiz, 'scripts/deploy/implantar.sh'), 'utf8');
  const gate = implantacao.indexOf('docker exec "$CONTAINER_NAME" sh /usr/local/bin/verificar-prontidao.sh');
  assert.ok(gate > implantacao.indexOf('trap restaurar_aplicacao_anterior ERR'));
  assert.ok(gate < implantacao.lastIndexOf('trap - ERR'));
  for (const [nome, scripts] of [
    ['deploy.yml', ['diagnosticar-uploads', 'implantar']],
    ['retencao-backups.yml', ['reter-backups']],
  ]) {
    const yaml = readFileSync(join(raiz, '.github/workflows', nome), 'utf8');
    for (const script of scripts) assert.ok(yaml.includes(`run: node scripts/ci/preparar-script-remoto.mjs scripts/deploy/${script}.sh`));
    assert.equal((yaml.match(/script: \$\{\{ steps\.comandos-remotos\.outputs\.script \}\}/g) || []).length, scripts.length);
    assert.equal(yaml.includes('script: |'), false);
  }
});

test('cache de produção é somente leitura nos PRs e não substitui scan ou smokes', () => {
  const yaml = readFileSync(join(raiz, '.github/workflows/deploy.yml'), 'utf8');
  const pr = yaml.split('  validar-imagem-pr:')[1].split('  build-and-push:')[0];
  const publicacao = yaml.split('  build-and-push:')[1].split('  diagnostico-uploads:')[0];
  assert.match(pr, /cache-from: type=gha,version=2,scope=biblioteca-producao/);
  assert.equal(pr.includes('cache-to:'), false);
  assert.match(pr, /push: false/);
  assert.equal(pr.includes('secrets.'), false);
  assert.match(publicacao, /cache-to: type=gha,version=2,scope=biblioteca-producao,mode=max,timeout=2m,ignore-error=true/);
  for (const etapa of [pr, publicacao]) {
    assert.match(etapa, /severity: HIGH,CRITICAL/);
    assert.match(etapa, /exit-code: '1'/);
    assert.match(etapa, /testar-runtime-docker\.sh "\$IMAGEM_TESTADA" novo/);
    assert.match(etapa, /testar-runtime-docker\.sh "\$IMAGEM_TESTADA" legado/);
  }
});

test('build, CI e deploy exigem o runtime corrigido sem elevar o bytecode do projeto', () => {
  const dockerfile = readFileSync(join(raiz, 'Dockerfile'), 'utf8');
  for (const tipo of ['jdk', 'jre']) {
    assert.match(dockerfile, new RegExp(`FROM eclipse-temurin:27\\.0\\.1\\.1_4-${tipo}-alpine-3\\.24@sha256:[a-f0-9]{64}`));
  }
  assert.equal((dockerfile.match(/RUN sh \/usr\/local\/bin\/verificar-java\.sh/g) || []).length, 2);
  const workflow = readFileSync(join(raiz, '.github/workflows/deploy.yml'), 'utf8');
  assert.match(workflow, /java-version: "27\.0\.1\.1\+4"/);
  assert.match(workflow, /run: sh scripts\/docker\/verificar-java\.sh/);
  const deploy = readFileSync(join(raiz, 'scripts/deploy/implantar.sh'), 'utf8');
  assert.ok(deploy.indexOf('/usr/local/bin/verificar-java.sh') < deploy.indexOf('docker stop "$CONTAINER_NAME"'));
  assert.match(deploy, /docker exec "\$CONTAINER_NAME" sh \/usr\/local\/bin\/verificar-java\.sh/);
  const smoke = readFileSync(join(raiz, 'scripts/ci/testar-runtime-docker.sh'), 'utf8');
  assert.match(smoke, /docker exec "\$app" sh \/usr\/local\/bin\/verificar-java\.sh/);
  assert.match(readFileSync(join(raiz, 'pom.xml'), 'utf8'), /<java.version>26<\/java.version>/);
});

const smtpValido = {
  SUPORTE_EMAIL_HABILITADO: 'true', SUPORTE_EMAIL_REMETENTE: 'suporte@example.test',
  SUPORTE_EMAIL_DESTINATARIO: 'equipe@example.test', SUPORTE_SMTP_HOST: 'smtp.example.test',
  SUPORTE_SMTP_USERNAME: 'suporte@example.test', SUPORTE_SMTP_PASSWORD: 'canario-smtp-nao-e-senha',
  SUPORTE_SMTP_PORT: '587', SUPORTE_SMTP_AUTH: 'true', SUPORTE_SMTP_STARTTLS: 'true', SUPORTE_SMTP_SSL: 'false',
};

test('SMTP incompleto ou sem TLS cancela o deploy antes de operar Docker e não expõe valores', t => {
  for (const alteracao of [
    { SUPORTE_SMTP_PASSWORD: '' }, { SUPORTE_EMAIL_DESTINATARIO: '' }, { SUPORTE_SMTP_HOST: '' },
    { SUPORTE_EMAIL_REMETENTE: 'invalido\r\ninjetado' }, { SUPORTE_SMTP_PORT: '0' },
    { SUPORTE_SMTP_PORT: '65536' }, { SUPORTE_SMTP_PORT: '587;echo senha' },
    { SUPORTE_SMTP_AUTH: 'false' }, { SUPORTE_SMTP_STARTTLS: 'false' },
    { SUPORTE_SMTP_SSL: 'true' }, { SUPORTE_EMAIL_HABILITADO: 'sim' },
  ]) {
    const f = simularDeploy(t, 'normal', { ...smtpValido, ...alteracao });
    conferir(f.resultado, 1);
    assert.equal(f.chamadas, '');
    assert.equal((f.resultado.stdout + f.resultado.stderr).includes(smtpValido.SUPORTE_SMTP_PASSWORD), false);
  }
});

test('SMTP STARTTLS ou TLS implícito chega ao Docker por nomes de env, sem senha nos argumentos', t => {
  for (const alteracao of [{}, { SUPORTE_SMTP_PORT: '465', SUPORTE_SMTP_STARTTLS: 'false', SUPORTE_SMTP_SSL: 'true' }]) {
    const f = simularDeploy(t, 'normal', { ...smtpValido, ...alteracao });
    conferir(f.resultado);
    const novo = f.chamadas.split('\n').find(linha => linha.startsWith('run -d '));
    for (const campo of Object.keys(smtpValido)) assert.ok(novo.includes('-e ' + campo), campo);
    assert.equal(f.chamadas.includes(smtpValido.SUPORTE_SMTP_PASSWORD), false);
    assert.equal((f.resultado.stdout + f.resultado.stderr).includes(smtpValido.SUPORTE_SMTP_PASSWORD), false);
  }
});

test('workflow transmite todo o contrato SMTP somente na etapa de deploy', () => {
  const yaml = readFileSync(join(raiz, '.github/workflows/deploy.yml'), 'utf8');
  const remoto = yaml.split('      - name: Deploy via SSH')[1].split('\n  promover-imagem:')[0];
  const envs = remoto.match(/^\s+envs: (.+)$/m)[1].split(',');
  for (const campo of Object.keys(smtpValido)) {
    assert.ok(envs.includes(campo), campo);
    assert.match(remoto, new RegExp('^\\s+' + campo + ':', 'm'));
  }
  for (const campo of ['SUPORTE_SMTP_PASSWORD', 'SUPORTE_SMTP_USERNAME', 'SUPORTE_EMAIL_REMETENTE', 'SUPORTE_EMAIL_DESTINATARIO'])
    assert.ok(remoto.includes('secrets.' + campo), campo);
  assert.ok(remoto.includes("vars.SUPORTE_EMAIL_HABILITADO"));
});

test('limite de logs do banco é opt-in e preserva o volume e deploy existentes', () => {
  const compose = readFileSync(join(raiz, 'docker-compose-db.yml'), 'utf8');
  const opcional = readFileSync(join(raiz, 'docker-compose-db-logs.yml'), 'utf8');
  assert.doesNotMatch(compose, /logging:/);
  assert.doesNotMatch(readFileSync(join(raiz, 'scripts/deploy/implantar.sh'), 'utf8'), /docker-compose-db-logs/);
  assert.match(opcional, /logging:\s*\n\s+driver: local\s*\n\s+options:\s*\n\s+max-size: "10m"\s*\n\s+max-file: "3"/);
  assert.match(compose, /biblioteca_pgdata:\/var\/lib\/postgresql\/data/);
  assert.match(compose, /name: biblioteca_pgdata/);
});
test('falha no pré-carregamento Maven bloqueia a camada em vez de ser ignorada', t => {
  const dockerfile = readFileSync(join(raiz, 'Dockerfile'), 'utf8');
  const comando = dockerfile.match(/^RUN (chmod \+x mvnw && [^\n]*dependency:go-offline[^\n]*)$/m)?.[1];
  assert.ok(comando, 'O pré-carregamento deve ser uma etapa explícita, antes das fontes.');
  const f = fixture(t);
  const diretorio = dirname(f.backups);
  writeFileSync(join(diretorio, 'mvnw'), '#!/bin/sh\nexit 75\n');
  conferir(spawnSync(bash, ['-c', comando], {
    cwd: diretorio, env: ambiente, encoding: 'utf8', timeout: 10_000,
  }), 75);
});

test('imagem usa somente fontes produtivas e npm sem scripts, mantendo testes e auditoria no CI', () => {
  const dockerfile = readFileSync(join(raiz, 'Dockerfile'), 'utf8');
  assert.match(dockerfile, /^COPY src\/main \.\/src\/main$/m);
  assert.doesNotMatch(dockerfile, /^COPY src(?:\/test)?\s/m);
  assert.match(dockerfile, /RUN npm ci --ignore-scripts --no-audit --no-fund/);
  const ignore = readFileSync(join(raiz, '.dockerignore'), 'utf8');
  for (const caminho of ['src/test', 'docs', 'early-view', 'Auth.env', 'uploads', 'logs', 'backups']) {
    assert.ok(ignore.split(/\r?\n/).includes(caminho), caminho);
  }
  const yaml = readFileSync(join(raiz, '.github/workflows/deploy.yml'), 'utf8');
  const testes = yaml.split('  testes:')[1].split('  validar-imagem-pr:')[0];
  assert.match(testes, /run: npm ci --ignore-scripts --no-audit --no-fund/);
  assert.match(testes, /run: npm audit --audit-level=high/);
  assert.match(testes, /run: npm run test:js/);
  assert.match(testes, /run: \.\/mvnw --batch-mode verify/);
  assert.doesNotMatch(testes, /maven\.test\.skip|DskipTests/);
  assert.match(testes, /TEST_POSTGRES_REQUIRED: "true"/);
  assert.match(yaml, /DOCKER_BUILD_RECORD_UPLOAD: "false"/);
});
