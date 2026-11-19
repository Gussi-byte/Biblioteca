import { readFileSync, appendFileSync } from 'node:fs';
import { randomUUID } from 'node:crypto';
import { fileURLToPath } from 'node:url';

// A ação SSH fixada aceita texto, não script_path. Enviar o checkout sem
// copiar scripts ao servidor nem interpolar secrets dentro do código Bash.
const permitidos = new Set([
  'scripts/deploy/implantar.sh',
  'scripts/deploy/diagnosticar-uploads.sh',
  'scripts/deploy/reter-backups.sh',
]);
const [arquivo, ...extras] = process.argv.slice(2);
if (!permitidos.has(arquivo) || extras.length || !process.env.GITHUB_OUTPUT) {
  throw new Error('Informe um script remoto permitido e GITHUB_OUTPUT.');
}
const origem = new URL(`../../${arquivo}`, import.meta.url);
const codigo = readFileSync(fileURLToPath(origem), 'utf8');
if (!codigo.startsWith('#!/usr/bin/env bash\n') || codigo.includes('\r') || codigo.includes('${{')) {
  throw new Error('O script remoto exige Bash, LF e configurações por ambiente.');
}
// Heredoc literal: expansão acontece somente no Bash remoto. Delimitadores
// distintos e ausentes do conteúdo protegem também o arquivo de outputs.
const marcador = prefixo => {
  let valor;
  do { valor = `${prefixo}_${randomUUID().replaceAll('-', '')}`; }
  while (codigo.includes(valor));
  return valor;
};
const shell = marcador('BIBLIOTECA_BASH');
const output = marcador('BIBLIOTECA_OUTPUT');
const script = `bash <<'${shell}'\n${codigo.trimEnd()}\n${shell}\n`;
appendFileSync(process.env.GITHUB_OUTPUT, `script<<${output}\n${script}${output}\n`, 'utf8');
