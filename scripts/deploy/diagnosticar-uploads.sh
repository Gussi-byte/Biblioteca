#!/usr/bin/env bash
set -eu
raiz="${UPLOAD_DIRECTORY:?Diretorio de uploads obrigatorio}"
test -d "$raiz"
test ! -L "$raiz"
echo "Raiz de uploads (UID:GID:modo):"
stat -c '%u:%g:%a' "$raiz"
echo "Diretórios por UID:GID:modo (até quatro níveis, sem caminhos):"
find "$raiz" -xdev -maxdepth 4 -type d -exec stat -c '%u:%g:%a' '{}' + | sort | uniq -c
echo "Arquivos por UID:GID:modo (até quatro níveis, sem nomes/conteúdo):"
find "$raiz" -xdev -maxdepth 4 -type f -exec stat -c '%u:%g:%a' '{}' + | sort | uniq -c
echo "UID do contêiner atual:"
docker exec biblioteca-app id -u
echo "GID do contêiner atual:"
docker exec biblioteca-app id -g
