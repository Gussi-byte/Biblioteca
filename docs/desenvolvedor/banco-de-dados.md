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

No checkpoint de 17 de outubro de 2026, a V7 está integrada em `develop` pelo
PR #28 e foi aprovada pelo CI com PostgreSQL 16. `main` e produção continuam na
V6; portanto, integração em `develop` não deve ser confundida com migration já
aplicada no ambiente remoto.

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

A V8 inicia a evolução da circulação antes de remover qualquer relação legada:
empréstimo para `Exemplar` e reserva para `RegistroAcervo`. O backfill e a
compatibilidade precisam ser validados antes de permitir múltiplos exemplares
por registro.

## Circulação na V8

A V8 está em desenvolvimento na `feature/multibiblioteca` e ainda não foi
integrada em `develop`. Ela adiciona:

- `emprestimos.biblioteca_id`, `emprestimos.registro_acervo_id` e
  `emprestimos.exemplar_id`;
- `reservas.biblioteca_id` e `reservas.registro_acervo_id`;
- índices para consultas institucionais e de disponibilidade;
- chaves compostas que exigem a mesma cadeia de biblioteca, obra, registro de
  acervo e exemplar.

O backfill parte de `obra_id`, encontra o registro e o exemplar criados pela V7
e torna os novos vínculos obrigatórios. Os campos legados são preservados neste
incremento. O teste de migration cobre dados anteriores, preenchimento dos
novos campos e rejeição de vínculos cruzados.

As constraints também recusam uma obra e um exemplar diferentes dentro da
mesma biblioteca. Essa proteção não depende apenas das validações Java: o banco
confere se o registro pertence à obra e se o exemplar pertence ao registro.

A migration passou no H2 em modo PostgreSQL. A validação no PostgreSQL 16 ainda
depende do CI antes de qualquer merge.
