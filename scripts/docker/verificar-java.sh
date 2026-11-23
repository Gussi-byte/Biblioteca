#!/bin/sh
# Build e runtime devem usar o build Temurin corrigido para CVE-2026-114938.
set -eu

propriedades=$(java -XshowSettings:properties -version 2>&1) || {
  echo 'Não foi possível consultar a JVM.' >&2
  exit 1
}
versao=$(printf '%s\n' "$propriedades" | sed -n 's/^[[:space:]]*java.runtime.version = //p')
if [ "$versao" != '27.0.1.1+4' ]; then
  printf 'JVM recusada: esperado Temurin 27.0.1.1+4; encontrado %s.\n' "${versao:-desconhecido}" >&2
  exit 1
fi
printf 'Runtime Java confirmado: %s.\n' "$versao"
