#!/usr/bin/env bash
# Bloqueia ref não integrada e reexecução obsoleta antes de publicar/conectar.
set -Eeuo pipefail

if [[ ${GITHUB_REF:-} != refs/heads/main || ! ${GITHUB_SHA:-} =~ ^[a-f0-9]{40}$ ]]; then
  echo 'Operação de produção exige a branch main e um SHA válido.' >&2
  exit 1
fi
if [[ ! ${GITHUB_REPOSITORY:-} =~ ^[A-Za-z0-9][A-Za-z0-9-]*/[A-Za-z0-9_.-]+$ ]]; then
  echo 'Repositório ausente ou inválido.' >&2
  exit 1
fi

atual=$(gh api --method GET "repos/$GITHUB_REPOSITORY/git/ref/heads/main" --jq '.object.sha')
if [[ $atual != "$GITHUB_SHA" ]]; then
  echo 'A revisão foi substituída em main; operação cancelada antes de acessar o servidor.' >&2
  exit 1
fi
echo 'Revisão atual de main confirmada.'
