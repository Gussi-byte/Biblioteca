# Testes e contribuição

## Ciclo de trabalho

1. confira branch e worktree;
2. localize consumidores e testes;
3. implemente uma responsabilidade;
4. rode o teste mais próximo;
5. revise o diff;
6. rode suítes completas e barreira;
7. registre validação visual quando aplicável.

## Comandos principais

```powershell
npm run build:css
npm run check:css
npm run test:js
mvn.cmd test
mvn.cmd clean verify
git diff --check
powershell.exe -NoProfile -ExecutionPolicy Bypass `
  -File .\scripts\git\verificar-integridade.ps1 -Mode Repository
```

Relatório JaCoCo: `target/site/jacoco/index.html` após `verify`.

## Evidência mínima

| Mudança | Evidência |
| --- | --- |
| domínio ou service | comportamento, erro e transação |
| endpoint | acesso permitido, negado e isolamento |
| autenticação | sucesso, falha, limite e privacidade |
| upload | bytes, formato falso, dimensão e recodificação |
| JavaScript | teste em `src/test/js` |
| CSS ou HTML | build, arquitetura e validação visual |
| migration | banco vazio, versão anterior e recuperação |
| multibiblioteca | duas instituições e acesso cruzado negado |

## Git

Fluxo normal:

```text
feature/*, fix/* ou refactor/* → develop → main
```

Use Conventional Commits:

```text
feat(biblioteca): adiciona seleção institucional
fix(reserva): bloqueia operação de vínculo suspenso
refactor(frontend): organiza templates por contexto
test(flyway): cobre backfill
docs: consolida guias
```

Uma PR informa objetivo, solução, testes, riscos e pendências. Migration também
informa versão, backfill, backup e recuperação.

## Hook de integridade

Instale uma vez por clone:

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass `
  -File .\scripts\git\instalar-hooks.ps1
```

Antes do commit:

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass `
  -File .\scripts\git\verificar-integridade.ps1 -Mode Staged
```

Não versione `Auth.env`, `.env`, dumps, backups, uploads, `target`,
`node_modules`, bundles ou logs. `--no-verify` exige inspeção e justificativa.

Commit, push, PR, merge e deploy dependem de autorização explícita. Mudança
visual também depende de revisão manual.
