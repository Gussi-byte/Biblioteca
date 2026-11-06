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

## Pipeline atual

`.github/workflows/deploy.yml` executa:

1. barreira de integridade;
2. Java 26 e Node 24;
3. build e verificação dos bundles CSS;
4. testes JavaScript;
5. testes Java com PostgreSQL 16;
6. build da imagem e publicação no GHCR quando `main` é atualizado;
7. backup do banco antes de migration pendente;
8. deploy via SSH, validação de startup e Flyway;
9. restauração da imagem anterior se a aplicação não iniciar.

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
- `REMEMBER_ME_KEY` com pelo menos 32 caracteres.

Secrets ficam no GitHub Actions ou no ambiente do servidor, nunca no Git.

## Persistência e backup

- banco: volume Docker;
- uploads: `~/biblioteca-infra/uploads` no servidor;
- dumps anteriores ao Flyway: `~/biblioteca-infra/backups`;
- código: Git e imagem publicada no GHCR.

Um backup só é confiável após confirmar arquivo não vazio e procedimento de
restauração. Código, banco e uploads exigem mecanismos separados.
