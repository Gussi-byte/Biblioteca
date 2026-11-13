# Workflow, qualidade e Git

## Bloqueio do deploy 0.5.0 e compatibilidade dos volumes

PR #54 integrada em `main`, merge `bf55717`. Execução `43512700940` aprovou
testes, publicação, scan e smoke da imagem, mas o preflight remoto recebeu
`Permission denied` ao criar arquivo em `/app/uploads`. O contêiner anterior não
foi interrompido; portal, galeria, login e cadastro continuaram HTTP 200 com HTML
completo. Produção permaneceu 0.4.3, embora as tags da imagem tenham sido promovidas.

Não repetir o deploy sem tratar o bloqueio. A preparação preserva o UID/GID da
aplicação existente e adiciona o grupo da raiz de uploads no preflight e runtime.
Sem contêiner anterior, usa o proprietário do mount. Não altera uploads nem
adiciona DAC_OVERRIDE. Um contêiner sem rede, com raiz somente leitura e
CHOWN/FOWNER/DAC_READ_SEARCH, monta uploads somente leitura e
prepara a raiz vazia de `biblioteca_logs` para esse UID/GID, modo 700. Diário
existente de outro proprietário bloqueia a execução; não fazer chown recursivo.
As capabilities adicionais existem somente nessa preparação descartável, nunca
no processo Java. DAC_READ_SEARCH permite somente conferir o volume privado
de outro dono antes de ajustar sua raiz vazia. A versão anterior é preservada sem alterar
sua configuração. O preflight também verifica leitura/escrita/travessia das
subpastas de uploads. Se houver permissões incompatíveis, bloqueia antes da troca;
investigar no servidor, sem abrir permissões globalmente para contornar a recusa.

Smoke Docker usa volumes sintéticos: verifica root, reproduz a recusa para root
sem capabilities em uploads de UID 10001, rejeita diário incompatível não vazio,
confere preservação de conteúdo/modo/proprietário e sobe a aplicação como 10001.
Nenhum teste acessa uploads ou banco reais. Essa cobertura depende do runner
Linux; Docker permanece indisponível localmente. A correção requer CI e revisão
da nova PR antes de integração; não reutilizar aprovação do SHA anterior.

As execuções `43515843501` e `43516953419` da PR #55 detectaram o reset do
volume de logs ainda vazio ao montar a aplicação: esperado 10001:10001:700,
recebido 0:0:755. Usar `volume-nocopy` em todas as montagens desse volume,
inclusive na preparação e preflight, para impedir a inicialização automática
pela imagem e preservar os metadados preparados. As recusas de diário
incompatível e escrita por root nos uploads sintéticos são testes negativos
esperados; não confundi-las com falha do gate. O gate exige ao final HTML
completo, metadados preservados e JSONL efetivamente gravado.

Após merge da PR #55 (`7a1991a`), a execução `43519217310` aprovou imagem e
smoke, mas o preflight remoto recusou subpastas incompatíveis antes da parada.
Diagnóstico somente leitura `43520877625`: raiz 1001:1001:775, cinco diretórios
0:0:755, 21 arquivos 0:0:644 e processo atual 0:0. Escolher apenas o dono da raiz
não representa essa árvore legada. Preservar a identidade existente e adicionar
somente o grupo da raiz permite atender às duas permissões, sem chown/chmod de
uploads nem DAC_OVERRIDE no Java. O diário vazio preparado para outro UID recebe
o novo dono somente após comprovação de vazio; diário não vazio continua bloqueado.

O CI testa duas inicializações completas: instalação nova sem root e árvore
legada com identidade root sem capabilities e grupo suplementar. Ambas exigem
HTML completo, JSONL gravado e conteúdo/modo/dono dos uploads preservados; a
legada também escreve em subpasta de root. `workflow_dispatch` com
`diagnostico_uploads=true` executa apenas metadados agregados e UID/GID; testes,
build e deploy são pulados. Não imprime nomes/conteúdo de uploads nem secrets.

## Preparação da release 0.5.0 — 13/11/2026

Versão escolhida pelo usuário após homologação da equipe. Branch temporária
`release/0.5.0`, criada na pasta principal sobre `develop` em `c24e241` (PR #53).
O CI desse merge, execução `43506498471`, foi aprovado. Não criar outra worktree
para esta publicação. POM, changelog do portal e histórico da release usam 0.5.0;
os textos apresentados às pessoas usam linguagem cotidiana, sem prometer abas
de gestão ainda não implementadas. Schema permanece V15.

Destino: PR de `release/0.5.0` para `main`. A abertura do PR não autoriza merge,
criação de tag nem deploy. Após publicação autorizada, conciliar `main` de volta
com `develop` e `feature/multibiblioteca` antes de remover a branch temporária.

O job `validar-imagem-pr` roda somente em PR para `main`, depois dos testes:
constrói e carrega uma imagem local no runner, sem push/login no GHCR e sem
secrets de produção; exige scan HIGH/CRITICAL com cobertura de SO/JAR e smoke
com PostgreSQL, uploads e diário isolados. A imagem candidata usa o SHA do PR;
não reutilizar esse resultado como aprovação do digest posteriormente publicado.
Em `main`, os gates de scan/smoke continuam obrigatórios sobre a imagem enviada
ao GHCR, antes de promover versão/latest e liberar o deploy.

O primeiro scan real do PR #54, execução `43509620466`, bloqueou o runtime
Alpine 3.24.3: `brotli-libs` 1.2.0-r1 (CVE-2026-111497, CRITICAL) e `libexpat`
2.9.0-r0 (CVE-2026-113351, CVE-2026-115506, CVE-2026-117610 e CVE-2026-118370,
HIGH). O JAR havia passado. O Dockerfile agora exige, nos repositórios da própria
base, `brotli-libs>=1.2.1-r0` e `libexpat>=2.10.0-r0`, atualizando apenas esses
pacotes já presentes e dependências necessárias. Build deve falhar se não houver
versão que satisfaça as restrições. Não misturar Alpine estável com edge/testing,
suprimir CVEs ou usar ignore-unfixed para contornar o resultado.
Repetir scan e smoke após a correção; lint não confirma instalação dos pacotes.
Referência: [gerenciamento de pacotes Alpine](https://docs.alpinelinux.org/user-handbook/0.1a/Working/apk.html).

Rollback identificado nos logs da última implantação aprovada, execução
`43279222087`, commit `9996d165cc061dc083723b68896c7457b7bb810d` (0.4.3):

```text
ghcr.io/gussi-byte/biblioteca@sha256:e92d8f8a4b0e4e8c31b0f5bc429b88697b538ec47ec96b84684a199a6357d7f3
```

O acesso anônimo ao registry não confirmou disponibilidade atual desse digest.
Não tratar o registro histórico como backup verificado. O workflow mantém o
contêiner anterior parado e renomeado até validar startup/Flyway; o fallback
restaura sua configuração original. Conferir o estado efetivo antes da troca.
Não gerar backup local neste lote. Não há migration nova; dump remoto só deve
ser exigido pelo workflow se houver baseline/migration pendente no servidor.

Os nomes de todos os secrets exigidos, inclusive `PORTAL_ADMIN_IDS`, constam
no GitHub. Isso não verifica seus valores nem quais IDs existem no banco remoto.
IDs vazios continuam negando acesso à administração; não ampliar permissão para
contornar falha de configuração. Não imprimir ou versionar valores.

Docker não está instalado localmente. A aprovação real da imagem deve vir do
novo job do PR; não inferir sucesso a partir de lint ou mocks do shell.

Preparação local validada: `clean verify` com 353 testes contabilizados, zero
falhas/erros e um skip PostgreSQL; 122 testes JS; 14 bundles CSS; actionlint,
ShellCheck e barreira de integridade aprovados. O JAR 0.5.0 contém os recursos
filtrados com a versão correta, changelog e bundle administrativo. Verifly e CI
devem aprovar o commit final; aprovação anterior não libera esta preparação.

Checkpoint de 13/11/2026: central administrativa e observabilidade integradas
em `develop` pelo PR #52, merge `f587b75`. O Verifly aprovou o head `6c1f4da`
na execução `20261113T201807Z-c868ab08`; o merge tem conteúdo idêntico.
CI pós-merge `43501876169`, tentativa 2, aprovado. A primeira tentativa falhou
antes dos testes por indisponibilidade do parent Spring Boot 4.1.2 no Maven
Central; a consulta posterior retornou HTTP 200 e o rerun passou, sem mudar
versões. A causa externa específica não foi determinada.

## Diagnóstico e correção dos avisos — 13/11/2026

Branch de trabalho: `feature/multibiblioteca`, baseada em `f587b75`. Restam
somente essa branch, `develop` e `main`, locais e remotas. As branches concluídas
`release/0.4.3`, `hotfix/0.4.2` e `feature/observabilidade-portal` foram removidas
após confirmar sua integração. A worktree limpa `Biblioteca-release-0.4.3`,
contendo somente dependências e artefatos gerados ignorados, foi removida pelo
Git. `main` permanece na produção 0.4.3, em `9996d16`.

Origem dos 13 warnings Java(67109822): análise de nulabilidade do Eclipse/JDT
nas referências de métodos de `PainelLogsService` (6), `ResumoFalhasLogs` (5)
e `PainelLogsServiceTest` (2). A conversão do receptor e o desempacotamento de
`Long::sum` não satisfaziam os contratos inferidos pelo analisador. Isso não
comprova uma exceção em execução. Maven/javac não executa a mesma análise do IDE.

Reprodução com o compilador batch da extensão Java 1.58.0 e as preferências do
projeto no VS Code: 13 warnings antes, zero após lambdas explícitas. Não alterar
as preferências do editor, adicionar suppressions ou desativar a análise para
obter esse resultado. Os dois informativos Spring Boot eram recomendações
`EXTRACT_REQUEST_MAPPING_PARENT_PATH`: os controllers agora declaram o prefixo
em `@RequestMapping`, preservando os endereços e a autorização.

Diagnóstico final do patch: `clean verify` com 353 testes contabilizados,
zero falhas/erros e um skip PostgreSQL; 122 testes JavaScript; 14 bundles CSS
compilados/verificados; `git fsck --full` sem erros, somente objetos dangling.
Os 63 testes direcionados anteriores também passaram, incluindo endpoints,
autorização, ordenação, contagens e arquitetura. Sem dependência, migration,
alteração visual ou nova versão de release neste patch. O PostgreSQL real e
o SHA final devem ser conferidos novamente no CI/Verifly do novo PR.

Aguardar a homologação da equipe antes de preparar PR para `main` e deploy.
Docker não está disponível localmente; scan e smoke da imagem continuam sendo
gates do fluxo de publicação. Não substituir a inspeção do novo SHA por uma
aprovação anterior nem gerar backup para contornar gate.

## Revisão pré-deploy inicial — histórico de 13/11/2026

Base da revisão inicial: `develop`, HEAD `da2579ca73afe299dad834b1b9d4a3555e61a1b2`,
com alterações locais preservadas e dois commits atrás de `origin/develop`.
As referências remotas são as disponíveis localmente; não foi executado fetch.
O POM local ainda declara `0.4.2`, enquanto `origin/main` declara `0.4.3`.
Na integração autorizada posterior, `git fetch origin` confirmou a base e o
merge restaurou o POM `0.4.3`. A próxima versão de release ainda deve ser definida
antes da publicação; não recriar nem substituir tags existentes.

| Verificação | Resultado local |
| --- | --- |
| Java, integrações H2 e arquitetura | `clean verify`: 353 contabilizados, 352 executados sem falhas; um teste PostgreSQL não executado |
| JavaScript | 122 aprovados |
| Lightning CSS | 14 bundles compilados e verificados |
| Navegador com registros sintéticos | Chrome em 1440, 768, 390 e 320 px; sincronização, gráfico de uma hora, Traceid/Null e ausência de transbordamento confirmados |
| XSS no painel de logs | Payloads de imagem/SVG permaneceram texto; nenhum elemento injetado ou execução observada |
| Dependências npm | `npm audit`: nenhuma vulnerabilidade informada |
| Dependências do JAR | Trivy com base atualizada: 121 pacotes Java, nenhuma ocorrência HIGH/CRITICAL; não inclui o sistema operacional da imagem |
| Workflow e shell de CI | actionlint e ShellCheck aprovados |
| Integridade dos arquivos | barreira Repository aprovada em 763 arquivos; `git diff --check` sem erros |
| Objetos Git | `git fsck --full`: código zero; somente objetos dangling, sem evidência de corrupção de objetos |

Correções desta revisão: recuperação JSONL rejeita eventos incompletos, status
inválido, duração negativa/não finita e Traceid malformado; linhas rejeitadas
incrementam o contador de falhas sem impedir a recuperação das válidas.
Teste de regressão usa `@TempDir`. `logs` foi excluído do contexto Docker;
descrições longas receberam quebra de linha e uma regra CSS sem consumidor foi
removida. Nenhum dado real, schema, permissão de conta ou segredo foi alterado.

Primeira tentativa Verifly sem backup: run `20261113T200653Z-4140bf18`, bloqueado porque a
worktree da Biblioteca está suja. Isso não é aprovação do código nem falha dos
testes: repetir `Inspect` após commit autorizado e worktree limpa, sobre o SHA
final. Não descartar alterações para liberar o gate.

Pendências antes de produção: PostgreSQL real no CI; build, scan do sistema
operacional e smoke da imagem Docker com as restrições de runtime; inspeção
Verifly do commit final; revisão de integração e configuração de produção.
Docker não está disponível neste ambiente. O teste de cookies usa HTTP local
com flags de produção e não comprova a configuração do proxy remoto.
As verificações de navegador usam dados sintéticos e não substituem homologação
manual dos fluxos OAuth e dos dispositivos reais. Não foi executado teste de
carga nem ataque contra produção.

## Refinamento local após a publicação da 0.4.3 — 12/11/2026

Produção em `main` no SHA `9996d165cc061dc083723b68896c7457b7bb810d`,
pipeline `43279222087` aprovado. Portal, galeria, login e cadastro retornaram
HTTP 200 com HTML completo. Administração e `PORTAL_ADMIN_IDS` não entraram
nessa publicação; continuam no lote local, junto ao refinamento abaixo.

Base CSS idêntica de login/cadastro centralizada em `components/autenticacao`,
preservando os hashes SHA-256 dos bundles. Avatar usa uma rotina compartilhada
para carregamento, iniciais e edição, sem registrar listeners repetidos.
Atributos globais resolvem a conta uma vez; filtro/controller preservam suas
barreiras. Validação de mês no serviço de relatório usa `IllegalArgumentException`,
traduzida para HTTP 400 pelo tratamento web existente.

Validação deste refinamento: `clean verify` com 329 testes Java, zero falhas e
erros, um skip PostgreSQL; 108 testes JavaScript; 14 bundles CSS verificados;
barreira Repository em 728 arquivos. Testes novos cobrem consulta única,
visitante/conta inativa/cargo institucional, rejeição de mês antes da persistência
e atualização/remoção de avatar sem duplicar listeners. Sem migration nova.

O código administrativo/refinamento ainda não foi commitado, publicado ou
aprovado por nova inspeção Verifly. A worktree principal permanece baseada no
`develop` anterior à release; conferir e conciliar a base antes da integração,
preservando as mudanças locais e a exclusão documental feita pelo usuário.
Ciclos entre módulos Java e divisão de componentes maiores exigem lote próprio;
não remover relações de domínio nem alterar schema apenas para silenciar o grafo.

## Preparação da release 0.4.3 — 12/11/2026

Checkout isolado `release/0.4.3`, baseado em `develop` no commit `da2579c`.
Inclui a conta central, navegação responsiva, filtros móveis, cards compactos,
foto global no portal e remoção somente do vínculo institucional. Schema V15.
Não inclui abas/relatórios administrativos, `PORTAL_ADMIN_IDS`, agente Java,
Alloy nem configuração de observabilidade em produção. O trabalho administrativo
não commitado permanece na worktree de desenvolvimento, sem descarte.

Versão do POM e changelog atualizados. A integração em `main` deve passar por
PR, CI PostgreSQL e inspeção do SHA final pelo Verifly. O workflow em `main`
publica e implanta a imagem do SHA; preparar este checkout não comprova deploy.

Validação local da preparação: `clean verify` com 315 testes Java, zero falhas
e erros, um skip PostgreSQL por ausência de ambiente; 106 testes JavaScript;
13 bundles CSS compilados/verificados e barreira Repository em 706 arquivos.
O JAR `target/library-demo-0.4.3.jar` foi gerado. CI PostgreSQL e inspeção do
commit final continuam como gates antes da publicação.

## Checkpoint vigente — 10/11/2026

O lote atual segue em `feature/multibiblioteca`, sobre `develop` em `4c30a08`,
para integração por PR exclusivamente em `develop`. Sem nova versão, tag,
release ou deploy. O deploy do workflow ocorre somente em `main`.

O lote reúne login central sem vínculo automático, retorno da biblioteca ao
portal preservando sessão, remoção somente do vínculo institucional, foto
global editável no portal e responsividade com menu, filtros móveis e cards
compactos. A revisão visual foi feita incrementalmente pelo usuário; filtros
reduzidos e modo compacto ainda admitem refinamento visual posterior.

As seções datadas abaixo descrevem evidências históricas, não o estado atual
de autenticação, branches ou aprovação do Verifly. Cada inspeção deve usar o
SHA novo, com worktree limpa; não reutilizar aprovação de release anterior.

Gate local deste lote: `clean verify` aprovado (315 testes contabilizados,
zero falhas/erros e um skip PostgreSQL por ausência de ambiente), 106 testes
JavaScript aprovados, 13 bundles Lightning CSS compilados/verificados,
barreira Repository aprovada em 708 arquivos e `git diff --check` sem erros.
`git fsck --full` terminou com código zero, apenas objetos dangling. CI com
PostgreSQL e inspeção Verifly do commit final ainda devem ser confirmados.

## Fluxo por tarefa

Checkpoint local de 11/11/2026: relatório global do portal, sem commit, push,
release ou nova migration. `clean verify` aprovado: 323 testes contabilizados,
zero falhas/erros e um skip PostgreSQL por ausência de ambiente local; 106
testes JavaScript e 14 bundles CSS aprovados. Testes do relatório verificam
autorização global independente de cargo local, conta desativada, datas,
agregações, distribuição e taxas. Revisão visual e PostgreSQL real continuam
pendentes. Grafana não foi instalado/configurado por este lote.

Os avisos JDT de nulabilidade nas referências de métodos dos gráficos e da
autorização foram tratados com lambdas explícitas. Propriedades lidas por
`@Value`/`@Scheduled` têm metadados adicionais para o editor; não remover o
agendamento nem desativar validações apenas para silenciar avisos.

1. **Confirmar:** cwd, branch, status, pedido e autorização.
2. **Investigar:** consumidores, dados, testes e riscos.
3. **Delimitar:** menor lote verificável.
4. **Implementar:** preservar contratos e mudanças do usuário.
5. **Validar:** teste próximo, diff, suíte, visual e barreira.
6. **Registrar:** resultado, limitações e recuperação.
7. **Integrar:** commit, push, PR, merge e deploy somente quando autorizados.

Não misturar migration, refactor mecânico e feature sem necessidade comprovada.

## Matriz de validação

| Mudança | Evidência mínima |
| --- | --- |
| domínio/aplicação | comportamento, erro e transação |
| endpoint/autorização | permitido, negado e isolamento |
| autenticação | sucesso, falha, limite e privacidade |
| upload | bytes, formato falso, dimensão e recodificação |
| JavaScript | teste em `src/test/js` e imports válidos |
| CSS/HTML | build, arquitetura, rotas e visual |
| migration | banco vazio, upgrade, backfill e recovery |
| configuração | default seguro e produção |
| segurança | controle e caminho legítimo equivalente |

Comandos de gate:

```powershell
npm run build:css
npm run check:css
npm run test:js
mvn.cmd clean verify
git diff --check
powershell.exe -NoProfile -ExecutionPolicy Bypass `
  -File .\scripts\git\verificar-integridade.ps1 -Mode Repository
```

## Branches

```text
feature/*, fix/* ou refactor/* → develop → main
hotfix/* → main → develop
```

Não criar branch sem autorização. Antes de sincronizar:

- `git fetch`;
- comparar histórico local/remoto;
- confirmar worktree;
- evitar `pull` sobre mudanças locais não avaliadas;
- não excluir branch antes de confirmar que o SHA foi absorvido.

Checkpoint de 06/11/2026: branch `feature/multibiblioteca`, com upstream de mesmo
nome. A base anterior ao lote é `2e854a2`; confirmar o HEAD e a divergência antes
de qualquer integração. Não reaplicar instruções de branches já encerradas.

## Commits

Conventional Commits e uma mudança lógica:

```text
feat(biblioteca): adiciona seleção institucional
fix(reserva): bloqueia ação de vínculo suspenso
refactor(frontend): organiza templates por contexto
test(flyway): cobre backfill
docs: consolida documentação
ci(deploy): valida schema remoto
```

Antes do commit:

1. revisar status e diff;
2. executar testes proporcionais;
3. preparar somente o lote;
4. excluir secrets, dumps, backups e gerados;
5. executar barreira staged;
6. registrar validação visual quando necessária.

Hook:

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass `
  -File .\scripts\git\instalar-hooks.ps1
```

A barreira bloqueia; não repara. `--no-verify` exige inspeção e justificativa.

## Checkpoints

Criar antes de migration, dependência, refactor amplo, manutenção de disco ou
operação destrutiva, e ao concluir unidade lógica.

Checkpoint confiável contém:

- commit pequeno, quando autorizado;
- testes e integridade aprovados;
- branch, SHA e pendências registrados;
- remoto atualizado, quando autorizado;
- cópia externa com hash para estado crítico;
- dump restaurável antes de transformação de dados.

Não copiar `.git` para fabricar checkpoint.

## Verifly

Verifly aprova SHA, não worktree:

1. testes e barreira local;
2. commit autorizado;
3. worktree limpa;
4. inspeção do SHA;
5. correção rastreável em caso de falha;
6. push autorizado.

Falha de configuração do Verifly não reprova automaticamente o código. Não
gerar backup no mesmo volume apenas para obter status verde.

No diagnóstico histórico de 06/11/2026, `Doctor` identificou alteração preexistente
em `C:\Pasta_programador\Verifly\AGENTS.md`; ela foi preservada. O destino de
backup configurado também fica em C:, o mesmo volume do projeto. Não criar
backup nem alterar essas regras para obter aprovação. A worktree do projeto
precisa estar limpa após o commit; repetir inspeção depois de resolver a
pendência do próprio Verifly. Um `Doctor` executado não equivale a um `Inspect`
aprovado. O adaptador ainda chama `mvnw.cmd`, sujeito à limitação Windows
documentada em contexto-e-arquitetura; não substituir essa etapa por texto de
sucesso ou reaproveitar uma aprovação de outro SHA.

## Evidências do checkpoint de 06/11/2026

| Verificação | Resultado local |
| --- | --- |
| `mvn.cmd clean verify` | 309 testes contabilizados; zero falhas/erros; um teste PostgreSQL ignorado por ausência de ambiente |
| `npm run test:js` | 98 testes aprovados |
| Lightning CSS | 13 bundles compilados/verificados |
| barreira Repository | aprovada, 692 arquivos antes da consolidação documental |
| `git fsck --full` | exit 0; apenas objetos dangling, sem erro de integridade |
| `npm audit --json` | zero vulnerabilidades informadas |
| Verifly Doctor | configuração e Git legíveis; pendências de worktrees e destino de backup no mesmo volume |

Artefato Java gerado: `target/library-demo-0.3.1.jar`; não versionar. Os testes
usaram dados sintéticos e bancos isolados. Avisos de chave Remember-Me temporária
pertencem ao perfil de testes; produção continua exigindo chave externa estável.
Detalhes de cobertura e lacunas estão em `seguranca-e-recuperacao.md`.

Release não liberada por esse resultado: ainda requer inspeção válida do SHA,
CI PostgreSQL, revisão das dependências Java/imagem e aprovação da integração.

## Pull request

PR pequena informa:

- objetivo e problema;
- solução e arquivos relevantes;
- testes e validação visual;
- riscos, limitações e pendências;
- migration, backfill, backup e recuperação quando houver banco.

Fluxo normal: feature para `develop`; release de `develop` para `main`. CI deve
estar verde antes do merge.

## Release e deploy

### Preparação de 0.4.1

Versão solicitada em 06/11/2026. Escopo: galeria pública, filtros locais,
paginação de 12 cards, modal, shell compartilhado do portal, changelog/rodapé
com versão global e devoluções mensais sem apagar histórico. Não anunciar
criação/aprovação de bibliotecas, convites privados, distância ou aberto/fechado
como recursos entregues.

`pom.xml` é a fonte da versão. `application.properties` é filtrado pelo Maven
para o runtime e o User-Agent padrão da Open Library; templates exibem
`versaoAplicacao`, sem fallback de versão fixa. A chave de visualização do
changelog permanece `portal.changelog.ultima-versao`; a mudança de versão deve
exibir as novidades uma vez, sem apagar o armazenamento do usuário.

Artefato esperado: `target/library-demo-0.4.1.jar`. Não versionar JAR, bundles,
logs, credenciais ou estado do Verifly. Schema permanece V15. CI e Docker leem o
POM; não é necessário fixar a versão no YAML. A imagem recebe tags de versão e
SHA; a implantação usa SHA. Antes do merge para `main`, registrar SHA/digest da
imagem anterior como rollback da aplicação e validar recuperação de dados.

Pendências do diagnóstico anterior continuam válidas: Verifly sem aprovação,
PostgreSQL local não executado e SCA Java/imagem a completar. Nenhuma tag,
release remota, PR ou implantação é comprovada apenas por preparar este lote.

Validação da preparação: `clean verify` concluído com 309 testes Java, zero
falhas/erros e um skip PostgreSQL; 99 testes JavaScript aprovados após incluir
a regressão de exibição única do changelog 0.4.1. CSS e barreira Repository
aprovados. O JAR foi aberto e conferido: versão `0.4.1`, User-Agent atualizado,
template da galeria e bundle CSS presentes. SHA-256 deste artefato local:
`41732e1354c93b9651920015e65fa746d8e0faab81d3d3099c95427ade77b04d`.
Esse hash não identifica uma imagem publicada nem substitui a aprovação do SHA
Git pelo Verifly. GitHub CLI autenticado na verificação local; confirmar de novo
antes de mutações remotas.

1. sincronizar e revisar `develop`;
2. PR para `main`;
3. repetir gates;
4. publicar imagem imutável;
5. gerar backup se houver migration pendente;
6. implantar;
7. validar startup, Flyway e saúde;
8. preservar logs e restaurar aplicação anterior em falha.

Rollback da imagem não é rollback do banco. Nunca improvisar correção destrutiva
no servidor.

## Documentação

Atualize o guia definitivo no mesmo lote. Evite checkpoint datado após a decisão
ser incorporada. Não registre segredo, dado pessoal ou caminho externo efêmero
como requisito permanente.
