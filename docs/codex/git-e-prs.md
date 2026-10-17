# Commits e pull requests

## Branches

Não crie uma nova branch sem autorização explícita antecipada.

Enquanto a iniciativa multibiblioteca estiver ativa, use uma única branch de
trabalho ligada diretamente a `develop`:

```text
feature/multibiblioteca → develop → main
```

- Mantenha `feature/multibiblioteca` sincronizada com `develop` antes de cada
  novo checkpoint.
- Envie as entregas dessa iniciativa por PR diretamente para `develop`.
- Não crie subbranches para cada ajuste quando não houver outra pessoa ou
  responsabilidade independente que justifique a separação.
- Depois de cada merge, sincronize a branch antes de reutilizá-la.
- Funcionalidades sem relação com multibiblioteca usam `feature/*` ou `fix/*`,
  também criadas diretamente a partir de `develop`.

Correções sem relação com essa iniciativa seguem por `fix/* → develop`. Hotfix
de produção segue por `hotfix/* → main` e depois retorna a `develop`.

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
5. confirme que não há segredo, dump ou arquivo gerado.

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
