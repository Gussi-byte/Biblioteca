#!/bin/sh
# Executado em contêiner descartável: uploads somente leitura, diário gravável.
# Somente a saída UID:GID vai para stdout, para uso em docker run --user.
set -eu

test -d /app/uploads
test -d /app/logs
identidade=$(stat -c '%u:%g' /app/uploads)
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
printf '%s\n' "$identidade"
