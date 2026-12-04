# Testes e contribuição

## Antes de enviar uma mudança

1. Confira pasta, branch e arquivos alterados; preserve trabalho existente.
2. Rode os testes próximos da mudança e revise o diff.
3. Valide o lote com os comandos abaixo.
4. Abra PR para `develop`; a publicação usa PR posterior para `main`.

Use commits pequenos, por exemplo `fix(suporte): protege dados no diagnóstico`.
Main dispara deploy: integrar nela exige aprovação.

## Comandos principais

```powershell
npm.cmd ci --ignore-scripts --no-audit --no-fund
npm.cmd run build:css
npm.cmd run check:css
npm.cmd run test:js
.\mvnw.cmd -B -ntp clean verify
git diff --check
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\scripts\git\verificar-integridade.ps1 -Mode Repository
```

Teste pontual: `.\mvnw.cmd "-Dtest=ServicoSuporteTest,SuporteHttpTest" test`.
Surefire gera resultados em `target/surefire-reports`; JaCoCo em
`target/site/jacoco/index.html` após `verify`.
Use clean verify para um relatório completo novo. Sem clean, resultados antigos
podem permanecer em target e o JaCoCo pode acumular execuções. Preserve a evidência
necessária antes da limpeza e não apague target enquanto a aplicação o utiliza.

Totais recentes: [checkpoint](../codex/contexto-e-arquitetura.md#checkpoint).
O target local pode pertencer a uma execução anterior: confira sua procedência.
A instalação sem auditoria automática não remove o npm audit obrigatório do CI.

Proteções do pipeline:

```powershell
$env:BASH_PATH = 'C:\Program Files\Git\bin\bash.exe'
node --test --test-concurrency=1 scripts/ci/protecoes-workflows.test.mjs scripts/git/verificar-integridade.test.mjs scripts/ci/testar-recuperacao-postgres.test.mjs
```

Os contratos de recuperação não iniciam um banco; o ensaio real é opt-in.
O teste de link simbólico depende de permissão do Windows; o CI Linux o executa.
Não desative controles para obter resultado verde.

## Organização

| Testes Java | Função |
| --- | --- |
| `<feature>/unitario` | Regras e componentes sem contexto Spring |
| `<feature>/integracao` | Segurança, persistência ou HTTP da funcionalidade |
| `migracao/h2` e `migracao/postgres` | Flyway e validação do schema |
| `smoke` | Inicialização, HTTP e fluxos que atravessam funcionalidades |
| `architecture` | Contratos estruturais e recursos |
| `suporte` | Utilitários de teste; diferente de `suporte/unitario`, que testa o canal de contato |

Surefire descobre classes `*Test` nos subpacotes, inclusive integrações.
Não há fase Failsafe separada. Cada classe deve explicar objetivamente seu papel.

JavaScript acompanha as features; logs estão em `portal/administracao/logs`.
Descoberta recursiva de `*.test.js`; fixtures HTTP compartilhadas ficam em
`src/test/js/suporte/ambiente-http.js`. Exemplo:
`node --test "src/test/js/reserva/*.test.js"`.

## Banco de teste

A maioria usa H2 isolado. O CI fornece PostgreSQL **16** descartável com
`TEST_POSTGRES_URL`, `TEST_POSTGRES_USERNAME` e `TEST_POSTGRES_PASSWORD`.
Configure esses valores somente para banco descartável: testes podem recriar
schema e dados. Nunca use o banco pessoal ou de produção.

`FlywayPostgresIntegrationTest` é ignorado sem a URL; paginação, concorrência
e `CirculacaoPermissoesHttpTest` podem usar esse banco quando informado.
H2 não comprova compatibilidade PostgreSQL; a execução local em PostgreSQL 18
também não substitui o CI em 16.

## O que cada evidência comprova

- Testes de negócio: resultado, recusa, estado e rollback conforme o cenário.
- HTTP: autorização, CSRF, erros e isolamento institucional.
- HTTP real: integridade da resposta, inclusive HTML completo.
- Node: lógica e transporte simulado; não comprova renderização no navegador.
- JaCoCo: linhas e decisões exercitadas; não mede desempenho ou ausência de bugs.
- Revisão visual: larguras, teclado, contraste, foco e comportamento das telas.

Os 51 testes do relatório acadêmico antigo e a avaliação de 485 Java/168 Node
de 26/11 são execuções históricas distintas. Não atribua a elas resultados atuais.

## Git e Verifly

Instale o hook por clone com `scripts/git/instalar-hooks.ps1`.
Antes de commitar, rode a barreira com `-Mode Staged`.
Não versione secrets, dumps, logs, gerados, uploads novos ou `node_modules`.

Verifly inspeciona o **SHA commitado com árvore limpa**. Doctor não aprova código.
Use checkout isolado para preservar documentos locais; não oculte arquivos nem
relaxe gates. PR deve informar mudança, testes, limites e recuperação.

## Engajamento (candidata 0.5.4)

`EngajamentoHttpTest` cobre permissões globais, CSRF, registros próprios e
falha da coleta. `EngajamentoPersistenciaTest` testa upgrade V16→V18,
concorrência, retenção, limpeza em lotes e fuso. As demais classes da pasta
`engajamento` verificam regras de visita e troca de conta entre abas.
`ColetaEngajamentoServiceTest` cobre pausa e retomada após falhas.
`RegistroNavegacaoEngajamentoTest` cobre sinais repetidos e logout simultâneo.
`CorpoHttpLimitadoTest` valida a leitura limitada usada pelo sinal de atividade
(1 KiB) e pelo suporte (32 KiB). A arquitetura impede HTTP de acessar
persistência diretamente e impede a circulação de depender da telemetria.

A matriz usa H2 por padrão. PostgreSQL é opcional e só aceita um banco
sintético exclusivo em localhost chamado `engajamento_testes`, usuário
`engajamento_teste`; requer porta definida pelo ensaio. Passe a propriedade
`-Dengajamento.teste.postgres=jdbc:postgresql://127.0.0.1:<porta>/engajamento_testes`.
Não apontar para o banco local de trabalho ou importar Auth.env. Sem essa
opção, os casos PostgreSQL são ignorados explicitamente; H2 sozinho não prova
compatibilidade operacional. Os dados e schemas do teste são sintéticos.

Preserve o JaCoCo acadêmico: nesta etapa os testes usaram `-Djacoco.skip=true`
em cópia temporária de fontes, sem compartilhar target com o IDE. Essa suíte
não atualiza os percentuais de cobertura publicados anteriormente.
