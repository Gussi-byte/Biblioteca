# Banco e deploy

## Schema e migrations

PostgreSQL 16 é o banco operacional; H2 atende testes.
Hibernate valida o schema com ddl-auto=validate; Flyway aplica sua evolução.

- [db/migration](../../src/main/resources/db/migration): migrations comuns.
- [db/migration-postgresql](../../src/main/resources/db/migration-postgresql):
  SQL específico de PostgreSQL, carregado com as comuns nesse banco.

Essas pastas compõem o mesmo histórico de versões; não são cópias completas
uma da outra. Uma migration aplicada é imutável. Crie outra versão para corrigir
ou ampliar o schema e teste banco vazio e atualização do schema anterior.
Não habilite baseline automático para contornar uma divergência.

## Preparar PostgreSQL sem Docker

Somente em uma instalação local nova, entre com uma conta autorizada a criar
papéis e bancos:

```powershell
psql -h localhost -p 5432 -U postgres -d postgres
```

No terminal psql:

```sql
CREATE ROLE biblioteca_user LOGIN;
\password biblioteca_user
CREATE DATABASE biblioteca OWNER biblioteca_user;
```

O comando \password pede a senha interativamente.
Use esses dados no Auth.env local e ajuste DB_URL para a porta da instalação.
Se usuário/banco já existem, confira a configuração; não os recrie ou exclua.

## Consultar e evoluir o schema

No banco Docker local, abra o psql usando o serviço do Compose:

```powershell
docker compose --env-file Auth.env -f docker-compose-db.yml exec biblioteca-db psql -U biblioteca_user -d biblioteca
```

Ajuste usuário/banco caso tenha mudado os padrões. Exemplos de conferência:

```sql
SELECT current_database(), current_user;
SELECT version, description, success
FROM flyway_schema_history
ORDER BY installed_rank;
```

Para alterar a estrutura:

1. Leia entidades, queries e migrations da funcionalidade.
2. Crie V<N>__descricao.sql com uma versão ainda não utilizada.
3. Use a pasta comum ou a específica conforme o SQL necessário.
4. Teste instalação vazia e upgrade em banco descartável antes da PR.

Não faça a mesma alteração manualmente no banco e depois deixe o Flyway tentar
repeti-la. Novos índices devem corresponder às consultas e ter custo avaliado;
transações e constraints preservam a consistência.

## Configuração e dados

O preparo local está em [Instalar e executar](Guia_Dev.md).
As variáveis disponíveis estão em [Auth.env.example](../../Auth.env.example).

| Recurso | Armazenamento operacional |
| --- | --- |
| PostgreSQL | Volume biblioteca_pgdata |
| Uploads | Diretório externo montado em /app/uploads |
| Diário técnico | Volume biblioteca_logs montado em /app/logs |
| Dumps pré-migration | Diretório backups da infraestrutura |
| Código e imagem | Git e GHCR |

Git e imagem não substituem backup do banco ou dos uploads.
Não use down -v, volume prune ou remoção de arquivos do PostgreSQL como limpeza.

## Retenção

- Diário técnico: expiração de eventos após sete dias; rotação de 5 MiB por
  arquivo e até 25 MiB de arquivos rotacionados, além do ativo.
- Engajamento: sessões por 30 dias e totais agregados por 90 dias, com limpeza
  em lotes. Backlog pode atrasar o descarte físico.
- Backups: política própria no [workflow de retenção](../../.github/workflows/retencao-backups.yml).

Essas políticas não limpam logs do Docker, imagens, WAL ou outros serviços.
O override [docker-compose-db-logs.yml](../../docker-compose-db-logs.yml)
configura rotação do contêiner do banco, mas precisa ser aplicado explicitamente.
DELETE libera espaço para reutilização no banco; não garante redução do volume.

## Publicação

A [pipeline](../../.github/workflows/deploy.yml) valida código, testa PostgreSQL,
constrói e inspeciona a imagem antes da publicação. A integração em main
aciona o deploy; precisa de revisão e autorização.

O deploy usa secrets externos para SSH, banco, autenticação e SMTP.
SUPORTE_EMAIL_* define os endereços e a ativação do canal;
SUPORTE_SMTP_* configura o provedor. Alterar uma variável exige recriar a
aplicação para que o processo receba o novo valor.

O script [implantar.sh](../../scripts/deploy/implantar.sh) verifica o ambiente,
faz o backup exigido pela alteração de schema, aplica a imagem e testa prontidão.
Mantenha as verificações do Java e os requisitos de OpenSSL do Dockerfile ao
atualizar a imagem base; valide novamente com o scanner.

## Acompanhar os workflows

1. Abra a PR para develop e confira Checks: cada job mostra logs e falhas.
2. Corrija falhas na branch de trabalho e envie o ajuste; não desative o gate.
3. Para publicar, revise a PR para main e aguarde os gates de imagem/runtime.
4. Após integração autorizada, acompanhe a execução em Actions, incluindo
   deploy e prontidão. Download de artefatos depende dos jobs disponíveis.

O workflow principal também tem execução manual. Rodar em main pode publicar;
confira branch, inputs e autorização antes de usar Run workflow.
baseline_remoto não é opção de recuperação genérica.

A retenção de backups tem workflow separado; em execução manual, mantenha
dry_run=true para primeiro conferir os candidatos.
Somente desative a simulação após revisar o alvo e a política.

## Recuperação

Rollback da imagem não desfaz migrations. Antes de alterar dados, confirme
backup válido, destino de restauração e permissões.
O ensaio [testar-recuperacao-postgres.mjs](../../scripts/ci/testar-recuperacao-postgres.mjs)
usa um banco temporário e dados sintéticos; não comprova a restauração do servidor.

Procedimentos e limites de segurança:
[segurança](../codex/seguranca-e-recuperacao.md) e
[pipeline](../codex/workflow-qualidade-git.md).
