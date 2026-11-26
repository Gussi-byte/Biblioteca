# Testes e contribuição

## Fluxo

1. Confira pasta, branch e mudanças locais.
2. Identifique consumidores e testes.
3. Faça uma mudança pequena e rode o teste mais próximo.
4. Revise o diff e execute as verificações adequadas.
5. Prepare commit/PR com revisão e autorização.

Fluxo: `feature/*`, `fix/*` ou `refactor/*` → `develop` → `main`.
Hotfix de main precisa retornar às branches de desenvolvimento.
Use Conventional Commits: `fix(reserva): bloqueia vínculo suspenso`.

## Comandos

```powershell
npm.cmd run build:css
npm.cmd run check:css
npm.cmd run test:js
.\mvnw.cmd clean verify
git diff --check
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\scripts\git\verificar-integridade.ps1 -Mode Repository
```

Teste Java pontual:

```powershell
.\mvnw.cmd "-Dtest=UsuarioServiceTest" test
```

JaCoCo: `target/site/jacoco/index.html` após `verify`.
Resultados recentes ficam somente no [checkpoint](../codex/contexto-e-arquitetura.md#checkpoint).

## O que validar

| Mudança | Verificação |
| --- | --- |
| Regra de negócio | Sucesso, recusa, transação e concorrência quando relevante |
| Endpoint | Acesso permitido/negado, CSRF e isolamento institucional |
| Autenticação/upload | Entrada inválida, limites e uso legítimo |
| JavaScript | Suíte Node e comportamento no navegador |
| HTML/CSS | Build, arquitetura e revisão visual |
| Migration | PostgreSQL vazio, upgrade e recuperação |
| Docker/CI | Scripts de proteção e smokes novo/legado no Linux |

O CI fornece PostgreSQL descartável pelos valores `TEST_POSTGRES_URL`,
`TEST_POSTGRES_USERNAME` e `TEST_POSTGRES_PASSWORD`.
`FlywayPostgresIntegrationTest` só executa quando a URL está configurada.
`PaginacaoGestaoUsuariosIntegrationTest` e `ConcorrenciaCirculacaoTest` usam
esse mesmo banco quando informado e H2 quando não informado.
Use exclusivamente banco descartável: testes podem recriar o schema.
H2 não comprova compatibilidade PostgreSQL.

Para conferir os três casos com o banco de teste já configurado:

```powershell
.\mvnw.cmd "-Dtest=PaginacaoGestaoUsuariosIntegrationTest,ConcorrenciaCirculacaoTest,FlywayPostgresIntegrationTest" test
```

`PortalRenderingHttpTest` usa HTTP real para detectar HTML truncado.
MockMvc e DOM simulado em Node não substituem navegador, OAuth externo ou
validação visual.

## Integridade e Git

Instale o hook uma vez por clone:

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\scripts\git\instalar-hooks.ps1
```

Antes do commit, rode a barreira com `-Mode Staged`.
Não versione secrets, dumps, backups, uploads novos, logs, `target`,
`node_modules` ou bundles. Uploads legados autorizados têm manifesto;
não apague arquivos somente por parecerem duplicados.

A PR informa problema, solução, testes, limites e recuperação. Verifly aprova
o **SHA commitado**, com worktree limpa. `Doctor` não equivale a inspeção;
outro SHA exige nova aprovação.
Detalhes: [workflow técnico](../codex/workflow-qualidade-git.md).
