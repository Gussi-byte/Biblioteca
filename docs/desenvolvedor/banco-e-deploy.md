# Banco, configuração e publicação

Para preparar o ambiente local, siga [Instalar e executar](Guia_Dev.md).

## Banco e portas

PostgreSQL 16 é o banco operacional. Produção 0.5.3 usa **V16**.
A candidata 0.5.4 acrescenta **V17** (engajamento) e **V18** (índice dos cadastros).
O deploy candidato exige V18 e preserva o backup anterior à migration.
Hibernate permanece com `ddl-auto=validate`. Não editar migrations aplicadas.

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

O diário expira eventos com mais de sete dias enquanto o processo está ativo;
falhas de disco/paradas podem atrasar a exclusão. Rotação: 5 MiB por arquivo e
até 25 MiB rotacionados, além do ativo. A consulta usa até 10 mil eventos;
não é histórico completo ou imutável.

## Limites de cadastro e diagnóstico de espaço

CADASTRO_MAX_SIMULTANEOS é uma configuração opcional, não um secret: padrão 4,
entre 1 e 16 cadastros simultâneos por instância. Excesso retorna 429 e pede
nova tentativa após dois segundos. Não limita a quantidade total de usuários.
JSON de cadastro/perfil aceita até 16 KiB; o limite de foto é separado.

O diário privado, stdout do Docker, volume PostgreSQL, dumps e imagens usam
armazenamentos distintos. A retenção de um não limpa os demais. DELETE no banco
normalmente libera espaço para reutilização, sem reduzir imediatamente o volume.

O Compose base do PostgreSQL ainda não define rotação. O override
[docker-compose-db-logs.yml](../../docker-compose-db-logs.yml) configura driver local,
10 MiB por arquivo e três arquivos, mas é opt-in e não aplicado pelo deploy automático.
Conferir a configuração real antes de recriar o banco; isso requer janela e backup.
Não apagar pg_wal, pg_logical ou o volume para liberar espaço.

Em 09/12/2026, a infraestrutura confirmou disco sem espaço; PostgreSQL falhou ao
gravar checkpoint e o serviço voltou após ampliação. O consumidor do espaço ainda
precisa ser identificado no servidor. Não atribuir a causa à retenção sem medir
volumes, logs de containers, dumps, imagens e demais serviços do host.


## Secrets de publicação

| Secret no GitHub Actions | Função |
| --- | --- |
| `SERVER_HOST`, `SERVER_PORT`, `SERVER_USER` | Destino SSH |
| `SSH_PRIVATE_KEY` | Credencial SSH |
| `DB_PASSWORD` | Senha do banco |
| `GOOGLE_CLIENT_ID`, `GOOGLE_CLIENT_SECRET` | OAuth de produção |
| `REMEMBER_ME_KEY` | Chave estável com pelo menos 32 caracteres |
| `PORTAL_ADMIN_IDS` | IDs globais autorizados; vazio nega acesso |
| `SUPORTE_SMTP_USERNAME`, `SUPORTE_SMTP_PASSWORD` | Autenticação do provedor de e-mail |
| `SUPORTE_EMAIL_REMETENTE`, `SUPORTE_EMAIL_DESTINATARIO` | Endereços fixos do canal de suporte |

Secrets são injetados pelo workflow. Alterá-los não atualiza o contêiner já
rodando: é necessária nova publicação/recriação. Confira IDs no banco remoto.

A exigência de fingerprint foi retirada por solicitação do usuário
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

O deploy interrompe antes da troca se o banco não responder ou se uma consulta
não confirmar seu resultado. Falhas após a troca recuperam o contêiner anterior;
essa recuperação não desfaz migrations nem substitui um restore testado.

A imagem é compilada somente com src/main; os testes continuam rodando no CI.
O frontend instala dependências sem scripts e confere os recursos usados no CSS.
Se adicionar uma imagem em url(), inclua-a também no COPY frontend do Dockerfile.
Falha ao baixar dependências Maven interrompe o build. A auditoria npm continua
em etapa própria; não foi desabilitada.
O build de main salva cache Docker; PRs só o consultam. Isso não elimina
testes ou análises de segurança. O ganho de tempo ainda será medido no CI.

O pipeline mantém serialização com a retenção, validação
do SHA atual de main, HTTP com HTML completo e promoção
de versão/latest após deploy saudável. A candidata precisa passar pelo CI e revisão antes da publicação.

A [retenção](../../.github/workflows/retencao-backups.yml) mantém os
três dumps não vazios mais recentes, mesmo antigos. O manual começa em simulação;
o cron faz limpeza real. Não cria backup periódico nem prova restauração.

O contêiner anterior permite rollback de imagem. **Isso não desfaz migration.**
Mudanças incompatíveis no banco exigem estratégia própria.

Publicação comprovada e pendências: [checkpoint](../codex/contexto-e-arquitetura.md#checkpoint).

## Ensaio local de recuperação

Com Node e PostgreSQL instalados, execute na raiz:

```powershell
node scripts/ci/testar-recuperacao-postgres.mjs --executar --bin 'C:\Program Files\PostgreSQL\18\bin'
```

O comando cria um banco temporário com dados fictícios, gera/restaura o dump,
compara dados/estrutura e remove apenas o ambiente que criou. Não usa `Auth.env`
ou o banco da aplicação. O resultado JSON mostra as verificações e os tempos.
Isso não comprova backup de produção, recuperação de uploads ou cópia externa.
No servidor usamos PostgreSQL 16: repetir com ferramentas dessa versão antes
de concluir a validação do ambiente produtivo. Pendências operacionais no
[checkpoint](../codex/contexto-e-arquitetura.md#checkpoint).

## Diagnóstico de notificações

Para HTTP 409 com código CONFLITO_DADOS, comparar colunas, restrições, maior
ID e sequência entre ambientes antes de corrigir o schema. O diagnóstico
somente de leitura foi encaminhado à infraestrutura como artefato local;
ele não faz parte do repositório e não consulta mensagens ou contas.
Não remover restrições nem reajustar sequências sem confirmar a causa e revisar a correção.

## Permissões do banco

O ensaio também testa três usuários: migrations alteram o schema, a aplicação
manipula dados e o backup só lê. Isso ainda não foi aplicado em produção.
A consulta [diagnosticar-privilegios.sql](../../scripts/banco/diagnosticar-privilegios.sql)
permite ao responsável conferir permissões sem ler senhas ou dados de usuários.
Mudanças reais dependem de backup/restore validado e revisão de ownership/grants.
Não troque apenas o nome do usuário no Compose: um volume existente mantém sua
configuração. O plano prevê migrations fora do processo Java, que receberá
somente a credencial da aplicação.

## SMTP na publicação

O destinatário definido para suporte e futuros pedidos de criação de biblioteca
é suporteportalbd@gmail.com, pela variável SUPORTE_EMAIL_DESTINATARIO.
Os contatos de suporte já usam essa configuração; o envio de pedidos de
biblioteca será conectado a ela na implementação. O remetente e a credencial
SMTP continuam separados do destino. Atualizar o exemplo não altera o
Auth.env existente nem os secrets de produção.

Os quatro secrets SUPORTE_* chegam à etapa SSH e ao Docker por ambiente.
Com senha cadastrada, o canal é habilitado; a variável de Actions
`SUPORTE_EMAIL_HABILITADO=false` permite desligá-lo. Sem senha, fica desligado.
Padrão: Gmail, porta 587, autenticação e STARTTLS obrigatório. Para outro
provedor, configure as variáveis `SUPORTE_SMTP_HOST` e `SUPORTE_SMTP_PORT`.
Para TLS implícito em 465, use STARTTLS=false e SSL=true. Nunca ambos.

O preflight recusa configuração incompleta ou sem TLS antes de parar a versão
atual, mas não envia e-mail. A prontidão inclui HTML completo de suporte.
Após deploy aprovado, faça um envio de teste autorizado e confira a caixa
de destino. O teste local não garante credenciais/rede do servidor remoto.

A tag Git e a GitHub Release `v0.5.3` devem apontar para o SHA de main aprovado
e implantado. Preservar `v0.5.2`; preparação/PR não equivale a nova release.

## Limites dos logs

Novos conflitos de dados mostram uma causa técnica segura no painel privado,
como “restrição de verificação (SQLState 23514)”. A resposta da API continua
sem detalhes internos. Mensagens, SQL e dados enviados não são registrados.
Isso ajuda a investigar; não corrige o banco nem altera eventos antigos.
A mudança só entra em uso após atualizar/reiniciar o backend.

O diário técnico passa a expirar eventos com mais de sete dias, incluindo o
arquivo ativo e a memória. A limpeza roda ao iniciar e, havendo vencimentos,
periodicamente enquanto a aplicação estiver ativa. Falhas aparecem no painel;
processo parado ou problema de disco pode atrasar a exclusão. Rotação por tamanho
pode reduzir o histórico. Isso não apaga empréstimos, reservas ou contas.

A aplicação já limita os logs Docker a três arquivos de 10 MB. O arquivo opcional
`docker-compose-db-logs.yml` prepara esse limite para o PostgreSQL, mas não é
ativado pelo deploy. Aplicá-lo pode reiniciar o banco: combinar com a infraestrutura,
validar backup/restore e planejar a parada antes. Ele não limita dados/WAL do banco.

## Engajamento: operação e retenção

`ENGAJAMENTO_HABILITADO` é um booleano operacional, sem segredo; padrão
`true`. O workflow preparado aceita a variável de repositório de mesmo nome.
`false` desliga a coleta após reinício, mantendo a limpeza dos dados antigos.
Não é necessário cadastrar nova senha/token para essa funcionalidade.

A limpeza roda na inicialização e a cada cinco minutos: detalhes com 30 dias
ou mais e totais com 90 dias ou mais. Cada passagem é limitada; pendências
são retomadas e sinalizadas. A consulta administrativa usa só sete dias e
não carrega históricos individuais. Os logs técnicos mantêm sua política
separada de sete dias.

Se a coleta falhar, novas gravações aguardam 30 segundos e depois podem
ser tentadas novamente. Consulta e limpeza continuam independentes. Não há
fila de reenvio: o painel informa quando os totais podem estar incompletos.
A primeira tentativa ainda depende do tempo de resposta do banco.

Antes da publicação: backup, validação de V16→V18 no PostgreSQL 16 operacional,
revisão humana e CI. A verificação local em PostgreSQL efêmero 18 não substitui
a validação da versão/volume/papel usados na infraestrutura real.
