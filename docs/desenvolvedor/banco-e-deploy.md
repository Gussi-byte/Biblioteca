# Banco e deploy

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
6. build da imagem SHA no GHCR, scan por digest e smoke Docker restrito em `main`;
7. backup do banco antes de migration pendente;
8. deploy via SSH, validação de startup e Flyway;
9. restauração do contêiner anterior se a aplicação não iniciar.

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

## Release 0.4.1 em preparação

- Versão definida em `pom.xml`; o build preenche a versão exibida no portal.
- Inclui galeria pública com filtros e paginação, detalhes da biblioteca,
  navegação compartilhada e melhorias na fila mensal de devoluções.
- Schema permanece V15, sem migration nova neste lote.
- Horários, distância, administração do portal e convites privados continuam
  fora desta entrega; dados indisponíveis aparecem como não informados.
- Artefato esperado: `target/library-demo-0.4.1.jar`.
- Em `main`, o workflow existente publica imagem com tags `0.4.1`, `latest`
  e `sha-<commit>`. O deploy usa a tag do SHA, não `latest`.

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
