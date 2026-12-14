import assert from 'node:assert/strict';
import test from 'node:test';
import { copyFileSync, mkdirSync, mkdtempSync, rmSync, writeFileSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { join } from 'node:path';
import { fileURLToPath } from 'node:url';
import { spawnSync } from 'node:child_process';
import { createHash } from 'node:crypto';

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

// Generics/literais Java não são corrupção; SVG real e JavaScript continuam bloqueados.
test('barreira distingue generics e literais Java de SVG e JavaScript', t => {
  const raiz = mkdtempSync(join(tmpdir(), 'biblioteca-conteudo-java-'));
  t.after(() => {
    assert.equal(join(tmpdir(), raiz.split(/[\\/]/).at(-1)), raiz);
    rmSync(raiz, { recursive: true, force: true });
  });
  const git = args => {
    const resultado = spawnSync('git', args, { cwd: raiz, encoding: 'utf8' });
    assert.ifError(resultado.error);
    assert.equal(resultado.status, 0, 'Falha no Git descartável.');
  };
  mkdirSync(join(raiz, 'scripts', 'git'), { recursive: true });
  copyFileSync(fonte, join(raiz, 'scripts', 'git', 'verificar-integridade.ps1'));
  writeFileSync(join(raiz, 'scripts', 'git', 'classpath-upload-allowlist.sha256'), '# Sem uploads sintéticos.\n');
  mkdirSync(join(raiz, 'src', 'main', 'java', 'exemplo'), { recursive: true });
  git(['init', '--quiet']);
  git(['config', 'core.autocrlf', 'false']);
  git(['-c', 'user.name=Teste', '-c', 'user.email=teste@example.test',
    '-c', 'commit.gpgsign=false', '-c', 'core.hooksPath=' + join(raiz, '.git', 'hooks'),
    'commit', '--allow-empty', '--no-verify', '-m', 'Base sintética']);
  const compilacao = mkdtempSync(join(tmpdir(), 'biblioteca-javac-barreira-'));
  t.after(() => {
    assert.equal(join(tmpdir(), compilacao.split(/[\\/]/).at(-1)), compilacao);
    rmSync(compilacao, { recursive: true, force: true });
  });
  const arquivo = 'src/main/java/exemplo/Tipos.java';
  const casos = [
    ['List e Stream', 'class Tipos { java.util.List<java.nio.file.Path> lista; java.util.stream.Stream<java.nio.file.Path> stream; }', false],
    ['Path simples e aninhado', 'import java.nio.file.Path; import java.util.*; class Tipos { List<Path> lista; Map<String, List<Path>> mapa; }', false],
    ['muitos generics', 'import java.nio.file.Path; import java.util.List; class Tipos {\n' + Array.from({ length: 300 }, (_, i) => 'List<Path> caminho' + i + ';').join('\n') + '\n}', false],
    ['limites de tipo', 'class Tipos<Path> { <Path extends Comparable<Path>> Path identidade(Path valor) { return valor; } }', false],
    ['comentários', 'class Tipos { /* <SVG><path d="teste"/></SVG> */\n// <svg viewBox="teste">\n}', false],
    ['string e escape', 'class Tipos { String svg = "<svg><path d=\\"teste\\"/></svg>"; char aspas = \'"\'; }', false],
    ['text block', 'class Tipos { String svg = """\n<SVG><path d="teste"/></SVG>\n"""; }', false],
    ['SVG com atributos', '<svg viewBox="0 0 10 10"><path d="M0 0"/></svg>', true],
    ['SVG maiúsculo', '<SVG VIEWBOX="0 0 10 10"><PATH D="M0 0"/></SVG>', true],
    ['SVG sem atributos', '<svg>\n</svg>', true],
    ['path autocontido', '<path/>', true],
    ['SVG com namespace', '<svg:svg viewBox="0 0 1 1"><svg:path d="M0 0"/></svg:svg>', true],
    ['path sem atributos', '<path></path>', true],
    ['JavaScript', 'const conteudo = 1;', true],
    ['function JavaScript', 'function indevida() {}', true],
    ['bundle JavaScript', 'webpackBootstrap', true],
    ['source map', '//# sourceMappingURL=indevido.js', true],
  ];
  const executar = (modo, bloqueado, nome) => {
    const resultado = spawnSync(shell, ['-NoProfile', '-ExecutionPolicy', 'Bypass', '-File',
      join(raiz, 'scripts', 'git', 'verificar-integridade.ps1'), '-Mode', modo],
    { cwd: raiz, encoding: 'utf8', timeout: 30_000 });
    assert.ifError(resultado.error);
    assert.equal(resultado.status, bloqueado ? 1 : 0, nome + '/' + modo + ': ' + resultado.stdout + resultado.stderr);
    if (bloqueado) assert.match(resultado.stdout + resultado.stderr, /Java em src\/main\/java\/exemplo\/Tipos.java/);
  };
  for (const [nome, conteudo, bloqueado] of casos) {
    writeFileSync(join(raiz, arquivo), conteudo + '\n');
    if (!bloqueado) {
      const compilado = spawnSync('javac', ['--release', '26', '-d', compilacao, join(raiz, arquivo)],
        { encoding: 'utf8', timeout: 30_000 });
      assert.ifError(compilado.error);
      assert.equal(compilado.status, 0, nome + ': fixture deve ser Java válido. ' + compilado.stderr);
    }
    git(['add', '--', arquivo]);
    executar('Staged', bloqueado, nome);
    executar('Repository', bloqueado, nome);
  }
  // O índice indevido não fica seguro só porque o arquivo de trabalho foi corrigido.
  writeFileSync(join(raiz, arquivo), '<svg/>\n');
  git(['add', '--', arquivo]);
  writeFileSync(join(raiz, arquivo), 'import java.nio.file.Path; class Tipos { java.util.List<Path> lista; }\n');
  executar('Staged', true, 'índice preservado');
  executar('Repository', false, 'cópia corrigida');
});

// Captura real por pipe com console em CP850: o protocolo Git continua UTF-8/NUL.
for (const shellCaminhos of (process.platform === 'win32' ? ['powershell.exe', 'pwsh'] : ['pwsh'])) {
  const disponibilidade = spawnSync(shellCaminhos, ['-NoProfile', '-Command', '$PSVersionTable.PSVersion.ToString()'],
    { encoding: 'utf8', windowsHide: true, timeout: 30_000 });
  test('barreira mantém caminhos UTF-8 e hashes sob captura Node: ' + shellCaminhos,
    { skip: disponibilidade.error?.code === 'ENOENT' ? 'Shell não instalado: ' + shellCaminhos : false }, async t => {
      assert.ifError(disponibilidade.error);
      assert.equal(disponibilidade.status, 0);
      const temporario = mkdtempSync(join(tmpdir(), 'biblioteca-caminhos-'));
      const raiz = join(temporario, 'Pórtico edição [teste]');
      mkdirSync(raiz);
      t.after(() => {
        assert.equal(join(tmpdir(), temporario.split(/[\\/]/).at(-1)), temporario);
        rmSync(temporario, { recursive: true, force: true });
      });
      const git = args => {
        const resultado = spawnSync('git', args, { cwd: raiz, encoding: 'utf8', windowsHide: true });
        assert.ifError(resultado.error);
        assert.equal(resultado.status, 0, 'Git sintético: ' + resultado.stderr);
      };
      mkdirSync(join(raiz, 'scripts', 'git'), { recursive: true });
      const barreira = join(raiz, 'scripts', 'git', 'verificar-integridade.ps1');
      copyFileSync(fonte, barreira);
      const caminho = 'src/main/resources/static/uploads/Memórias de João [edição].png';
      const permitidos = Buffer.from([137, 80, 78, 71, 13, 10, 26, 10, 0, 1, 2, 3]);
      const adulterados = Buffer.from(permitidos);
      adulterados[adulterados.length - 1] = 4; // Mesmo tamanho, hash diferente.
      const hash = createHash('sha256').update(permitidos).digest('hex');
      writeFileSync(join(raiz, 'scripts', 'git', 'classpath-upload-allowlist.sha256'), hash + '  ' + caminho + '\n');
      mkdirSync(join(raiz, 'src', 'main', 'resources', 'static', 'uploads'), { recursive: true });
      writeFileSync(join(raiz, caminho), permitidos);
      writeFileSync(join(raiz, 'Condições [leitura].md'), '# Apresentação válida\n');
      git(['init', '--quiet']);
      git(['config', 'core.autocrlf', 'false']);
      git(['-c', 'user.name=Teste', '-c', 'user.email=teste@example.test',
        '-c', 'commit.gpgsign=false', '-c', 'core.hooksPath=' + join(raiz, '.git', 'hooks'),
        'commit', '--allow-empty', '--no-verify', '-m', 'Base sintética']);
      git(['add', '--', caminho, 'Condições [leitura].md']);
      const executar = (modo, bloqueado, motivo) => {
        const literal = valor => "'" + valor.replaceAll("'", "''") + "'";
        const comando = 'Set-Location -LiteralPath ' + literal(raiz) + '; ' +
          '[Console]::OutputEncoding = [System.Text.Encoding]::GetEncoding(850); ' +
          '$OutputEncoding = [Console]::OutputEncoding; & ' + literal(barreira) + ' -Mode ' + modo;
        const resultado = spawnSync(shellCaminhos, ['-NoProfile', '-ExecutionPolicy', 'Bypass',
          '-EncodedCommand', Buffer.from(comando, 'utf16le').toString('base64')],
        { cwd: raiz, encoding: 'utf8', windowsHide: true, timeout: 30_000 });
        assert.ifError(resultado.error);
        const saida = resultado.stdout + resultado.stderr;
        assert.equal(resultado.status, bloqueado ? 1 : 0, modo + ': ' + saida);
        assert.match(saida, bloqueado ? /BARREIRA DE INTEGRIDADE: BLOQUEADO/ : /BARREIRA DE INTEGRIDADE: APROVADO/);
        if (!bloqueado) {
          const quantidade = modo === 'Staged' ? 2 : 4;
          assert.ok(saida.includes('(' + modo + ', ' + quantidade + ' arquivos verificados)'),
            'A contagem deve excluir o delimitador NUL final.');
        }
        if (motivo) assert.match(saida, motivo);
      };
      await t.test('nome acentuado, espaços e colchetes aprovados nos dois modos', () => {
        executar('Repository', false);
        executar('Staged', false);
      });
      await t.test('worktree adulterada não altera a leitura do índice', () => {
        writeFileSync(join(raiz, caminho), adulterados);
        executar('Repository', true, /Upload legado alterado/);
        executar('Staged', false);
      });
      await t.test('índice adulterado não é liberado pela correção da worktree', () => {
        git(['add', '--', caminho]);
        writeFileSync(join(raiz, caminho), permitidos);
        executar('Repository', false);
        executar('Staged', true, /Upload legado alterado/);
        git(['add', '--', caminho]);
      });
      await t.test('UTF-8 inválido em texto acentuado continua bloqueado', () => {
        const texto = 'Condições [leitura].md';
        writeFileSync(join(raiz, texto), Buffer.from([255, 10]));
        executar('Repository', true, /UTF-8 inv/);
        executar('Staged', false);
        git(['add', '--', texto]);
        writeFileSync(join(raiz, texto), '# Apresentação válida\n');
        executar('Repository', false);
        executar('Staged', true, /UTF-8 inv/);
        git(['add', '--', texto]);
      });
      await t.test('upload novo com nome acentuado permanece proibido', () => {
        const novo = 'src/main/resources/static/uploads/Não permitido [novo].png';
        writeFileSync(join(raiz, novo), permitidos);
        executar('Repository', true, /Arquivo proibido no Git/);
        executar('Staged', false);
        git(['add', '--', novo]);
        executar('Staged', true, /Arquivo proibido no Git/);
      });
    });
}
