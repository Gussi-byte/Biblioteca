# Banco e deploy

## Banco

- PostgreSQL 16: ambiente operacional.
- H2 e PostgreSQL descartável: testes.
- Flyway: migrations; Hibernate: `ddl-auto=validate`.
- `src/main/resources/db/migration`: migrations comuns.
- `src/main/resources/db/migration-postgresql`: SQL específico, complementar ao histórico comum.

Crie uma migration nova para cada alteração de schema. Não edite migrations aplicadas. Teste banco vazio e upgrade antes de abrir a PR.

## Preparar PostgreSQL sem Docker

Em uma instalação local nova, com usuário autorizado:

```powershell
psql -h localhost -p 5432 -U postgres -d postgres
```

```sql
CREATE ROLE biblioteca_user LOGIN;
\password biblioteca_user
CREATE DATABASE biblioteca OWNER biblioteca_user;
```

Configure `Auth.env` conforme o [modelo](../../Auth.env.example). Não recrie banco ou papel existente. Para Docker, siga o [guia de instalação](Guia_Dev.md).

## Consultar migrations locais

```powershell
docker compose --env-file Auth.env -f docker-compose-db.yml exec biblioteca-db psql -U biblioteca_user -d biblioteca
```

```sql
SELECT current_database(), current_user;
SELECT version, description, success FROM flyway_schema_history ORDER BY installed_rank;
```

Ajuste banco e usuário aos valores locais.

## Persistência

| Recurso | Local |
| --- | --- |
| Banco | Volume `biblioteca_pgdata` |
| Uploads | Montagem externa em `/app/uploads` |
| Diário técnico | Volume `biblioteca_logs`, `/app/logs` |
| Dumps | Diretório de backups da infraestrutura |
| Código e imagem | Git e GHCR |

Git e imagem não substituem backups dos dados. Não use `down -v` ou `volume prune` como limpeza.

## Testar recuperação sem usar o banco da aplicação

```powershell
node scripts/ci/testar-recuperacao-postgres.mjs --executar --bin 'C:\Program Files\PostgreSQL\16\bin'
```

Use o caminho real dos binários. O ensaio cria um cluster descartável com dados sintéticos; não usa dumps reais, nem valida uploads ou JPA/Flyway. Também roda no CI.

## Publicação

- PR de trabalho para `develop` → revisão e checks.
- PR de publicação para `main` → revisão e gates de imagem/runtime.
- Integração autorizada em `main` aciona o deploy.
- Acompanhe os jobs em Actions e a prontidão após a publicação.

Fontes: [deploy.yml](../../.github/workflows/deploy.yml), [implantar.sh](../../scripts/deploy/implantar.sh) e [retenção](../../.github/workflows/retencao-backups.yml). Execução manual de retenção começa em `dry_run=true`.

Políticas: [segurança](../codex/seguranca-e-recuperacao.md) e [workflow](../codex/workflow-qualidade-git.md).
