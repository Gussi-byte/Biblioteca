# Banco, configuração e publicação

Para preparar o ambiente local, siga [Instalar e executar](Guia_Dev.md).

## Banco e portas

PostgreSQL 16 é o banco operacional. O código local inclui **V16**, que cria
`preferencias_portal_usuario` para salvar o tema da conta. A produção permanece
na V15 até publicação aprovada. Hibernate usa `ddl-auto=validate`.

- Comuns: [db/migration](../../src/main/resources/db/migration).
- Específicas: [db/migration-postgresql](../../src/main/resources/db/migration-postgresql).
- Migration publicada é imutável; crie nova versão.
- Baseline exige banco legado inspecionado e backup.
- Teste banco vazio e atualização da versão anterior.

| Serviço | Porta |
| --- | --- |
| Spring | 8080 por padrão |
| PostgreSQL Docker | 5432 no contêiner; 5433 no host |
| Site público | HTTPS 443 pelo proxy externo |
| SSH do workflow | Secret `SERVER_PORT`, padrão 22 |

O `SERVER_PORT` do secret é a porta **SSH**; no ambiente do Spring ele altera
a porta **HTTP**. São contextos distintos. O Compose não restringe o bind do
banco a loopback: confirme firewall e consumidores antes de alterá-lo.

## Dados persistentes

| Estado | Destino padrão em produção |
| --- | --- |
| Banco | Volume `biblioteca_pgdata` |
| Uploads | `~/biblioteca-infra/uploads` → `/app/uploads` |
| Diário privado | Volume `biblioteca_logs` → `/app/logs` |
| Dumps pré-migration | `~/biblioteca-infra/backups` |
| Código / imagem | Git / GHCR |

Git e imagem não incluem banco e todos os uploads. Não use `volume prune`,
`down -v` ou remoção de uploads como limpeza comum.
Backup exige cópia externa e restauração testada.

O diário usa rotação de 5 MB, sete dias e teto de 25 MB de arquivos rotacionados,
além do ativo. A consulta abrange os últimos 10 mil eventos disponíveis;
não é histórico completo ou imutável.

## Secrets de publicação

| Secret no GitHub Actions | Função |
| --- | --- |
| `SERVER_HOST`, `SERVER_PORT`, `SERVER_USER` | Destino SSH |
| `SSH_PRIVATE_KEY` | Credencial SSH |
| `DB_PASSWORD` | Senha do banco |
| `GOOGLE_CLIENT_ID`, `GOOGLE_CLIENT_SECRET` | OAuth de produção |
| `REMEMBER_ME_KEY` | Chave estável com pelo menos 32 caracteres |
| `PORTAL_ADMIN_IDS` | IDs globais autorizados; vazio nega acesso |

Secrets são injetados pelo workflow. Alterá-los não atualiza o contêiner já
rodando: é necessária nova publicação/recriação. Confira IDs no banco remoto.

A exigência de fingerprint foi retirada localmente por solicitação do usuário
em 17/11/2026. SSH/SCP continuam usando `SSH_PRIVATE_KEY`, mas não conferem
uma identidade de servidor previamente fixada. O risco de interceptação
continua aberto; não apresentar a retirada como correção de segurança.

## Publicação e recuperação

O [workflow principal](../../.github/workflows/deploy.yml) valida integridade,
CSS, JavaScript, PostgreSQL, dependências e imagem. PRs para main testam a imagem
sem publicar; o deploy em main usa o digest analisado.

Os comandos de deploy, diagnóstico e retenção estão em
[`scripts/deploy`](../../scripts/deploy). O workflow envia o script do checkout
pela conexão SSH existente, sem instalar scripts no servidor. Não execute
esses comandos de produção para testar localmente: use os testes sintéticos
de `scripts/ci/protecoes-workflows.test.mjs`.

O build de main salva cache Docker; PRs só o consultam. Isso não elimina
testes ou análises de segurança. O ganho de tempo ainda será medido no CI.

O **lote local de mitigação** acrescenta serialização com a retenção, validação
do SHA atual de main, HTTP com HTML completo e promoção
de versão/latest após deploy saudável. Ainda depende de integração e CI.

A [retenção](../../.github/workflows/retencao-backups.yml) preparada mantém os
três dumps não vazios mais recentes, mesmo antigos. O manual começa em simulação;
o cron faz limpeza real. Não cria backup periódico nem prova restauração.

O contêiner anterior permite rollback de imagem. **Isso não desfaz migration.**
Mudanças incompatíveis no banco exigem estratégia própria.

Publicação comprovada e pendências: [checkpoint](../codex/contexto-e-arquitetura.md#checkpoint).
