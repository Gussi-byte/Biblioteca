# Commits e pull requests

## Branches

Não crie uma nova branch sem autorização explícita antecipada.

O fluxo normal é:

```text
feature/* ou fix/* → develop → main
```

- `refactor/*` é usado para mudanças estruturais sem mudança funcional
  planejada.
- Antes de sincronizar, use `git fetch` e compare histórico e worktree; não faça
  `pull` automático sobre alterações locais.
- Não reutilize branch já concluída sem confirmar base, objetivo e remoto.
- Não crie subbranches sem responsabilidade independente que as justifique.

Hotfix de produção segue por `hotfix/* → main` e depois retorna a `develop`.

## Commits

Use Conventional Commits e registre uma mudança lógica por commit:

```text
feat(biblioteca): adiciona seleção institucional
fix(reserva): impede acesso a obra de outra biblioteca
refactor(usuario): separa autorização do login
test(flyway): cobre backfill das preferências
docs: simplifica guia de desenvolvimento
ci(deploy): valida versão esperada do Flyway
```

Antes do commit:

1. confira `git status`;
2. revise o diff;
3. execute os testes relacionados;
4. adicione somente os arquivos da entrega;
5. confirme que não há segredo, dump, bundle ou arquivo gerado;
6. execute a barreira de integridade sobre o conteúdo staged;
7. registre a validação visual quando a interface mudou.

## Barreira de integridade

Ative o hook versionado uma vez por clone:

```powershell
powershell -NoProfile -ExecutionPolicy Bypass `
  -File scripts/git/instalar-hooks.ps1
```

Depois disso, todo `git commit` executa `.githooks/pre-commit`. Para uma
verificação manual do conteúdo preparado:

```powershell
powershell -NoProfile -ExecutionPolicy Bypass `
  -File scripts/git/verificar-integridade.ps1 -Mode Staged
```

O hook é uma barreira, não um reparador: ele nunca altera arquivos, index ou
histórico. Se bloquear, preserve o estado e investigue a causa.

`git commit --no-verify` somente pode ser usado depois de inspeção explícita. O
motivo deve ser registrado na entrega, pois o CI repetirá a verificação do
repositório.

Nunca prepare para commit `Auth.env`, `.env`, dumps, pacotes de backup,
`uploads/`, `target/`, `node_modules/`, bundles CSS, logs ou cópias completas do
projeto.

## Verifly

O Verifly aprova um SHA, não uma worktree em edição. O fluxo é:

1. testes e barreira local;
2. commit autorizado;
3. worktree limpa;
4. inspeção do SHA pelo Verifly;
5. correção rastreável se houver reprovação;
6. push somente com autorização.

Não gere backup aprovado a partir de commit que não corresponda à worktree
validada. Não trate o dashboard como substituto do log do CI ou dos testes.

## Checkpoints

Crie um checkpoint ao terminar uma unidade lógica e antes de migration,
refatoração ampla, troca de dependências, manutenção de disco ou comando Git
destrutivo.

Um checkpoint confiável exige:

1. barreira de integridade aprovada;
2. testes proporcionais aprovados;
3. commit pequeno com mensagem identificável;
4. status e pendências documentados;
5. cópia remota quando autorizada;
6. cópia externa validada por hash quando houver trabalho crítico apenas local.

O histórico e as regras originadas de incidentes ficam em
[incidentes-criticos.md](incidentes-criticos.md).

## Pull requests

Uma PR deve representar uma entrega pequena e completa. Ajustes pequenos do
mesmo objetivo ficam juntos; não crie uma PR para cada linha alterada.

Descrição mínima:

- problema ou objetivo;
- solução adotada;
- testes executados;
- riscos e pendências.

Se houver migration, inclua também:

- versão e mudança de schema;
- efeito sobre dados existentes;
- backfill;
- backup e recuperação;
- validação esperada após o deploy.

Features normalmente usam squash merge em `develop`. Os checks de PR executam
somente nessa entrada. A PR de release `develop` → `main` deve conter apenas
commits já validados; o push em `main` repete os testes antes do build e deploy.
