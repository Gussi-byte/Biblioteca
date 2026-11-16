#!/usr/bin/env bash
# A fingerprint deve vir da equipe de infraestrutura, por canal confiável.
set -Eeuo pipefail

if [[ ! ${SERVER_FINGERPRINT:-} =~ ^SHA256:[A-Za-z0-9+/]{43}=?$ ]]; then
  echo 'Configure SERVER_FINGERPRINT com a fingerprint SHA256 confirmada do servidor; conexão bloqueada.' >&2
  exit 1
fi
echo 'Fingerprint SSH configurada; a conexão deverá conferir a identidade do servidor.'
