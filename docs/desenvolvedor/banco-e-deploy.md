# Banco e deploy

## Flyway

Flyway é a fonte do schema. Hibernate usa `ddl-auto=validate`. Migrations
comuns ficam em `src/main/resources/db/migration`; variantes reais de dialeto
usam `migration-postgresql` e equivalentes H2 ficam nos testes.

Formato:

```text
V16__descricao_curta.sql
```

Migrations publicadas são imutáveis. Para corrigir, crie uma versão nova.

## Criar uma migration

1. confirme a última versão e `flyway_schema_history`;
2. prefira mudanças aditivas;
3. faça backfill antes de `NOT NULL` ou FK;
4. crie índices das novas consultas;
5. preserve estruturas enquanto houver consumidores;
6. teste a transição da versão anterior em PostgreSQL;
7. descreva risco, backup e recuperação no PR.

`FLYWAY_BASELINE_ON_MIGRATE=true` só adota banco legado já preenchido e sem
histórico Flyway. Exige backup e autorização; não corrige checksum.

## Estado do schema

O projeto contém V1–V15:

| Faixa | Evolução |
| --- | --- |
| V1 | schema inicial |
| V2–V6 | bibliotecas, vínculos, obras e preferências |
| V7–V9 | catálogo, edições, registros, exemplares e circulação |
| V10 | integrações externas |
| V11 | empréstimo originado de reserva |
| V12 | auditoria da gestão de usuários |
| V13 | login persistente revogável |
| V14 | visibilidade pública/privada |
| V15 | metadados públicos da biblioteca |

Arquivo no Git não prova aplicação em produção. Consulte o histórico real.

## Deploy atual

O workflow `.github/workflows/deploy.yml`:

1. sobe PostgreSQL 16 descartável;
2. instala Node e gera/verifica CSS;
3. executa JavaScript e Maven com PostgreSQL;
4. publica imagem no GHCR;
5. copia `docker-compose.prod.yml` ao servidor;
6. acessa por SSH;
7. sobe o banco, detecta migration pendente e cria `pg_dump`;
8. inicia a aplicação nova;
9. confirma startup e Flyway;
10. restaura a imagem anterior se o deploy falhar.

Portas:

- aplicação: host `8080` → container `8080`;
- PostgreSQL: host `5433` → container `5432`;
- SSH: secret `SERVER_PORT`, padrão `22`.

O PostgreSQL não deve ficar exposto publicamente. A aplicação deve ser
publicada atrás de proxy HTTPS quando sair de homologação.

## Backups e uploads

Antes de migration pendente, o deploy cria dump custom em
`~/biblioteca-infra/backups`; arquivo vazio ou falha interrompe o deploy.
Retenção padrão: 30 dias pelo workflow `retencao-backups.yml`.

Uploads persistem em `~/biblioteca-infra/uploads:/app/uploads`. Não os inclua
no Git nem trate backup no mesmo disco como cópia independente.

## Validação

```powershell
$env:TEST_POSTGRES_URL = "jdbc:postgresql://localhost:5432/biblioteca_test"
$env:TEST_POSTGRES_USERNAME = "biblioteca_test"
$env:TEST_POSTGRES_PASSWORD = "biblioteca_test"
.\mvnw.cmd clean verify
```

Mudança de banco termina somente após migration, backfill, constraints, saúde
da aplicação e recuperação terem sido verificados.
