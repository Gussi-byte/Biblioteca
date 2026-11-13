# Banco e deploy

### Permissões dos volumes

O deploy preserva o UID/GID da aplicação existente e inclui o grupo da raiz
de uploads como grupo suplementar. Em instalação nova, usa o dono dessa pasta,
sem mudar proprietário, permissões ou conteúdo dos arquivos existentes. Um
contêiner descartável prepara somente a raiz do volume vazio de logs. Diário
não vazio de outro proprietário bloqueia a publicação e exige análise no servidor.
A escrita nos volumes é conferida antes da parada da versão anterior. O runtime
mantém raiz somente leitura e todas as capabilities removidas.

## Flyway

As migrations comuns ficam em `db/migration`; variantes PostgreSQL ficam em
`db/migration-postgresql`. O estado atual vai de V1 a V15.

Regras:

- migration publicada é imutável;
- a próxima mudança usa uma nova versão;
- SQL deve funcionar no banco suportado ou possuir variante equivalente;
- backfill e restrições devem considerar dados existentes;
- `ddl-auto=validate` nunca substitui Flyway;
- baseline só é permitido para banco legado previamente inspecionado.

Teste migrations em banco vazio e, quando aplicável, sobre a versão anterior.

## Containers e portas

| Serviço | Interna | Host padrão |
| --- | ---: | ---: |
| aplicação | 8080 | 8080 |
| PostgreSQL | 5432 | 5433 |

O Dockerfile possui estágios separados para Lightning CSS, build Java e
runtime. Uploads são montados em `/app/uploads`. O banco usa volume nomeado
`biblioteca_pgdata` e rede externa `biblioteca-network`.

O diário técnico usa o volume privado `biblioteca_logs`, montado em `/app/logs`.
Esse volume é separado de uploads e não deve ser publicado pelo proxy web.
Os eventos persistem entre recriações do contêiner; não executar volume prune
ou remover esse volume como limpeza comum. Retenção: rotação de 5 MB, histórico
de sete dias e até 25 MB em arquivos rotacionados, além do arquivo ativo.

## Pipeline preparado no código local

`.github/workflows/deploy.yml` executa:

1. barreira de integridade;
2. Java 26 e Node 24;
3. build e verificação dos bundles CSS;
4. testes JavaScript;
5. Maven `verify` com PostgreSQL 16, npm audit e análise Trivy do JAR;
6. no PR para `main`, build local da imagem, scan e smoke Docker com dados de teste;
7. em `main`, publicação da imagem SHA no GHCR e novo scan/smoke por digest;
8. backup do banco antes de migration pendente;
9. deploy via SSH, validação de startup e Flyway;
10. restauração do contêiner anterior se a aplicação não iniciar.

Vulnerabilidades HIGH/CRITICAL ou falha dos scanners impedem o deploy. Os
relatórios Trivy ficam como artefatos do Actions por sete dias. A imagem
candidata SHA pode existir no GHCR mesmo se reprovada; tags de versão/latest
só são promovidas após aprovação técnica. O deploy usa o digest analisado.

O runtime usa raiz somente para leitura, capabilities removidas,
`no-new-privileges`, limite de 512 processos/threads e `/tmp` de 256 MiB.
Uploads continuam no volume persistente; um teste de escrita precede a parada
da aplicação. Logs Docker usam rotação em três arquivos de 10 MiB. Isso limita
acúmulo local, mas não substitui monitoramento ou arquivo externo de logs.
O contêiner anterior mantém sua configuração original para recuperação.
Essas restrições só atingem produção após CI aprovado e publicação autorizada.

O rollback da imagem não desfaz migrations. Alteração incompatível de banco
precisa de estratégia própria de recuperação.

## Release 0.5.0 em preparação

- Versão definida em `pom.xml`; o build preenche a versão exibida no portal.
- Inclui a central administrativa do portal, relatórios da rede, diário técnico
  e melhorias de navegação e segurança.
- Schema permanece V15, sem migration nova neste lote.
- As abas Usuários, Bibliotecas e Feedback da central ainda estão em preparação.
  Distância, horários automáticos e convites privados não são entregues neste lote.
- Artefato esperado: `target/library-demo-0.5.0.jar`.
- O PR para `main` testa uma imagem local, sem publicar ou acessar produção.
- Em `main`, a imagem SHA só recebe as tags `0.5.0` e `latest` após passar pelos
  gates. O deploy usa o digest analisado.

Antes de publicar: commit revisado, Verifly aprovado, CI PostgreSQL verde,
revisão das dependências Java/imagem e PRs aprovados. Preserve a imagem anterior
por digest/SHA e confira backup externo de banco/uploads. Preparar a versão
localmente não executa publicação nem cria backup de produção.

## Secrets de produção

- `SERVER_HOST`, `SERVER_PORT`, `SERVER_USER`, `SSH_PRIVATE_KEY`;
- `DB_PASSWORD`;
- `GOOGLE_CLIENT_ID`, `GOOGLE_CLIENT_SECRET`;
- `REMEMBER_ME_KEY` com pelo menos 32 caracteres;
- `PORTAL_ADMIN_IDS` opcional, com IDs positivos de contas globais separados
  por vírgula, conferidos no banco de produção.

Secrets ficam no GitHub Actions ou no ambiente do servidor, nunca no Git.

Para liberar a administração do portal, crie o secret `PORTAL_ADMIN_IDS` em
**Settings → Secrets and variables → Actions**. O workflow encaminha o valor
por SSH e o define no contêiner da aplicação. Não use automaticamente o ID do
banco local. Sem o secret, a aplicação inicia e o painel permanece bloqueado.
Alterar o secret só afeta o próximo deploy; não atualiza o contêiner em execução.
Essa lista não altera cargos nem vínculos das bibliotecas no banco.

## Persistência e backup

- banco: volume Docker;
- uploads: `~/biblioteca-infra/uploads` no servidor;
- dumps anteriores ao Flyway: `~/biblioteca-infra/backups`;
- código: Git e imagem publicada no GHCR.

Um backup só é confiável após confirmar arquivo não vazio e procedimento de
restauração. Código, banco e uploads exigem mecanismos separados.
