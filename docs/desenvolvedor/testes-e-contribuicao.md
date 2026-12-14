# Testes e contribuição

## Ferramentas

| Ferramenta | Uso |
| --- | --- |
| JUnit e Spring Test | Regras, integração HTTP, segurança e contexto Spring |
| Mockito | Substituir colaboradores nos testes isolados |
| H2 / PostgreSQL descartável | Persistência e migrations |
| Maven Surefire | Executar classes Java *Test |
| JaCoCo | Relatório de linhas e ramificações exercitadas |
| Node test runner | Executar módulos JavaScript *.test.js |
| Lightning CSS | Compilar e conferir os bundles |
| GitHub Actions | Repetir os gates de integração e publicação |

As dependências estão em [pom.xml](../../pom.xml) e
os comandos de frontend em [package.json](../../package.json).
Não é preciso instalar JUnit ou JaCoCo separadamente.

## Executar testes

Com os [requisitos locais](Guia_Dev.md) instalados e o CSS compilado:

```powershell
npm.cmd run test:js
.\mvnw.cmd "-Dtest=ServicoSuporteTest,SuporteHttpTest" test
node --test "src/test/js/reserva/*.test.js"
```

Os dois últimos comandos são exemplos de execução dirigida.
Para validar o conjunto e gerar uma cobertura nova:

```powershell
npm.cmd ci --ignore-scripts --no-audit --no-fund
npm.cmd run build:css
npm.cmd run check:css
npm.cmd run test:js
.\mvnw.cmd -B -ntp "-Dspring.config.import=" clean verify
git diff --check
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\scripts\git\verificar-integridade.ps1 -Mode Repository
```

Preserve relatórios necessários antes de clean; resultados antigos em target
podem se misturar com uma execução sem limpeza.
Não use banco real nos testes. O argumento spring.config.import vazio evita
carregar o arquivo local de ambiente. Com a aplicação ativa ou relatórios a
preservar, execute a validação em outro checkout, sem copiar Auth.env ou uploads.

## Encontrar e acrescentar cenários

| Local | Tipo de teste |
| --- | --- |
| src/test/java, por funcionalidade, unitario | Regras e componentes isolados |
| src/test/java, por funcionalidade, integracao | HTTP, segurança e persistência |
| migracao/h2 e migracao/postgres | Migrações e schema |
| smoke | Inicialização e fluxos entre funcionalidades |
| architecture | Contratos estruturais e recursos |
| src/test/js, por funcionalidade | Módulos JavaScript |

Surefire descobre classes *Test nos subpacotes; não há fase Failsafe separada.
Node descobre arquivos *.test.js recursivamente.

Use um caso existente da mesma área como referência.
Prepare dados sintéticos, execute o comportamento e confira resultado e estado.
Para um bug, acrescente um cenário que reproduza a falha.
No HTTP, considere usuário autorizado/recusado, CSRF e biblioteca correta.
Nos módulos, isole DOM/rede/relógio para não contaminar outros testes.

## Contextos e fixtures

ApplicationContextTest verifica inicialização, schema e cabeçalhos. Os fluxos
ficam em classes por comportamento: AutenticacaoContaHttpTest,
InterfacePortalHttpTest, VinculosCirculacaoHttpTest, AcervoAdministracaoFluxoHttpTest
e GestaoUsuariosFluxoHttpTest. Para executar uma delas:

```powershell
.\mvnw.cmd "-Dtest=AcervoAdministracaoFluxoHttpTest" test
```

Essas classes herdam ContextoAplicacaoHttp e reutilizam o mesmo contexto real.
A base concentra configuração e sessão HTTP; cada classe injeta só os serviços
que usa. Seu pool serial tem máximo de duas conexões e mínimo ocioso zero.
Não aplique esse tamanho automaticamente aos testes de concorrência.

Cada cenário mantém sua transação ou limpeza em finally. Testes de commit/rollback
real não devem ganhar uma transação externa apenas para facilitar a limpeza.
A configuração compartilhada desativa tarefas periódicas só nesse contexto;
serviços chamados diretamente continuam reais. Testes próprios de agendamento,
engajamento e integração usam suas configurações específicas.

Classes com contextos PostgreSQL próprios devem encerrá-los após o uso com
DirtiesContext AFTER_CLASS; não feche o contexto compartilhado a cada método.

## PostgreSQL de teste

H2 não substitui a validação PostgreSQL.
TEST_POSTGRES_URL, TEST_POSTGRES_USERNAME e TEST_POSTGRES_PASSWORD habilitam
os casos condicionais e devem apontar exclusivamente para banco descartável:
os testes podem recriar dados e schema. O CI prepara esse banco automaticamente.

Configure essas variáveis no mesmo processo que executará Maven.
Registre skips e seus motivos; um teste ignorado não foi aprovado.
O endereço deve usar localhost ou 127.0.0.1, porta explícita e banco
`biblioteca_test`, com usuário `biblioteca_test` e senha definida (pode ser
vazia em cluster local configurado para isso). URLs externas ou com parâmetros
são recusadas antes da conexão.

A suíte de engajamento usa as mesmas variáveis e descarta seus schemas após
cada cenário. No CI, `TEST_POSTGRES_REQUIRED=true` faz a execução falhar se
essa configuração faltar; localmente, sem opt-in, as variantes PostgreSQL
são ignoradas. Não é mais necessário informar `engajamento.teste.postgres`.

## Scripts de integração e recuperação

Os contratos dos workflows e a barreira de integridade também têm testes:

```powershell
node --test scripts/ci/protecoes-workflows.test.mjs scripts/git/verificar-integridade.test.mjs scripts/ci/testar-recuperacao-postgres.test.mjs
```

Esses contratos exigem Bash. No Windows, use Git Bash no PATH ou configure
BASH_PATH com o caminho de bash.exe antes do comando. Um skip por falta de
permissão para criar links simbólicos precisa ser conferido no CI Linux.

O teste de contrato não executa dump/restore. O ensaio real tem comando e
alcance próprios em [banco e deploy](banco-e-deploy.md#testar-recuperação-sem-usar-o-banco-da-aplicação).
No CI, ele é obrigatório e publica somente o resumo, sem dump ou credenciais.

## Ler os resultados

- target/surefire-reports: relatórios XML/texto por classe, com falhas e skips.
- target/site/jacoco/index.html: cobertura por pacote/classe, com linhas e
  ramificações cobertas ou pendentes.
- Terminal Node: resultado por cenário JavaScript.
- Checks da PR no GitHub: resultados e artefatos dos jobs remotos.

JaCoCo indica código exercitado; não comprova ausência de bugs ou desempenho.
Node usa ambiente simulado; aparência, teclado e interação precisam de navegador.
Use a evidência da execução da própria mudança, sem somar resultados antigos.

## Contribuir

Confira branch e diff, preserve mudanças preexistentes e separe commits por função.
Abra PR para develop com título objetivo, bullets dos incrementos e validação.
Main dispara deploy e recebe uma PR posterior, após revisão e CI.
A instalação sem auditoria automática não substitui o npm audit do CI.

Contratos de integridade, Verifly e publicação:
[workflow do Codex](../codex/workflow-qualidade-git.md).
