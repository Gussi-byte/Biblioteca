# Commits e pull requests

## Branches

```text
feature/* → develop → main
fix/*     → develop → main
hotfix/*  → main e depois develop
```

- Crie a branch a partir de `develop` atualizada.
- Use `integration/*` apenas quando várias features precisarem ser testadas
  juntas. Ela não é uma passagem obrigatória.
- Não continue trabalhando em uma branch já integrada.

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

Features normalmente usam squash merge em `develop`. O release
`develop` → `main` deve permanecer identificável e só ocorre depois do CI.
