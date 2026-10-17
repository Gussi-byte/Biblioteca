# Commits e pull requests

## Branches

Use um fluxo curto e direto para todas as mudanças comuns:

```text
feature/* ou fix/* → develop → main
```

- Crie cada branch de trabalho a partir de `develop` atualizado.
- Envie cada entrega por PR diretamente para `develop`.
- Não encadeie branches de feature nem mantenha branches intermediárias de
  integração.
- Depois do merge, não reutilize a branch para uma funcionalidade diferente.
- Reúna em uma mesma branch apenas mudanças que pertençam ao mesmo objetivo.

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
