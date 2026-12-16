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

## Pedidos de biblioteca

A migration de criação preserva pedidos anteriores. Teste o upgrade antes do deploy; o workflow gera backup pré-migration. Imagens normalizadas ficam em `imagens_biblioteca`, no banco, fora de `/uploads`. Aprovar transfere a referência da imagem, sem duplicá-la.

Padrões do [modelo de configuração](../../Auth.env.example):

| Variável | Padrão |
| --- | --- |
| BIBLIOTECA_CRIACAO_HABILITADA | true |
| BIBLIOTECA_CRIACAO_MAX_BIBLIOTECAS | 100 na rede |
| BIBLIOTECA_CRIACAO_MAX_PENDENTES | 100 na fila |
| BIBLIOTECA_CRIACAO_MAX_PEDIDOS | 2000 registros retidos |
| BIBLIOTECA_CRIACAO_DIAS_PENDENTE | 7 dias para expirar |
| BIBLIOTECA_CRIACAO_DIAS_ENCERRADO | 14 dias após o encerramento |
| BIBLIOTECA_CRIACAO_BYTES_IMAGENS | 67108864 bytes no total |

Não há cota acumulada de bibliotecas por pessoa. Cada conta pode manter apenas
um pedido pendente por vez; após encerramento ou cancelamento, pode solicitar
outra biblioteca, respeitando os limites globais e de frequência.

O deploy usa essas mesmas variáveis operacionais do GitHub, com validação antes da troca. Desabilitar a criação interrompe novos pedidos e decisões; consulta, cancelamento e limpeza continuam. A rotina remove até 50 pedidos vencidos e 50 encerrados por execução, a cada minuto enquanto a aplicação funciona. Biblioteca aprovada e sua imagem permanecem.

Avisos usam o SMTP do suporte fora da transação HTTP. Há uma tentativa por aviso; o painel confirma o estado mesmo sem e-mail. Não habilite SMTP nos testes.

DELETE permite reutilização interna pelo PostgreSQL; não reduz necessariamente o arquivo no disco. WAL, volumes e backups exigem acompanhamento e retenção próprios. Reverter somente a imagem não desfaz o schema; uma versão anterior às barreiras de acesso privado não é um rollback seguro depois da criação dessas bibliotecas.

## Testar recuperação sem usar o banco da aplicação

```powershell
node scripts/ci/testar-recuperacao-postgres.mjs --executar --bin 'C:\Program Files\PostgreSQL\16\bin'
```

Use o caminho real dos binários. O ensaio cria um cluster descartável com dados sintéticos; não usa dumps reais, nem valida uploads ou JPA/Flyway. Também roda no CI.
