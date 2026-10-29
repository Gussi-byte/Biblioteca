# Testes e verificações

## Verificação completa

```powershell
npm.cmd ci
npm.cmd run build:css
npm.cmd run check:css
npm.cmd run test:js
.\mvnw.cmd clean verify
```

O relatório JaCoCo fica em `target/site/jacoco/index.html`. Cobertura indica
áreas não exercitadas, mas não substitui testes de comportamento.

## Execução focada

```powershell
# Todos os testes Java
.\mvnw.cmd test

# Uma classe
.\mvnw.cmd "-Dtest=ReservaServiceTest" test

# Um método
.\mvnw.cmd "-Dtest=ReservaServiceTest#nomeDoTeste" test

# Arquitetura e recursos frontend
.\mvnw.cmd "-Dtest=FrontendArchitectureTest,ResourceIntegrityTest" test
```

## Escolha do teste

| Mudança | Evidência mínima |
| --- | --- |
| Regra de domínio | Teste da entidade ou service |
| Endpoint ou autorização | Teste do controller e casos permitido/negado |
| Segurança de entrada | Payload malicioso e caminho legítimo equivalente |
| Autenticação | Sucesso, falha, limite, recuperação e ausência de PII no evento |
| Upload de imagem | Conteúdo real, formato divergente, dimensões e reencodificação |
| JavaScript | Teste em `src/test/js` e sintaxe válida |
| CSS | `build:css`, `check:css`, arquitetura e validação visual |
| Migration | Transição da versão anterior em PostgreSQL |
| Isolamento institucional | Duas bibliotecas e tentativa de acesso cruzado |

O teste PostgreSQL é habilitado por `TEST_POSTGRES_URL`,
`TEST_POSTGRES_USERNAME` e `TEST_POSTGRES_PASSWORD`. Use somente banco
descartável; Flyway aplicará as migrations nele.

## Antes do commit

Revise o diff, execute os testes proporcionais e rode:

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass `
  -File .\scripts\git\verificar-integridade.ps1 -Mode Staged
```

Mudanças visuais precisam de validação manual nos breakpoints afetados. Um teste
automatizado aprovado não prova, sozinho, equivalência de layout.
