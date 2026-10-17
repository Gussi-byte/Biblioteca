# Commits e pull requests

## Branches

Enquanto a fundação multibiblioteca estiver sendo concluída, use este fluxo:

```text
feature/identidade-biblioteca
    → integration/multibibliotecas
    → develop
    → main
```

- Concentre cadastro institucional, vínculos, seleção de biblioteca e
  whitelabel básico em `feature/identidade-biblioteca`.
- Use `integration/multibibliotecas` para reunir e validar essas entregas antes
  de encaminhá-las a `develop`.
- Não crie outra branch multibiblioteca enquanto esse fluxo estiver ativo.
- A refatoração de Obra, Edição, Exemplar e CDU inicia um novo checkpoint e
  terá seu fluxo de branches definido antes da implementação.
- Fora dessas duas branches temporárias, não continue trabalhando em uma branch
  já integrada.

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

Features normalmente usam squash merge em `develop`. O release
`develop` → `main` deve permanecer identificável e só ocorre depois do CI.
