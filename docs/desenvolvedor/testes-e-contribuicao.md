# Testes e contribuição

## Ferramentas

- JUnit, Mockito, Spring Test, Maven Surefire e JaCoCo.
- H2 e PostgreSQL descartável.
- Node test runner, Lightning CSS e GitHub Actions.

Java: `src/test/java` por funcionalidade (`unitario`, `integracao`, `migracao`, `smoke`, `architecture`). JS: `src/test/js`, arquivos `*.test.js`.

## Executar

Na raiz do projeto, com os requisitos locais instalados:

```powershell
npm.cmd ci --ignore-scripts --no-audit --no-fund
npm.cmd run build:css
npm.cmd run check:css
npm.cmd run test:js
.\mvnw.cmd -B -ntp "-Dspring.config.import=" clean verify
git diff --check
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\scripts\git\verificar-integridade.ps1 -Mode Repository
```

Preserve relatórios antes de `clean`. Se houver aplicação ativa ou evidências a manter, use checkout isolado sem `Auth.env` ou dados reais.

Exemplos de testes dirigidos:

```powershell
.\mvnw.cmd "-Dtest=ServicoSuporteTest,SuporteHttpTest" test
node --test "src/test/js/reserva/*.test.js"
node --test scripts/ci/protecoes-workflows.test.mjs scripts/git/verificar-integridade.test.mjs scripts/ci/testar-recuperacao-postgres.test.mjs
```

Os testes de scripts exigem Bash (Git Bash no Windows ou `BASH_PATH`).

## PostgreSQL de teste

Configure `TEST_POSTGRES_URL`, `TEST_POSTGRES_USERNAME` e `TEST_POSTGRES_PASSWORD` no processo do Maven. Use exclusivamente `localhost` ou `127.0.0.1`, porta explícita, banco e papel `biblioteca_test`, sem parâmetros JDBC; senha definida. O banco é descartável. No CI, `TEST_POSTGRES_REQUIRED=true` impede skips por falta de configuração.

## Resultados

- `target/surefire-reports`: testes Java, falhas e skips.
- `target/site/jacoco/index.html`: cobertura de linhas e ramificações.
- Terminal Node: testes JS.
- Checks da PR: execução remota.

## Contribuir

Preserve mudanças existentes, faça commits pequenos e PR objetiva para `develop`. Antes do commit, execute também a barreira de integridade em modo `Staged`. Publicação em `main` exige revisão e autorização próprias.

Regras: [workflow do Codex](../codex/workflow-qualidade-git.md).
