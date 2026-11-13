#!/bin/sh
# Executado em contêiner descartável: uploads somente leitura, diário gravável.
# Saída: UID:GID do runtime e GID suplementar de uploads, separados por espaço.
set -eu

test -d /app/uploads
test -d /app/logs
identidade=${1:-$(stat -c '%u:%g' /app/uploads)}
if ! printf '%s' "$identidade" | grep -Eq '^[0-9]+:[0-9]+$'; then
  echo 'Identidade numérica do runtime inválida.' >&2
  exit 1
fi
grupo_uploads=$(stat -c '%g' /app/uploads)
identidade_logs=$(stat -c '%u:%g' /app/logs)

if [ "$identidade_logs" != "$identidade" ]; then
  # Nunca migrar silenciosamente um diário existente para outro proprietário.
  conteudo=$(find /app/logs -mindepth 1 -maxdepth 1 -print -quit)
  if [ -n "$conteudo" ]; then
    echo 'O diário existente pertence a outro UID/GID; verificar no servidor antes do deploy.' >&2
    exit 1
  fi
  # Não é recursivo e não acessa uploads: somente a raiz do volume vazio.
  chown "$identidade" /app/logs
fi
chmod 700 /app/logs
printf '%s %s\n' "$identidade" "$grupo_uploads"
