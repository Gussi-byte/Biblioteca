#!/usr/bin/env bash
# Propagar ERR para funções, inclusive falhas de docker run.
set -Ee -o pipefail

if ! printf '%s' "${IMAGE_DIGEST:-}" | grep -Eq '^sha256:[a-f0-9]{64}$'; then
  echo "Digest da imagem ausente ou inválido; deploy cancelado."
  exit 1
fi
IMAGEM_NOVA="ghcr.io/$IMAGE_NAME@$IMAGE_DIGEST"

# A versão entra em SQL e em comparações: aceitar somente inteiro canônico limitado.
if [[ ! ${EXPECTED_FLYWAY_VERSION:-} =~ ^[1-9][0-9]{0,8}$ ]]; then
  echo "Versão esperada do Flyway inválida; deploy cancelado antes de operar Docker." >&2
  exit 1
fi

if [ -z "${REMEMBER_ME_KEY:-}" ]; then
  echo "O secret REMEMBER_ME_KEY e obrigatorio para o deploy."
  false
fi

if [ "${#REMEMBER_ME_KEY}" -lt 32 ]; then
  echo "O secret REMEMBER_ME_KEY deve possuir pelo menos 32 caracteres."
  false
fi

# Chave operacional sem segredo: não aceitar valores ambíguos no interruptor de coleta.
export ENGAJAMENTO_HABILITADO="${ENGAJAMENTO_HABILITADO:-true}"
case "$ENGAJAMENTO_HABILITADO" in
  true|false) ;;
  *) echo "ENGAJAMENTO_HABILITADO deve ser true ou false." >&2; exit 1 ;;
esac


# Pedidos: limites validados antes de operar Docker; não alteram bibliotecas existentes.
export BIBLIOTECA_CRIACAO_HABILITADA="${BIBLIOTECA_CRIACAO_HABILITADA:-true}"
export BIBLIOTECA_CRIACAO_MAX_BIBLIOTECAS="${BIBLIOTECA_CRIACAO_MAX_BIBLIOTECAS:-100}"
export BIBLIOTECA_CRIACAO_MAX_PENDENTES="${BIBLIOTECA_CRIACAO_MAX_PENDENTES:-100}"
export BIBLIOTECA_CRIACAO_MAX_PEDIDOS="${BIBLIOTECA_CRIACAO_MAX_PEDIDOS:-2000}"
export BIBLIOTECA_CRIACAO_DIAS_PENDENTE="${BIBLIOTECA_CRIACAO_DIAS_PENDENTE:-7}"
export BIBLIOTECA_CRIACAO_DIAS_ENCERRADO="${BIBLIOTECA_CRIACAO_DIAS_ENCERRADO:-14}"
export BIBLIOTECA_CRIACAO_BYTES_IMAGENS="${BIBLIOTECA_CRIACAO_BYTES_IMAGENS:-67108864}"
case "$BIBLIOTECA_CRIACAO_HABILITADA" in
  true|false) ;;
  *) echo "BIBLIOTECA_CRIACAO_HABILITADA deve ser true ou false." >&2; exit 1 ;;
esac
while read -r campo minimo maximo; do
  valor="${!campo}"
  if ! [[ "$valor" =~ ^[1-9][0-9]{0,8}$ ]] || ((10#$valor < minimo || 10#$valor > maximo)); then
    echo "Limite de criação inválido: $campo; deploy cancelado." >&2
    exit 1
  fi
done <<'LIMITES_CRIACAO'
BIBLIOTECA_CRIACAO_MAX_BIBLIOTECAS 1 500
BIBLIOTECA_CRIACAO_MAX_PENDENTES 1 500
BIBLIOTECA_CRIACAO_MAX_PEDIDOS 100 10000
BIBLIOTECA_CRIACAO_DIAS_PENDENTE 1 90
BIBLIOTECA_CRIACAO_DIAS_ENCERRADO 1 180
BIBLIOTECA_CRIACAO_BYTES_IMAGENS 1048576 268435456
LIMITES_CRIACAO

# Validar o canal antes de interromper a versão atual. Nunca imprimir valores.
SUPORTE_EMAIL_HABILITADO="${SUPORTE_EMAIL_HABILITADO:-false}"
SUPORTE_SMTP_PORT="${SUPORTE_SMTP_PORT:-587}"
SUPORTE_SMTP_AUTH="${SUPORTE_SMTP_AUTH:-true}"
SUPORTE_SMTP_STARTTLS="${SUPORTE_SMTP_STARTTLS:-true}"
SUPORTE_SMTP_SSL="${SUPORTE_SMTP_SSL:-false}"
if [[ "$SUPORTE_EMAIL_HABILITADO" != true && "$SUPORTE_EMAIL_HABILITADO" != false ]]; then
  echo "Configuração de suporte inválida; deploy cancelado."
  exit 1
fi
if [[ "$SUPORTE_EMAIL_HABILITADO" == true ]]; then
  for campo in SUPORTE_EMAIL_REMETENTE SUPORTE_EMAIL_DESTINATARIO SUPORTE_SMTP_HOST SUPORTE_SMTP_USERNAME SUPORTE_SMTP_PASSWORD; do
    if [[ -z "${!campo:-}" || "${!campo}" == *$'\r'* || "${!campo}" == *$'\n'* ]]; then
      echo "Configuração SMTP incompleta ou inválida; deploy cancelado antes da troca."
      exit 1
    fi
  done
  if ! [[ "$SUPORTE_SMTP_PORT" =~ ^[0-9]{1,5}$ ]] || ((10#$SUPORTE_SMTP_PORT < 1 || 10#$SUPORTE_SMTP_PORT > 65535)) ||
     [[ "$SUPORTE_SMTP_AUTH" != true ]] ||
     ! { [[ "$SUPORTE_SMTP_STARTTLS" == true && "$SUPORTE_SMTP_SSL" == false ]] ||
         [[ "$SUPORTE_SMTP_STARTTLS" == false && "$SUPORTE_SMTP_SSL" == true ]]; }; then
    echo "SMTP exige porta válida, autenticação e uma forma de TLS; deploy cancelado."
    exit 1
  fi
fi
export SUPORTE_EMAIL_HABILITADO SUPORTE_SMTP_PORT SUPORTE_SMTP_AUTH SUPORTE_SMTP_STARTTLS SUPORTE_SMTP_SSL

echo "=== Efetuando login no GHCR ==="
echo "$GITHUB_TOKEN" | docker login ghcr.io -u "$GITHUB_ACTOR" --password-stdin

INFRA_DIR="${INFRA_DIRECTORY:?Diretorio de infraestrutura obrigatorio}"
mkdir -p "$INFRA_DIR/uploads"
cd "$INFRA_DIR"

# 1. Criação da rede Docker compartilhada
docker network create biblioteca-network || true

# 2. Inicialização do Banco de Dados PostgreSQL (porta 5433 no host para não conflitar com 5432)
echo "=== Subindo Banco de Dados PostgreSQL da Biblioteca ==="
export DB_PASSWORD="$DB_PASSWORD"
export REMEMBER_ME_KEY="$REMEMBER_ME_KEY"
export DB_USERNAME="$DB_USERNAME"
export DB_NAME="$DB_NAME"
export DB_PORT="$DB_PORT"

docker compose -f docker-compose-db.yml up -d || docker-compose -f docker-compose-db.yml up -d

echo "=== Aguardando banco de dados ficar pronto ==="
BANCO_PRONTO=false
for i in {1..30}; do
  if docker exec biblioteca-db pg_isready -t 2 -U "$DB_USERNAME" -d "$DB_NAME" > /dev/null 2>&1; then
    BANCO_PRONTO=true
    echo "Banco de dados operacional!"
    break
  fi
  echo "Aguardando PostgreSQL inicializar ($i/30)..."
  if [ "$i" -lt 30 ]; then sleep 2; fi
done
if [ "$BANCO_PRONTO" != true ]; then
  echo "Tempo limite aguardando o banco; a aplicação atual foi preservada." >&2
  exit 1
fi

# Consulta escalar: status e formato são independentes. Não apagar whitespace
# para transformar uma resposta inválida em dado válido nem expor stderr do cliente.
consultar_banco() {
  local consulta="$1" descricao="$2" formato="$3" resposta
  if ! resposta=$(docker exec -e PGPASSWORD="$DB_PASSWORD" \
    -e PGCONNECT_TIMEOUT=5 \
    -e PGOPTIONS='-c statement_timeout=10000 -c lock_timeout=5000' biblioteca-db \
    psql -X -w -v ON_ERROR_STOP=1 -U "$DB_USERNAME" -d "$DB_NAME" -tAc "$consulta" 2>/dev/null); then
    echo "Falha ao consultar $descricao; o estado do banco não foi confirmado." >&2
    return 1
  fi
  if [[ ! $resposta =~ $formato ]]; then
    echo "Resposta inválida ao consultar $descricao; o estado do banco não foi confirmado." >&2
    return 1
  fi
  printf '%s\n' "$resposta"
}

# Um banco legado exige autorização explícita para o primeiro baseline.
# Toda consulta é verificada em um if: falha não executa trap em subshell.
# Até aqui a aplicação anterior continua ativa.
if ! POSSUI_HISTORICO=$(consultar_banco \
  "SELECT to_regclass('public.flyway_schema_history') IS NOT NULL;" \
  'o histórico do Flyway' '^(t|f)$'); then
  exit 1
fi
if ! TOTAL_TABELAS=$(consultar_banco \
  "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema = 'public' AND table_type = 'BASE TABLE';" \
  'a quantidade de tabelas' '^(0|[1-9][0-9]{0,8})$'); then
  exit 1
fi
if [[ $POSSUI_HISTORICO == t && $TOTAL_TABELAS == 0 ]]; then
  echo "Histórico do Flyway incompatível com o inventário de tabelas; deploy cancelado." >&2
  exit 1
fi

BASELINE_NECESSARIO=false
BACKUP_NECESSARIO=false
VERSAO_ATUAL=0
if [ "$POSSUI_HISTORICO" != "t" ] && [ "$TOTAL_TABELAS" -gt 0 ]; then
  if [ "$FLYWAY_BASELINE_ON_MIGRATE" != "true" ]; then
    echo "Banco legado sem flyway_schema_history. O deploy foi interrompido antes de parar a aplicação atual."
    echo "Execute manualmente este workflow com baseline_remoto habilitado."
    exit 1
  fi

  BASELINE_NECESSARIO=true
  BACKUP_NECESSARIO=true
elif [ "$POSSUI_HISTORICO" = "t" ]; then
  if ! VERSAO_ATUAL=$(consultar_banco \
    "SELECT COALESCE(MAX(CASE WHEN version ~ '^[0-9]+$' THEN version::integer END), 0) FROM flyway_schema_history WHERE success = true;" \
    'a versão atual do Flyway' '^(0|[1-9][0-9]{0,8})$'); then
    exit 1
  fi
  if [ "$VERSAO_ATUAL" -lt "$EXPECTED_FLYWAY_VERSION" ]; then
    BACKUP_NECESSARIO=true
  fi
fi

if [ "$BACKUP_NECESSARIO" = "true" ]; then
  DIRETORIO_BACKUP="$INFRA_DIR/backups"
  INSTANTE_BACKUP=$(date -u +%Y%m%dT%H%M%SZ)
  ARQUIVO_BACKUP="$DIRETORIO_BACKUP/biblioteca_pre_flyway_v${VERSAO_ATUAL}_para_v${EXPECTED_FLYWAY_VERSION}_${INSTANTE_BACKUP}.dump"

  echo "=== Gerando backup anterior ao Flyway V${EXPECTED_FLYWAY_VERSION} ==="
  umask 077
  mkdir -p "$DIRETORIO_BACKUP"
  if ! docker exec -e PGPASSWORD="$DB_PASSWORD" biblioteca-db \
    pg_dump -U "$DB_USERNAME" -d "$DB_NAME" \
    --format=custom --no-owner --no-privileges > "$ARQUIVO_BACKUP"; then
    rm -f "$ARQUIVO_BACKUP"
    echo "Não foi possível gerar o backup. A migração foi cancelada."
    exit 1
  fi

  if [ ! -s "$ARQUIVO_BACKUP" ]; then
    rm -f "$ARQUIVO_BACKUP"
    echo "O arquivo de backup ficou vazio. A migração foi cancelada."
    exit 1
  fi
  echo "Backup privado confirmado em $ARQUIVO_BACKUP"
fi

# 3. Pull da nova imagem da Biblioteca
echo "=== Atualizando imagem da aplicação ==="
docker pull "$IMAGEM_NOVA"
# Recusar imagem/JVM incorreta antes de interromper a aplicação existente.
docker run --rm --network none --read-only --cap-drop ALL \
  --security-opt no-new-privileges=true --entrypoint sh "$IMAGEM_NOVA" \
  /usr/local/bin/verificar-java.sh
# Volume privado separado de uploads; não alterar ownership existente.
docker volume create biblioteca_logs > /dev/null

# Preservar a identidade efetiva da aplicação existente. O grupo
# suplementar atende à raiz legada sem chown/chmod dos uploads.
PREFERENCIA_RUNTIME=""
if docker container inspect "$CONTAINER_NAME" > /dev/null 2>&1; then
  UID_ATUAL=$(docker exec "$CONTAINER_NAME" id -u)
  GID_ATUAL=$(docker exec "$CONTAINER_NAME" id -g)
  PREFERENCIA_RUNTIME="$UID_ATUAL:$GID_ATUAL"
fi
# A preparação só pode ajustar a raiz vazia do volume privado de logs.
ARMAZENAMENTO_RUNTIME=$(docker run --rm --network none --read-only \
  --user 0:0 \
  --cap-drop ALL --cap-add CHOWN --cap-add FOWNER --cap-add DAC_READ_SEARCH \
  --security-opt no-new-privileges=true --pids-limit 32 \
  --mount "type=bind,src=$INFRA_DIR/uploads,dst=/app/uploads,readonly" \
  --mount type=volume,src=biblioteca_logs,dst=/app/logs,volume-nocopy \
  --entrypoint sh "$IMAGEM_NOVA" /usr/local/bin/preparar-armazenamento.sh "$PREFERENCIA_RUNTIME")
read -r IDENTIDADE_RUNTIME GRUPO_UPLOADS <<< "$ARMAZENAMENTO_RUNTIME"

# Verificar o volume com a nova imagem e as mesmas restrições,
# ANTES de interromper a aplicação; não alterar arquivos existentes.
docker run --rm --network none --read-only \
  --user "$IDENTIDADE_RUNTIME" \
  --group-add "$GRUPO_UPLOADS" \
  --cap-drop ALL --security-opt no-new-privileges=true \
  --pids-limit 512 --tmpfs /tmp:rw,noexec,nosuid,size=256m \
  -v "$INFRA_DIR/uploads:/app/uploads" \
  --mount type=volume,src=biblioteca_logs,dst=/app/logs,volume-nocopy \
  --entrypoint sh "$IMAGEM_NOVA" -ec '
    umask 077
    # Subpastas antigas também precisam aceitar novas capas/avatares.
    find /app/uploads -type d -print0 | xargs -0 -r sh -ec '\''
      for diretorio do
        if ! test -r "$diretorio" || ! test -w "$diretorio" || ! test -x "$diretorio"; then
          echo "Subpasta de uploads incompatível com o UID/GID; verificar permissões no servidor." >&2
          exit 1
        fi
      done
    '\'' sh
    prova=$(mktemp /app/uploads/.verifly-escrita-XXXXXX)
    prova_log=""
    trap '\''rm -f "$prova"; if [ -n "$prova_log" ]; then rm -f "$prova_log"; fi'\'' EXIT
    prova_log=$(mktemp /app/logs/.escrita-XXXXXX)
    test -w "$prova"
    test -w "$prova_log"
  '

CONTAINER_ANTERIOR="${CONTAINER_NAME}-anterior-$(date -u +%Y%m%dT%H%M%SZ)-$$"

iniciar_aplicacao() {
  IMAGEM_APLICACAO="$1"
  BASELINE_APLICACAO="$2"

  docker run -d \
    --name "$CONTAINER_NAME" \
    --restart unless-stopped \
    --user "$IDENTIDADE_RUNTIME" \
    --group-add "$GRUPO_UPLOADS" \
    --read-only \
    --cap-drop ALL \
    --security-opt no-new-privileges=true \
    --pids-limit 512 \
    --tmpfs /tmp:rw,noexec,nosuid,size=256m \
    --log-driver local \
    --log-opt max-size=10m \
    --log-opt max-file=3 \
    -p "${APP_PORT}:8080" \
    -v "$INFRA_DIR/uploads:/app/uploads" \
    --mount type=volume,src=biblioteca_logs,dst=/app/logs,volume-nocopy \
    -e SPRING_DATASOURCE_URL="jdbc:postgresql://biblioteca-db:5432/${DB_NAME}" \
    -e SPRING_DATASOURCE_USERNAME="$DB_USERNAME" \
    -e SPRING_DATASOURCE_PASSWORD="$DB_PASSWORD" \
    -e FLYWAY_BASELINE_ON_MIGRATE="$BASELINE_APLICACAO" \
    -e BIBLIOTECA_SLUG_PADRAO="$BIBLIOTECA_SLUG_PADRAO" \
    -e GOOGLE_CLIENT_ID="${GOOGLE_CLIENT_ID:-google-cliente-desativado}" \
    -e GOOGLE_CLIENT_SECRET="${GOOGLE_CLIENT_SECRET:-google-segredo-desativado}" \
    -e DEBUG=false \
    -e REMEMBER_ME_KEY="$REMEMBER_ME_KEY" \
    -e PORTAL_ADMIN_IDS="${PORTAL_ADMIN_IDS:-}" \
    -e ENGAJAMENTO_HABILITADO \
    -e BIBLIOTECA_CRIACAO_HABILITADA \
    -e BIBLIOTECA_CRIACAO_MAX_BIBLIOTECAS \
    -e BIBLIOTECA_CRIACAO_MAX_PENDENTES \
    -e BIBLIOTECA_CRIACAO_MAX_PEDIDOS \
    -e BIBLIOTECA_CRIACAO_DIAS_PENDENTE \
    -e BIBLIOTECA_CRIACAO_DIAS_ENCERRADO \
    -e BIBLIOTECA_CRIACAO_BYTES_IMAGENS \
    -e SUPORTE_EMAIL_HABILITADO \
    -e SUPORTE_EMAIL_REMETENTE \
    -e SUPORTE_EMAIL_DESTINATARIO \
    -e SUPORTE_SMTP_HOST \
    -e SUPORTE_SMTP_PORT \
    -e SUPORTE_SMTP_USERNAME \
    -e SUPORTE_SMTP_PASSWORD \
    -e SUPORTE_SMTP_AUTH \
    -e SUPORTE_SMTP_STARTTLS \
    -e SUPORTE_SMTP_SSL \
    -e REMEMBER_ME_SECURE_COOKIE=true \
    -e SESSION_COOKIE_SECURE=true \
    -e UPLOAD_DIR="/app/uploads" \
    -e LOG_DIR="/app/logs" \
    -e SERVER_PORT="8080" \
    --network biblioteca-network \
    "$IMAGEM_APLICACAO"
}

restaurar_aplicacao_anterior() {
  CODIGO_ERRO=$?
  trap - ERR

  echo "=== Falha no deploy; restaurando aplicação anterior ==="
  docker logs --tail 200 "$CONTAINER_NAME" || true
  docker rm -f "$CONTAINER_NAME" > /dev/null 2>&1 || true

  if docker container inspect "$CONTAINER_ANTERIOR" > /dev/null 2>&1; then
    # Preserva configuração e permissões anteriores: as novas
    # restrições não podem impedir a própria recuperação.
    docker rename "$CONTAINER_ANTERIOR" "$CONTAINER_NAME"
    docker start "$CONTAINER_NAME"
    echo "Contêiner anterior reiniciado com sua configuração original."
  else
    echo "Não havia um contêiner anterior disponível para restauração."
  fi

  exit "$CODIGO_ERRO"
}

# 4. Preservar o contêiner antigo parado até validar o novo.
echo "=== Reiniciando container da aplicação Biblioteca ==="
if docker container inspect "$CONTAINER_NAME" > /dev/null 2>&1; then
  docker stop "$CONTAINER_NAME"
  if ! docker rename "$CONTAINER_NAME" "$CONTAINER_ANTERIOR"; then
    docker start "$CONTAINER_NAME"
    exit 1
  fi
fi

trap restaurar_aplicacao_anterior ERR

# Subir nova versão da aplicação
# Utiliza porta 8080 no host (ou configurada via APP_PORT)
iniciar_aplicacao "$IMAGEM_NOVA" "$FLYWAY_BASELINE_ON_MIGRATE"

echo "=== Validando aplicação e Flyway ==="
for i in {1..30}; do
  STATUS_CONTAINER=$(docker inspect -f '{{.State.Status}}' "$CONTAINER_NAME" 2>/dev/null || echo "ausente")
  if [ "$STATUS_CONTAINER" = "exited" ] || [ "$STATUS_CONTAINER" = "dead" ] || [ "$STATUS_CONTAINER" = "ausente" ]; then
    echo "A aplicação não permaneceu ativa."
    docker logs --tail 200 "$CONTAINER_NAME" || true
    false
  fi

  if docker logs "$CONTAINER_NAME" 2>&1 | grep "Started AplicacaoBiblioteca" > /dev/null; then
    echo "Aplicação iniciada com sucesso."
    break
  fi

  if [ "$i" -eq 30 ]; then
    echo "Tempo limite aguardando a inicialização da aplicação."
    docker logs --tail 200 "$CONTAINER_NAME" || true
    false
  fi
  sleep 2
done

# Falhar no shell principal para executar uma única restauração. O if impede
# herança do trap ERR dentro da substituição de comando do diagnóstico.
if ! MIGRACOES_OK=$(consultar_banco \
  "SELECT COUNT(DISTINCT CASE WHEN version ~ '^[0-9]+$' AND version::integer BETWEEN 1 AND ${EXPECTED_FLYWAY_VERSION} THEN version::integer END) FROM flyway_schema_history WHERE success = true;" \
  'as migrations aplicadas' '^(0|[1-9][0-9]{0,8})$'); then
  false
fi
if [ "$MIGRACOES_OK" -ne "$EXPECTED_FLYWAY_VERSION" ]; then
  echo "O histórico do Flyway não confirmou todas as versões até V${EXPECTED_FLYWAY_VERSION}."
  false
fi

if [ "$BASELINE_NECESSARIO" = "true" ]; then
  if ! TIPO_V1=$(consultar_banco \
    "SELECT type FROM flyway_schema_history WHERE version = '1' AND success = true;" \
    'o baseline V1' '^(BASELINE|SQL)$'); then
    false
  fi
  if [ "$TIPO_V1" != "BASELINE" ]; then
    echo "A versão 1 não foi registrada como BASELINE no banco legado."
    false
  fi
  echo "Baseline V1 e migrations até V${EXPECTED_FLYWAY_VERSION} confirmados no banco remoto."
fi

echo "Flyway validado no banco remoto."

# Falha HTTP/HTML ainda aciona o rollback com o contêiner anterior preservado.
docker exec "$CONTAINER_NAME" sh /usr/local/bin/verificar-java.sh
docker exec "$CONTAINER_NAME" sh /usr/local/bin/verificar-prontidao.sh

trap - ERR

if docker container inspect "$CONTAINER_ANTERIOR" > /dev/null 2>&1; then
  docker rm "$CONTAINER_ANTERIOR"
fi

# 6. Limpeza de imagens órfãs
docker image prune -f
echo "=== Deploy da Biblioteca finalizado com sucesso! ==="
