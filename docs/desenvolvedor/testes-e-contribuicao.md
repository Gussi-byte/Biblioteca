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

## Checkpoint atual

Em 06/11/2026, o gate local contabilizou 309 testes Java, sem falhas ou erros,
com um teste PostgreSQL ignorado, e 98 testes JavaScript aprovados. Os testes
incluem cadastro/login com perfil leitor, circulação/reserva, isolamento,
CSRF e escape de conteúdo na galeria. O diagnóstico completo está nos guias
Codex. Antes de publicar, ainda são necessários CI PostgreSQL, inspeção do
commit pelo Verifly e revisão de segurança das dependências Java/imagem.

Na preparação de `0.4.1`, a suíte Java repetiu o resultado acima e a suíte
JavaScript passou a 99 testes, incluindo a reabertura única do changelog ao
mudar de versão. O JAR `target/library-demo-0.4.1.jar` foi gerado e conferido.

Para a falha de HTML truncado da galeria, execute
`mvn.cmd "-Dtest=PortalRenderingHttpTest" test`. Esse teste inicia servidor
HTTP real em loopback, usa H2 isolado e confirma uma primeira visita sem
cookies e a proteção CSRF. MockMvc não cobre sozinho o envio parcial do HTML.
