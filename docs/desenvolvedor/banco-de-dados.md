# Banco de dados e Flyway

## Regra principal

O Flyway é a fonte do schema. Os scripts ficam em
`src/main/resources/db/migration` e seguem este formato:

```text
V6__descricao_curta.sql
```

Depois que uma migration for publicada, não altere seu conteúdo ou número.
Crie uma nova migration para corrigir ou evoluir o banco.

## Criar uma migration

1. Confirme a última versão existente.
2. Prefira adicionar tabelas ou colunas antes de remover estruturas antigas.
3. Faça o backfill antes de aplicar `NOT NULL` ou chave estrangeira.
4. Crie os índices usados pelas consultas novas.
5. Adicione um teste da transição da versão anterior.
6. Rode a suíte com PostgreSQL real.
7. Documente no PR impacto, risco, backup e recuperação.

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

## Transição do acervo na V7

A V7 é uma expansão: adiciona CDU opcional em `obras` e cria
`obras_bibliograficas`, `edicoes`, `registros_acervo` e `exemplares`. O backfill
preserva cada entrada existente e suas relações. As colunas legadas continuam
disponíveis durante a adaptação do backend e das telas.

Obras bibliográficas e edições não pertencem a uma instituição. Registro de
acervo e exemplar incluem `biblioteca_id`; chaves compostas impedem que um
exemplar use o registro de outra biblioteca. ISBN é normalizado e indexado, mas
ainda não é único: duplicidades do banco remoto precisam ser auditadas antes de
introduzir essa restrição.

O backfill marca os registros existentes como `ATIVO`. Novos registros usam
`RASCUNHO` por padrão e podem ser `INATIVO` sem exclusão física.
