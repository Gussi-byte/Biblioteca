import { readFileSync } from 'node:fs';
import { homedir } from 'node:os';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import { spawnSync } from 'node:child_process';

const versao = '1.0.5';
const raiz = fileURLToPath(new URL('../../', import.meta.url));
const codexHome = process.env.CODEX_HOME || path.join(homedir(), '.codex');
const pacote = path.join(codexHome, 'tools', 'modern-web-guidance', 'node_modules', 'modern-web-guidance');
const argumentos = process.argv.slice(2);
const comandos = new Set(['search', 'retrieve', 'list', 'legacy-scan', '--version', '--help']);

if (!comandos.has(argumentos[0])) {
  console.error('Use search, retrieve, list, legacy-scan, --version ou --help. Atualizações são feitas separadamente.');
  process.exit(1);
}

let manifesto;
try {
  manifesto = JSON.parse(readFileSync(path.join(pacote, 'package.json'), 'utf8'));
} catch {
  console.error('Modern Web Guidance não encontrado no ambiente do Codex. Consulte docs/desenvolvedor/frontend.md.');
  process.exit(1);
}
if (manifesto.name !== 'modern-web-guidance' || manifesto.version !== versao) {
  console.error('Versão do Modern Web Guidance diferente da versão revisada: ' + versao + '.');
  process.exit(1);
}

const resultado = spawnSync(process.execPath, [path.join(pacote, 'skills', 'modern-web-guidance', 'modern-web.mjs'),
  ...argumentos, '--telemetry=false'], {
  cwd: raiz,
  env: { ...process.env, DISABLE_TELEMETRY: '1' },
  stdio: 'inherit',
  windowsHide: true,
});
if (resultado.error) {
  console.error('Não foi possível iniciar o Modern Web Guidance.');
  process.exit(1);
}
process.exit(resultado.status ?? 1);
