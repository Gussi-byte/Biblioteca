# Testes e contribuição

## Ciclo de trabalho

1. confira branch e `git status --short --branch`;
2. localize consumidores e testes;
3. implemente uma responsabilidade;
4. rode testes próximos;
5. revise o diff;
6. rode suíte completa e barreira;
7. registre validação visual quando aplicável.

## Comandos

```powershell
npm.cmd run build:css
npm.cmd run check:css
npm.cmd run test:js
.\mvnw.cmd test
.\mvnw.cmd clean verify
.\mvnw.cmd "-Dtest=FrontendArchitectureTest,ResourceIntegrityTest" test
powershell.exe -NoProfile -ExecutionPolicy Bypass `
  -File .\scripts\git\verificar-integridade.ps1 -Mode Repository
```

JaCoCo: `target/site/jacoco/index.html`.

## Evidência mínima

| Mudança | Teste mínimo |
| --- | --- |
| domínio/service | comportamento e erro |
| endpoint/autorização | permitido e negado |
| autenticação | sucesso, falha, limite e privacidade do log |
| upload | conteúdo, MIME falso, dimensões e recodificação |
| JavaScript | teste em `src/test/js` |
| CSS/HTML | build, arquitetura e validação visual |
| migration | versão anterior em PostgreSQL |
| multibiblioteca | duas instituições e acesso cruzado negado |

## Branch, commit e PR

Fluxo normal:

```text
feature/*, fix/* ou refactor/* → develop → main
```

Use Conventional Commits:

```text
feat(biblioteca): adiciona seleção institucional
fix(reserva): impede renovação por vínculo suspenso
refactor(frontend): organiza partes por feature
test(flyway): cobre backfill
docs: consolida guias
```

Uma PR informa objetivo, solução, testes, riscos e pendências. Migration também
informa versão, dados, backfill, backup e recuperação.

Não faça commit de `Auth.env`, dumps, backups, uploads, `target`,
`node_modules`, bundles ou logs.

## Hook e staged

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

O hook bloqueia; não repara. `--no-verify` exige inspeção e justificativa.

## Integração

Features entram em `develop` após CI. Release `develop → main` contém apenas
commits validados; o push em `main` repete testes, build e deploy.

Mudança visual exige aprovação manual. Commit, push, PR, merge e deploy só
ocorrem dentro da autorização recebida.
