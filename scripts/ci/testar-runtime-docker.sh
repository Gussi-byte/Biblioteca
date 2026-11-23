#!/usr/bin/env bash
# Smoke de runtime no runner Linux: não acessa banco, uploads ou secrets reais.
set -Eeuo pipefail

imagem=${1:?Informe a imagem Docker a testar}
modo=${2:-novo}
case "$modo" in novo|legado) ;; *) echo 'Modo de armazenamento inválido.'; exit 1 ;; esac
prefixo="biblioteca-smoke-${GITHUB_RUN_ID:-local}-${GITHUB_RUN_ATTEMPT:-1}-$$"
rede="$prefixo-rede"
banco="$prefixo-db"
app="$prefixo-app"
uploads="$prefixo-uploads"
logs="$prefixo-logs"
rede_criada=false
volume_criado=false
logs_criados=false

limpar() {
  resultado=$?
  trap - EXIT
  if [ "$resultado" -ne 0 ]; then
    docker logs --tail 100 "$app" 2>/dev/null || true
  fi
  docker rm -f "$app" "$banco" >/dev/null 2>&1 || true
  if [ "$volume_criado" = true ]; then docker volume rm "$uploads" >/dev/null || true; fi
  if [ "$logs_criados" = true ]; then docker volume rm "$logs" >/dev/null || true; fi
  if [ "$rede_criada" = true ]; then docker network rm "$rede" >/dev/null || true; fi
  exit "$resultado"
}
trap limpar EXIT

# PRs usam a imagem recém-construída no runner; publicação usa o digest do GHCR.
if ! docker image inspect "$imagem" >/dev/null 2>&1; then
  docker pull "$imagem"
fi
docker run --rm --network none --read-only --cap-drop ALL \
  --security-opt no-new-privileges=true --entrypoint sh "$imagem" \
  /usr/local/bin/verificar-java.sh
docker network create "$rede" >/dev/null
rede_criada=true
docker volume create "$uploads" >/dev/null
volume_criado=true
docker volume create "$logs" >/dev/null
logs_criados=true

preparar_armazenamento() {
  docker run --rm --network none --read-only --user 0:0 \
    --cap-drop ALL --cap-add CHOWN --cap-add FOWNER --cap-add DAC_READ_SEARCH \
    --security-opt no-new-privileges=true --pids-limit 32 \
    --mount "type=volume,src=$uploads,dst=/app/uploads,readonly" \
    --mount "type=volume,src=$logs,dst=/app/logs,volume-nocopy" --entrypoint sh "$imagem" \
    /usr/local/bin/preparar-armazenamento.sh "${1:-}"
}

# Volumes novos pertencentes a root continuam compatíveis.
[ "$(preparar_armazenamento)" = '0:0 0' ]

# Reproduz o bind mount legado de outro UID e um diário incompatível não vazio.
# Apenas volumes sintéticos desta execução recebem ajustes de proprietário.
docker run --rm --network none --read-only --user 0:0 \
  --cap-drop ALL --cap-add CHOWN --cap-add FOWNER \
  --security-opt no-new-privileges=true \
  -v "$uploads:/app/uploads" \
  --mount "type=volume,src=$logs,dst=/app/logs,volume-nocopy" \
  --entrypoint sh "$imagem" -ec '
    printf preservado > /app/uploads/.smoke-existente
    chmod 600 /app/uploads/.smoke-existente
    chown 10001:10001 /app/uploads/.smoke-existente /app/uploads
    chmod 700 /app/uploads
    printf preservado > /app/logs/.smoke-preexistente
  '
echo 'Teste negativo: o diário não vazio de outro proprietário deve ser recusado.'
if preparar_armazenamento; then
  echo 'Preparação aceitou diário não vazio de outro proprietário.'
  exit 1
fi
docker run --rm --network none --read-only --cap-drop ALL \
  --mount "type=volume,src=$logs,dst=/app/logs,volume-nocopy" --entrypoint sh "$imagem" -ec '
    test "$(cat /app/logs/.smoke-preexistente)" = preservado
    test "$(stat -c "%u:%g" /app/logs)" = 0:0
    rm /app/logs/.smoke-preexistente
  '
echo 'Teste negativo: root sem capabilities não deve escrever nos uploads de UID 10001.'
if docker run --rm --network none --read-only --cap-drop ALL \
  -v "$uploads:/app/uploads" --entrypoint sh "$imagem" \
  -ec 'prova=$(mktemp /app/uploads/.smoke-root-XXXXXX); rm -f "$prova"'; then
  echo 'O cenário sintético não reproduziu a recusa de escrita para root sem capabilities.'
  exit 1
fi
[ "$(preparar_armazenamento)" = '10001:10001 10001' ]
preferencia_runtime=""
if [ "$modo" = legado ]; then
  # Reproduz o servidor: raiz 775 de outro UID, subpastas/arquivos de root.
  docker run --rm --network none --read-only --user 0:0 --group-add 10001 \
    --cap-drop ALL --cap-add CHOWN --cap-add FOWNER \
    --security-opt no-new-privileges=true -v "$uploads:/app/uploads" \
    --entrypoint sh "$imagem" -ec '
      chmod 775 /app/uploads
      chown 0:0 /app/uploads/.smoke-existente
      chmod 644 /app/uploads/.smoke-existente
      mkdir /app/uploads/.smoke-legado
      chmod 755 /app/uploads/.smoke-legado
    '
  preferencia_runtime=0:0
fi
armazenamento_runtime=$(preparar_armazenamento "$preferencia_runtime")
read -r identidade_runtime grupo_uploads <<< "$armazenamento_runtime"
[ "$grupo_uploads" = 10001 ]
docker run -d --name "$banco" --network "$rede" \
  -e POSTGRES_DB=biblioteca_smoke -e POSTGRES_USER=biblioteca_smoke \
  -e POSTGRES_PASSWORD=senha-sintetica-do-runner postgres:16-alpine >/dev/null

pronto=false
for tentativa in {1..30}; do
  if docker exec "$banco" pg_isready -U biblioteca_smoke -d biblioteca_smoke >/dev/null 2>&1; then
    pronto=true
    break
  fi
  sleep 2
done
[ "$pronto" = true ] || { echo "Banco isolado não inicializou."; exit 1; }

docker run -d --name "$app" --network "$rede" \
  --user "$identidade_runtime" \
  --group-add "$grupo_uploads" \
  --read-only --cap-drop ALL --security-opt no-new-privileges=true \
  --pids-limit 512 --tmpfs /tmp:rw,noexec,nosuid,size=256m \
  --log-driver local --log-opt max-size=10m --log-opt max-file=3 \
  -p 127.0.0.1::8080 -v "$uploads:/app/uploads" \
  --mount "type=volume,src=$logs,dst=/app/logs,volume-nocopy" -e LOG_DIR=/app/logs \
  -e SPRING_DATASOURCE_URL="jdbc:postgresql://$banco:5432/biblioteca_smoke" \
  -e SPRING_DATASOURCE_USERNAME=biblioteca_smoke \
  -e SPRING_DATASOURCE_PASSWORD=senha-sintetica-do-runner \
  -e REMEMBER_ME_KEY=chave-sintetica-ci-com-mais-de-32-caracteres \
  -e GOOGLE_CLIENT_ID=cliente-sintetico -e GOOGLE_CLIENT_SECRET=segredo-sintetico \
  -e SESSION_COOKIE_SECURE=true -e REMEMBER_ME_SECURE_COOKIE=true \
  -e UPLOAD_DIR=/app/uploads -e DEBUG=false "$imagem" >/dev/null

endereco=$(docker port "$app" 8080/tcp)
porta=${endereco##*:}
pronto=false
for tentativa in {1..60}; do
  if curl --fail --silent --max-time 5 "http://127.0.0.1:$porta/login" >/dev/null; then
    pronto=true
    break
  fi
  if [ "$(docker inspect -f '{{.State.Running}}' "$app")" != true ]; then
    echo "Aplicação encerrou durante o smoke ($tentativa/60)."
    exit 1
  fi
  sleep 2
done
[ "$pronto" = true ] || { echo "Aplicação não respondeu no prazo."; exit 1; }

for rota in /portal /portal/bibliotecas /login /cadastro; do
  pagina=$(curl --fail --silent --show-error --max-time 15 "http://127.0.0.1:$porta$rota")
  grep -qi '</html>' <<< "$pagina" || { echo "HTML incompleto: $rota"; exit 1; }
done
echo 'HTML completo nas quatro rotas públicas.'

# Exercita também o mesmo gate utilizado antes de finalizar o deploy remoto.
docker exec "$app" sh /usr/local/bin/verificar-java.sh
docker exec "$app" sh /usr/local/bin/verificar-prontidao.sh

# Confirma escrita somente nos mounts previstos e bloqueio na raiz.
docker exec "$app" sh -ec '
  conferir() {
    if [ "$1" != "$2" ]; then
      printf "%s: esperado %s; recebido %s\n" "$3" "$2" "$1" >&2
      exit 1
    fi
  }
  conferir "$(cat /app/uploads/.smoke-existente)" preservado "Conteúdo do upload sintético"
  if [ "$1" = legado ]; then
    conferir "$(id -u):$(id -g)" 0:0 "UID/GID legado preservado"
    conferir "$(stat -c "%u:%g:%a" /app/uploads/.smoke-existente)" 0:0:644 "Upload legado preservado"
    conferir "$(stat -c "%u:%g:%a" /app/uploads)" 10001:10001:775 "Raiz legada preservada"
    conferir "$(stat -c "%u:%g:%a" /app/uploads/.smoke-legado)" 0:0:755 "Subpasta legada preservada"
    conferir "$(stat -c "%u:%g:%a" /app/logs)" 0:0:700 "Diário para identidade legada"
    prova_legada=$(mktemp /app/uploads/.smoke-legado/.prova-XXXXXX)
    rm -f "$prova_legada"
  else
    conferir "$(id -u):$(id -g)" 10001:10001 "UID/GID do runtime sintético"
    conferir "$(stat -c "%u:%g:%a" /app/uploads/.smoke-existente)" 10001:10001:600 "Proprietário/modo do upload sintético"
    conferir "$(stat -c "%u:%g:%a" /app/uploads)" 10001:10001:700 "Proprietário/modo do diretório de uploads"
    conferir "$(stat -c "%u:%g:%a" /app/logs)" 10001:10001:700 "Proprietário/modo do diário"
  fi
  umask 077
  prova=$(mktemp /app/uploads/.smoke-XXXXXX)
  trap '\''rm -f "$prova" /tmp/.biblioteca-smoke'\'' EXIT
  printf teste > "$prova"
  printf teste > /tmp/.biblioteca-smoke
  for tentativa in 1 2 3 4 5; do
    if [ -s /app/logs/eventos.jsonl ]; then break; fi
    sleep 1
  done
  if ! test -s /app/logs/eventos.jsonl; then
    echo "Diário não persistiu eventos após as requisições sintéticas." >&2
    exit 1
  fi
  if touch /app/.smoke-nao-permitido 2>/dev/null; then
    rm -f /app/.smoke-nao-permitido
    echo "Raiz do contêiner está gravável."
    exit 1
  fi
' sh "$modo"
echo "Runtime restrito aprovado ($modo): PostgreSQL isolado, HTML completo e mounts graváveis."
