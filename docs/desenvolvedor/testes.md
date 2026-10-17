# Testes

## Verificação completa

No PowerShell:

```powershell
.\mvnw.cmd clean verify
npm run test:js
```

`clean verify` compila, executa os testes Java e gera cobertura em
`target/site/jacoco/index.html`. A cobertura ajuda a encontrar áreas frágeis,
mas não substitui testes de comportamento.

## Durante o desenvolvimento

Executar todos os testes Java:

```powershell
.\mvnw.cmd test
```

Executar uma classe:

```powershell
.\mvnw.cmd "-Dtest=ReservaServiceTest" test
```

Executar um método:

```powershell
.\mvnw.cmd "-Dtest=ReservaServiceTest#nomeDoTeste" test
```

## PostgreSQL real

A maior parte da suíte roda sem preparar um banco manualmente. O teste de
integração PostgreSQL só é habilitado quando estas variáveis existem:

```powershell
$env:TEST_POSTGRES_URL = "jdbc:postgresql://localhost:5432/biblioteca_test"
$env:TEST_POSTGRES_USERNAME = "biblioteca_test"
$env:TEST_POSTGRES_PASSWORD = "biblioteca_test"
.\mvnw.cmd test
```

Use um banco descartável: o Flyway aplicará as migrations nele. O CI já executa
esse cenário com PostgreSQL 16.

## Que teste criar

- Regra de negócio: teste do service ou da entidade.
- Contrato HTTP: teste do controller/API.
- Migration: teste partindo da versão anterior e conferindo o backfill.
- Mudança visual ou de comportamento JS: teste em `src/test/js`.
- Dependência entre pacotes ou recursos: teste de arquitetura.
- Isolamento institucional: use duas bibliotecas e inclua um caso de acesso
  negado.

Um teste deve descrever comportamento, não detalhes internos da implementação.
