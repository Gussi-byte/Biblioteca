#!/usr/bin/env bash
# Smoke de runtime no runner Linux: não acessa banco, uploads ou secrets reais.
set -Eeuo pipefail

imagem=${1:?Informe a imagem Docker a testar}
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
docker network create "$rede" >/dev/null
rede_criada=true
docker volume create "$uploads" >/dev/null
volume_criado=true
docker volume create "$logs" >/dev/null
logs_criados=true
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
  --read-only --cap-drop ALL --security-opt no-new-privileges=true \
  --pids-limit 512 --tmpfs /tmp:rw,noexec,nosuid,size=256m \
  --log-driver local --log-opt max-size=10m --log-opt max-file=3 \
  -p 127.0.0.1::8080 -v "$uploads:/app/uploads" \
  -v "$logs:/app/logs" -e LOG_DIR=/app/logs \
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

# Confirma escrita somente nos mounts previstos e bloqueio na raiz.
docker exec "$app" sh -ec '
  umask 077
  prova=$(mktemp /app/uploads/.smoke-XXXXXX)
  trap '\''rm -f "$prova" /tmp/.biblioteca-smoke'\'' EXIT
  printf teste > "$prova"
  printf teste > /tmp/.biblioteca-smoke
  for tentativa in 1 2 3 4 5; do
    if [ -s /app/logs/eventos.jsonl ]; then break; fi
    sleep 1
  done
  test -s /app/logs/eventos.jsonl
  if touch /app/.smoke-nao-permitido 2>/dev/null; then
    rm -f /app/.smoke-nao-permitido
    echo "Raiz do contêiner está gravável."
    exit 1
  fi
'
echo "Runtime restrito aprovado: PostgreSQL isolado, HTML completo e mounts graváveis."
