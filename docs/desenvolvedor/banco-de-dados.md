# Banco de dados e Flyway

## Regra principal

Flyway é a fonte do schema. Hibernate usa `ddl-auto=validate`: ele confirma o
modelo, mas não cria nem corrige tabelas. Os scripts ficam em
`src/main/resources/db/migration` e seguem este formato:

```text
V6__descricao_curta.sql
```

Depois que uma migration for publicada ou aplicada em ambiente compartilhado,
não altere seu conteúdo ou número. Crie uma nova versão para corrigir ou evoluir
o banco.

## Criar uma migration

1. Confirme a última versão e o histórico do banco de destino.
2. Prefira adicionar tabelas ou colunas antes de remover estruturas antigas.
3. Faça o backfill antes de aplicar `NOT NULL` ou chave estrangeira.
4. Crie os índices usados pelas consultas novas.
5. Preserve relações antigas enquanto existirem consumidores legados.
6. Adicione um teste da transição da versão anterior.
7. Rode a suíte com PostgreSQL real.
8. Documente no PR impacto, risco, backup e recuperação.

Mudanças grandes seguem três momentos: adicionar a nova estrutura, migrar a
aplicação e somente depois remover a antiga.

## Baseline

`FLYWAY_BASELINE_ON_MIGRATE=true` serve apenas para adotar um banco legado que
já possui o schema inicial e ainda não possui `flyway_schema_history`.

Não use essa opção para corrigir uma migration ou destravar um banco comum. O
baseline exige confirmação do banco de destino e backup prévio.

## Deploy e backup

Quando há migration pendente, o workflow cria um `pg_dump` antes de desligar a
aplicação atual. Se o backup falhar ou estiver vazio, o deploy para.

Os arquivos `biblioteca_pre_flyway_*.dump` ficam no diretório de infraestrutura
do servidor e possuem retenção padrão de 30 dias. Backups fora do servidor
precisam de sua própria política.

Uma mudança de banco só termina quando o histórico Flyway, o backfill e a saúde
da aplicação forem verificados no ambiente de destino.

## Estado atual

O repositório contém V1 a V15. As migrations compartilhadas ficam em
`db/migration`; quando a sintaxe realmente diverge por banco, a versão
PostgreSQL fica em `db/migration-postgresql` e a equivalente de testes H2 em
`src/test/resources/db/migration-h2`. Versões iguais devem produzir o mesmo
efeito de schema e dados, mas cada banco carrega somente sua localização.

| Faixa | Evolução principal |
| --- | --- |
| V1 | Schema inicial |
| V2–V6 | Bibliotecas, vínculos, obras e preferências institucionais |
| V7–V9 | Catálogo, edições, registros, exemplares e circulação |
| V10 | Integrações e referências externas |
| V11 | Origem do empréstimo atendido por reserva |
| V12 | Auditoria da gestão de usuários |
| V13 | Tokens aleatórios e revogáveis do login persistente |
| V14 | Visibilidade pública/privada das bibliotecas, privada por padrão |
| V15 | Descrição, localização, cidade e país exibidos no portal público |

A presença do arquivo no Git não prova que ele já foi aplicado em produção.
Confirme `flyway_schema_history` antes de planejar deploy ou recuperação.

## Validação local

Use um banco descartável; Flyway aplicará as migrations nele:

```powershell
$env:TEST_POSTGRES_URL = "jdbc:postgresql://localhost:5432/biblioteca_test"
$env:TEST_POSTGRES_USERNAME = "biblioteca_test"
$env:TEST_POSTGRES_PASSWORD = "biblioteca_test"
.\mvnw.cmd test
```

O CI executa esse cenário com PostgreSQL 16. Uma evolução só está pronta quando
migration, backfill, constraints, aplicação e recuperação foram verificados.
