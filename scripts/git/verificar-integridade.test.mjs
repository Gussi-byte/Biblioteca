import assert from 'node:assert/strict';
import test from 'node:test';
import { copyFileSync, mkdirSync, mkdtempSync, rmSync, writeFileSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { join } from 'node:path';
import { fileURLToPath } from 'node:url';
import { spawnSync } from 'node:child_process';

const fonte = fileURLToPath(new URL('./verificar-integridade.ps1', import.meta.url));
const shell = process.platform === 'win32' ? 'powershell.exe' : 'pwsh';
const segredoSintetico = 'canario-integridade-nao-e-credencial';

// Usa um Git descartável: a barreira deve inspecionar o índice e a árvore sem expor valores.
test('barreira bloqueia senhas literais de banco e preserva configurações externas', t => {
  const raiz = mkdtempSync(join(tmpdir(), 'biblioteca-credenciais-'));
  t.after(() => rmSync(raiz, { recursive: true, force: true }));
  const git = args => {
    const resultado = spawnSync('git', args, { cwd: raiz, encoding: 'utf8' });
    assert.ifError(resultado.error);
    assert.equal(resultado.status, 0, 'Falha ao preparar o repositório sintético.');
  };
  mkdirSync(join(raiz, 'scripts', 'git'), { recursive: true });
  copyFileSync(fonte, join(raiz, 'scripts', 'git', 'verificar-integridade.ps1'));
  writeFileSync(join(raiz, 'scripts', 'git', 'classpath-upload-allowlist.sha256'), '# Sem uploads sintéticos.\n');
  git(['init', '--quiet']);
  git(['config', 'core.autocrlf', 'false']);
  git(['-c', 'user.name=Teste', '-c', 'user.email=teste@example.test',
    '-c', 'commit.gpgsign=false', '-c', 'core.hooksPath=' + join(raiz, '.git', 'hooks'),
    'commit', '--allow-empty', '--no-verify', '-m', 'Base sintética']);
  const executar = (modo, bloqueado) => {
    const resultado = spawnSync(shell, ['-NoProfile', '-ExecutionPolicy', 'Bypass', '-File',
      join(raiz, 'scripts', 'git', 'verificar-integridade.ps1'), '-Mode', modo],
    { cwd: raiz, encoding: 'utf8', timeout: 30_000 });
    assert.ifError(resultado.error);
    assert.equal(resultado.status, bloqueado ? 1 : 0, 'Resultado inesperado da barreira: ' + modo);
    const saida = resultado.stdout + resultado.stderr;
    assert.equal(saida.includes(segredoSintetico), false, 'A barreira não deve imprimir credenciais.');
    if (bloqueado) assert.match(saida, /credencial literal/);
  };
  const casos = [
    ['spring.datasource.password=' + segredoSintetico, true],
    ['spring.datasource.password="' + segredoSintetico + '"', true],
    ["spring.datasource.password='" + segredoSintetico + "'", true],
    ['DB_PASSWORD=' + segredoSintetico, true],
    ['SUPORTE_SMTP_PASSWORD=' + segredoSintetico, true],
    ['spring.mail.password=' + segredoSintetico, true],
    ['spring.mail.password=${SUPORTE_SMTP_PASSWORD:}', false],
    ['GOOGLE_CLIENT_SECRET=' + segredoSintetico, true],
    ['spring.datasource.password=${DB_PASSWORD}', false],
    ['spring.datasource.password="${DB_PASSWORD}"', false],
    ['spring.datasource.password=', false],
  ];
  for (const [conteudo, bloqueado] of casos) {
    writeFileSync(join(raiz, 'application.properties'), conteudo + '\n');
    git(['add', '--', 'application.properties']);
    executar('Staged', bloqueado);
    executar('Repository', bloqueado);
  }
  // Corrigir só a cópia de trabalho não pode liberar uma senha que continua staged.
  writeFileSync(join(raiz, 'application.properties'), 'spring.datasource.password=' + segredoSintetico + '\n');
  git(['add', '--', 'application.properties']);
  writeFileSync(join(raiz, 'application.properties'), 'spring.datasource.password=${DB_PASSWORD}\n');
  executar('Staged', true);
  executar('Repository', false);
});
