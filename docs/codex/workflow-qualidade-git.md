# Workflow, qualidade e Git

## Validação

Começar pelo teste do componente, depois executar a barreira do lote:

```powershell
npm.cmd run build:css
npm.cmd run check:css
npm.cmd run test:js
.\mvnw.cmd clean verify
git diff --check
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\scripts\git\verificar-integridade.ps1 -Mode Repository
```

Para os scripts de CI: `node --test scripts/ci/protecoes-workflows.test.mjs scripts/git/verificar-integridade.test.mjs`.
No Windows há caso de symlink condicionado a permissão; Linux deve exercê-lo.
ShellCheck/actionlint/Bash validam scripts/workflow quando disponíveis;
não substituem smoke real. JavaScript usa Node, não browser.
Não repetir suíte completa por mudança exclusivamente textual sem motivo;
conferir links, referências, encoding e integridade da documentação.

| Mudança | Evidência exigida |
| --- | --- |
| Domínio/aplicação | Sucesso, erro, transação e concorrência relevante |
| Endpoint | Acesso permitido/negado, CSRF e isolamento institucional |
| Sessão/identidade | Revogação, nova request, troca de auth, cookies e caminhos legítimos |
| Arquivos/uploads | Conteúdo real, limite, dimensão, contenção e recodificação |
| HTML/CSS | Bundles, testes de arquitetura, HTTP real onde necessário e visual |
| JS assíncrono | Inicialização única, abort/stale, erro e sincronização |
| Migration | PostgreSQL vazio, upgrade/backfill e restauração |
| CI/runtime | Guards, cobertura dos scanners e smokes novo/legado |

Resultados atuais ficam no [checkpoint](contexto-e-arquitetura.md#checkpoint).
Aprovação antiga não cobre diff posterior.

## Git, revisão e Verifly

Fluxo normal: feature/fix/refactor → develop → main.
Hotfix: main → reintegração em develop/feature.
Não executar pull sobre worktree não avaliada nem excluir branches por nome.
Comparar ancestralidade/SHA local e remoto; manter main, develop e
feature/multibiblioteca conforme orientação atual do usuário.

Commit pequeno com Conventional Commits; separar refactor mecânico, mudança
funcional e infraestrutura quando puderem ser validados independentemente.
PR explica problema/resultante, testes, riscos, pendências e recuperação.
Changelog usa linguagem cotidiana, sem prometer funcionalidades incompletas.

Instalar hook por clone com scripts/git/instalar-hooks.ps1; antes de commit
rodar verificar-integridade.ps1 -Mode Staged. Barreira não repara corrupção;
não usar --no-verify para esconder achado.
Secrets, dumps, backups, gerados e logs não entram no índice.

Verifly externo em C:\Pasta_programador\Verifly aprova **SHA**, não worktree:
testes/barreira → commit autorizado → árvore limpa → Inspect → evidência →
push/integração autorizados. Consultar os comandos do próprio projeto Verifly.
Doctor não equivale a Inspect; falha de configuração não é reprovação de código.
Inspeção sem backup não exige volume externo só por gerar evidência.
Backup continua sujeito à política de destino/armazenamento; não relaxar gates
ou produzir backup no mesmo volume para obter aprovação artificial.

Última aprovação histórica registrada: head 6c1f4da, execução
20261113T201807Z-c868ab08. É evidência histórica; não cobre a candidata 0.5.3.
Revalidar estado/configuração do Verifly; checkpoints antigos sobre AGENTS.md
sujo ou wrapper defeituoso não são diagnóstico atual.

## Organização e rastreabilidade dos testes Java

Manter package-by-feature em `src/test/java/com/library/demo`, com subpacotes
`unitario` e `integracao`. A classificação considera o ambiente exercitado:
testes isolados podem usar Mockito, transporte HTTP simulado ou diretório
temporário; integração inicializa o contexto Spring e exercita colaboradores
reais. Não deduzir HTTP real apenas do sufixo da classe: conferir o código.

Exceções com responsabilidade transversal: `migracao.h2` (V2–V16),
`migracao.postgres`, `smoke`, `architecture` e `suporte`.
`usuario.unitario.seguranca` reúne os contratos isolados de identidade e sessão.
`integracao.unitario` pertence ao domínio de integrações externas.

Preservar nomes de classes e métodos, asserções, fixtures, anotações e condições
de execução. Os testes de integração continuam no Surefire; não renomear para
`*IT` nem excluir da fase `test` apenas para organizar pastas. Antes de mover,
procurar referências qualificadas em imports, propriedades, reflexão e scripts.
O inspector `com.library.demo.smoke.ContadorConsultasIdentidade` é carregado
por propriedade Hibernate; manter o contrato ao reorganizar seu consumidor.

Para validar movimentações, comparar os casos individuais Surefire anteriores
e posteriores normalizando apenas o pacote, além de executar `clean verify`.
Guardar o mapa de movimentações fora do Git e não reescrever relatórios
históricos para aparentar que já usavam os pacotes atuais. Comentários devem
explicar comportamento e limites, sem prometer cobertura que não foi medida.

## Pipeline presente no código local

Fontes:
[deploy.yml](../../.github/workflows/deploy.yml),
[retencao-backups.yml](../../.github/workflows/retencao-backups.yml),
[Dockerfile](../../Dockerfile).
O quadro descreve o lote preparado; conferir o checkpoint para publicação.

| Fluxo | Disparo | Cobertura e acesso |
| --- | --- | --- |
| Testes do principal | Push/PR para develop/main; manual normal | Integridade, Temurin 27.0.1.1+4/Node 24, bytecode 26, CSS, JS, npm audit, Maven verify + PostgreSQL 16, Trivy JAR |
| Imagem candidata | PR para main | Build local, Trivy SO/JAR e dois smokes; sem publicar imagem ou acessar produção |
| Build/publicação | Main após testes, fora do diagnóstico | Publica SHA no GHCR, analisa e testa digest |
| Deploy | Main após imagem aprovada | SSH/SCP por chave; preflight, backup condicional, troca e rollback |
| Promoção | Após build e deploy aprovados | Confere revisão e promove o mesmo digest para versão/latest |
| Diagnóstico | Manual, opção diagnostico_uploads, somente main | Metadados de permissões/UID/GID; não deploy |
| Retenção | Cron diário 03:17 UTC ou manual em main | Remove candidatos expirados com mínimo preservado; não cria backup |

Push/PR/merge continuam sujeitos à autorização: não fazer merge em main para
experimentar o pipeline, pois essa branch dispara publicação. A exigência de
fingerprint foi retirada localmente por instrução explícita do usuário em
17/11/2026; o risco de identidade de host permanece aberto (A04).

Não criar workflows duplicados para cada verificação. Considerar custos,
checks/revisão e cancelamento antes de consolidar jobs.
A validação completa em push e PR pode duplicar trabalho, mas protege caminhos
diferentes; medir antes de retirar cobertura.

### Organização dos comandos remotos

O YAML coordena jobs, permissões, gatilhos e valores de ambiente. Os comandos
remotos ficam em `scripts/deploy/`: `implantar.sh`, `diagnosticar-uploads.sh`
e `reter-backups.sh`. A extração local de 17/11 mantém os IDs dos seis jobs
do principal, os checks existentes e o workflow de retenção separado.

`scripts/ci/preparar-script-remoto.mjs` lê somente esses três caminhos,
relativos ao próprio checkout; exige LF e recusa expressões GitHub no Bash.
Prepara um output multilinha com delimitadores aleatórios e heredoc literal:
a ação SSH fixada recebe texto e o servidor executa esse texto com Bash explícito.
Não usar `script_path` sem suporte da versão fixada, `eval`, interpolação de
secrets no código ou cópias de scripts no servidor. Configurações chegam pelo
`envs` já usado na ação; os diretórios usam `INFRA_DIRECTORY`, `UPLOAD_DIRECTORY`
e `BACKUP_DIRECTORY`. O helper não lê nem imprime valores de credenciais.

Testes sintéticos executam o mesmo transporte e os scripts de produção:
entrada inválida, baseline sem autorização, falha de backup/preflight,
rollback na inicialização/prontidão e caminho saudável. Docker e respostas
do banco são simulados; isso não substitui os dois smokes Docker do CI.

### Ref, SSH e permissões

Permissions globais contents:read; packages:write só nos jobs que publicam
ou promovem. Deploy continua packages:read. Actions de terceiros fixadas em SHA.
PRs constroem/testam dados sintéticos; nunca fornecer secrets SSH em
pull_request_target nem fazer checkout de código não confiável com credenciais.

[validar-ref-producao.sh](../../scripts/ci/validar-ref-producao.sh) exige main,
SHA válido e igualdade com a ponta de main consultada pela API.
Falha de API bloqueia conexão/promoção.
SSH/SCP usam a chave privada configurada, sem pinning do host no lote atual.
Não confundir autenticação do cliente com confirmação da identidade do servidor.
Não retirar os guards de revisão, concorrência, testes, prontidão ou rollback
com base na autorização específica de remoção da fingerprint.

Produção, diagnóstico e retenção compartilham concurrency biblioteca-producao,
sem cancelar execução em andamento. PRs substituídos podem ser cancelados.
A fila padrão do GitHub pode substituir execução pendente; não prometer
fila FIFO ilimitada. Guards YAML não impedem colaborador com escrita de
editar o próprio workflow: proteção/environment e chave mínima são pendências.

### Build, scan e promoção

Docker tem estágios Node/Lightning CSS, Maven e runtime Temurin.
JDK e JRE Temurin 27.0.1.1+4 têm tags e digests fixados para corrigir Java4Shell;
Node permanece em tag mutável. O gate `verificar-java.sh` confere a versão
efetiva no build, CI, smokes, preflight e contêiner iniciado. Deploy seleciona
**digest**, sem reconstruir no host. Não atualizar somente o Spring ou reiniciar
o mesmo contêiner esperando substituir a JVM embutida na imagem.
Ajustes mínimos apk de brotli/expat corrigiram CVEs; não removê-los sem provar
que a base nova já contém as versões corrigidas.

Cache BuildKit localmente configurado com backend GitHub Actions v2 e scope
`biblioteca-producao`. Somente o build de main exporta (`mode=max`); o PR
consulta esse scope, sem `cache-to` e sem secrets de produção. Não importar
scopes de PR no build de produção. O isolamento de refs do GitHub também se
aplica. Camadas intermediárias entram no cache; preservar `.dockerignore` e
nunca copiar credenciais/estado de runtime para estágios de build.
Importação/exportação têm timeout de dois minutos; falha ao exportar cache
é tolerada, mas build, scanners e smokes continuam obrigatórios. Sem cache,
o build continua completo. Primeiro uso é frio; comparar build frio/quente e
armazenamento antes de declarar redução de custo ou duração.

Trivy 0.76.2: JAR usa rootfs, não fs que o ignora; relatório deve conter
pacotes Java. Imagem deve conter cobertura de SO e JAR.
HIGH/CRITICAL, scanner falho ou relatório vazio bloqueiam; não ignorar
vulnerabilidades sem correção. Artefatos JSON de segurança: sete dias.

Desde 29/11/2026, `DOCKER_BUILD_RECORD_UPLOAD: "false"` no ambiente global
do workflow impede o envio automático de registros `.dockerbuild` tanto no PR
quanto na publicação. Esses registros podem conter URLs assinadas temporárias
de downloads do build. Preservar scans, smokes, cache e os relatórios Trivy;
a configuração não remove artefatos antigos já publicados.

Imagem SHA pode existir no registry mesmo reprovada. Tags estáveis só são
promovidas depois de deploy saudável em job separado; token SSH não ganha
packages:write. Falha da promoção posterior não desfaz automaticamente
contêiner saudável: investigar tags/SHA e retomar com revisão.

### Runtime e dados

[testar-runtime-docker.sh](../../scripts/ci/testar-runtime-docker.sh) usa dados
descartáveis com PostgreSQL e cobre instalação nova e permissões legadas.
Em produção, preflight de escrita ocorre **antes** de parar versão anterior.

Preservar UID/GID existente e acrescentar grupo da raiz de uploads; em
instalação nova usar dono do mount. Preparação isolada: network none, uploads
read-only, volume-nocopy e capabilities estritamente CHOWN/FOWNER/DAC_READ_SEARCH
para preparar raiz vazia dos logs/verificar ausência de dados de outro dono.
Sem chown/chmod recursivo. Diário não vazio de outro dono bloqueia operação.

Java: raiz read-only, cap-drop ALL, no-new-privileges, pids-limit 512,
tmpfs /tmp 256 MiB, volumes próprios e rotação Docker 3×10 MiB.
Não estão definidos limites CPU/RAM; não declarar processo não-root no legado.

Backup pré-Flyway é condicional a migration; validar a versão esperada do schema
(V16 no lote local de preferência por conta), sem baseline
automático. Baseline remoto exige entrada manual explícita e banco inspecionado.
Preservar contêiner anterior durante troca. Usar set -Ee para herdar trap ERR.
Após startup/Flyway, executar
[verificar-prontidao.sh](../../scripts/docker/verificar-prontidao.sh):
HTTP local em /portal, /portal/bibliotecas, /portal/suporte, /login e /cadastro, resposta íntegra
até </html>, sem instalar ferramenta adicional. Só então liberar recuperação
e remover o anterior. Não é teste de TLS/proxy ou todo fluxo autenticado.

Rollback da imagem preserva configuração anterior e **não reverte migration**.

### Retenção segura

Default 30 dias; manual dry_run=true; cron executa limpeza real.
Só primeiro nível, arquivo regular não vazio com nome estrito
biblioteca_pre_flyway_*.dump; ignorar links e nomes fora do padrão.
Preservar três mais recentes mesmo antigos; bloquear entrada inválida,
diretório raiz simbólico e falha de inventário.
Teste sintético lê o script versionado usado pelo workflow, sem cópia paralela.
Isso não cria backup periódico, cópia externa nem valida restauração.

## Contrato de release e SMTP 0.5.3

Quatro secrets são transmitidos apenas no deploy: SUPORTE_SMTP_USERNAME,
SUPORTE_SMTP_PASSWORD, SUPORTE_EMAIL_REMETENTE e SUPORTE_EMAIL_DESTINATARIO.
A senha presente habilita o canal, salvo override em vars.SUPORTE_EMAIL_HABILITADO.
Gmail/587/STARTTLS são padrões operacionais documentados; host, porta e TLS
podem ser ajustados por variables de Actions. Preflight exige todos os campos,
porta válida, autenticação e exatamente um modo TLS antes de qualquer Docker.
Não autentica SMTP; confirmar entrega após publicação com teste autorizado.

Docker recebe `-e NOME`, sem senha nos argumentos. Preservar heredoc literal,
mascaramento de secrets e ausência de shell tracing. Os testes sintéticos
conferem STARTTLS/TLS implícito, campos ausentes, entrada inválida, ausência
de senha na saída e nenhuma troca de contêiner em falhas de configuração.

A barreira de integridade também recusa senhas SMTP/datasource literais em
properties/YAML. Executar seu teste sintético, sem ler Auth.env.

Verifly pode usar o adaptador oficial com `-ProjectPath` apontando à worktree
limpa e `-ResultPath` externo. Preservar JSON v1, SHA e todos os gates; isso
não grava aprovação no dashboard. Não alterar configuração/gates para obter
uma aprovação artificial. Não criar backup sem pedido.

Tag/release estável somente no SHA de main aprovado e implantado. A preparação
usa commits revisáveis e PR → develop; main aguarda aprovação posterior.

## Auditoria consolidada — histórico de 15/11/2026

Preserva os resultados relevantes do relatório técnico de 15/11/2026,
agora distribuídos entre este guia, contexto e segurança.
Não é uma nova auditoria de produção realizada durante a edição dos MDs.

### Escopo e procedência

Base 0.4.3:
[9996d165cc061dc083723b68896c7457b7bb810d](https://github.com/Gussi-byte/Biblioteca/commit/9996d165cc061dc083723b68896c7457b7bb810d),
PR #51. Estado auditado 0.5.0:
[a5dee65311639b41fd544fda5f56f86131dfba9d](https://github.com/Gussi-byte/Biblioteca/commit/a5dee65311639b41fd544fda5f56f86131dfba9d).

[PR #52](https://github.com/Gussi-byte/Biblioteca/pull/52): administração/logs;
[#53](https://github.com/Gussi-byte/Biblioteca/pull/53): warnings/rotas;
[#54](https://github.com/Gussi-byte/Biblioteca/pull/54), bf55717: release/gates;
[#55](https://github.com/Gussi-byte/Biblioteca/pull/55), 7a1991a: volumes;
[#56](https://github.com/Gussi-byte/Biblioteca/pull/56), a5dee65: permissões legadas.

Diff: 100 arquivos, 5.385 inserções/518 exclusões; nenhuma migration.
Não houve nova declaração/upgrade de dependência Java de produção nem alteração
do package-lock no intervalo. Logback/Jackson já existentes sustentam diário;
scanners são ferramentas CI, não dependências da aplicação.
Cropper WebJar/libphonenumber já existiam. Grafana Java Agent/Alloy é externo.

Método: diff/histórico, CLI/API GitHub, timestamps de jobs/steps, artefatos,
hashes de arquivos, imports Java, busca de consumidores, testes isolados,
npm audit e Trivy. Sem carga/pentest, manipulação de produção ou valores de secrets.
759 arquivos rastreados no levantamento original; git fsck sem erro,
com dangling objects. Isso não certifica banco/uploads/servidor.

### Tempos medidos, não estimativas de fila

| Actions run | Cenário | Total | Jobs principais |
| --- | --- | --- | --- |
| [43278077491](https://github.com/Gussi-byte/Biblioteca/actions/runs/43278077491) | PR 0.4.3 | 134 s | Testes 130 s |
| [43279222087](https://github.com/Gussi-byte/Biblioteca/actions/runs/43279222087) | Main anterior | 329 s | Testes 139; build 112; deploy 69 |
| [43522106212](https://github.com/Gussi-byte/Biblioteca/actions/runs/43522106212) | PR #56 | 372 s | Testes 155; imagem 211 |
| [43523022587](https://github.com/Gussi-byte/Biblioteca/actions/runs/43523022587) | Main 0.5.0 | 447 s | Testes 137; build 219; deploy 83 |
| [43705855590](https://github.com/Gussi-byte/Biblioteca/actions/runs/43705855590) | Retenção 15/11 | 18 s | Job 14 |

Espera inicial típica observada: ~3 s, não dois minutos.
No último job de testes: Maven 58 s, scan JAR 41 s, serviço PostgreSQL 14 s,
demais etapas ~24 s. PR imagem: build 74 s, scan 57 s, smokes 54 s.
Main build: 64 s, scan 49 s, smokes 47 s; restante é preparação/publicação.

Main passou 329→447 s (+118 s, ~36%); PR 134→372 s (~178%).
Runners/cache/cobertura diferem, portanto não é benchmark causal.
O job novo de promoção ainda não foi medido remotamente.
A repetição pós-publicação valida digest real; não removê-la só por duração.

### Custos, tamanho e segurança das dependências

Em 15/11: 25 caches, 5.362.341.588 B (~4,99 GiB);
quatro bases Trivy usam ~79,2%; 15 caches Maven ~916 MB, dois npm ~7,9 MB.
Na auditoria não havia cache remoto BuildKit; o lote local de 17/11 o configura
com escrita só em main, ainda sem medição remota. Avaliar cache e refs obsoletas com
inventário antes de excluir; cancelamento de PR já preparado reduz desperdício.

JAR 79.344.640 B (~75,67 MiB); imagem reportada 312.485.888 B (~298,01 MiB);
PNG admin 1.891.564 B (~1,80 MiB). Não há artefatos equivalentes anteriores
para atribuir crescimento. Tamanho da imagem não mede RAM ou transferência.
Artefato dockerbuild ~141 KB/90 dias já existia; relatórios Trivy novos usam
sete dias. Não há fatura/quota consultada para estimar custo em dinheiro.

Reavaliação em 15/11: npm sem vulnerabilidades; JAR com 121 componentes Java
e zero HIGH/CRITICAL. Inventário publicado: 44 pacotes Alpine 3.24.3 + 121 Java,
zero HIGH/CRITICAL na base Trivy atualizada em 15/11 às 12:50:30Z.
Reavaliar SBOM não é puxar nova imagem, escanear host ou atestar zero risco.
Bases mutáveis e ausência de scan periódico continuam pendências.

### Achados e situação na auditoria histórica

P1: antes de aumentar exposição/publicações. P2: manutenção próxima.
P3: refatoração planejada. Nesta tabela histórica, “Local” significa o estado
de 15–17/11, antes das integrações posteriores; não é uma lista atual de bloqueios.
Para o estado atual, usar o checkpoint e os contratos acima.

| ID | Prioridade / evidência | Situação e verificação necessária |
| --- | --- | --- |
| A01 | P1 · API protected:false; regras/proteção 403 pelo plano | Externo: plano/política de PR e checks obrigatórios; não interpretar 403 como inventário completo de regras |
| A02 | P1 · Deploys competiam por contêiner/volume | Local: concurrency + SHA; validar concorrência/execução substituída no CI |
| A03 | P1 · Diagnóstico manual com chave de produção | Local: somente main/SHA; pendem environment e chave mínima externos |
| A04 | P1 · SSH/SCP sem host pinning | Risco aberto: exigência de fingerprint retirada localmente por pedido do usuário em 17/11; nenhuma proteção substituta foi implementada |
| A05 | P1 · Retenção podia envelhecer todos os dumps | Local: mínimo três/testes; backup periódico/externo/restore pendentes |
| A06 | P2 · Erro Logback externo marcava diário inválido | Local: só árvore do próprio appender; regressões de erro externo/real/aninhado |
| A07 | P2 · Perda/cobertura parcial pouco visível | Local: avisos de descarte/janela; totais históricos completos não implementados |
| A08 | P2 · Gráfico recalculava painel completo | Local: endpoint leve com contrato equivalente; manter API completa compatível |
| A09 | P2 · Identidade repetida em filtro/controller/model | Medido/corrigido local: 3→1 e 6→2 SELECTs; autorização por request preservada |
| A10 | P2 · Tags estáveis antes do deploy, prontidão sem HTTP | Local: promoção posterior + quatro rotas completas; CI remoto pendente |
| A11 | P2 · UID legado/ausência de limites CPU/RAM | Planejar migração de ownership e medir recursos; não retirar compatibilidade |
| A12 | P2 · Compose publica 5433 sem IP específico | Infra: usuário informa firewall fechado; confirmar consumidores antes de restringir bind |
| A13 | P2 · Cache/preparação pesada | Cache BuildKit local: main escreve, PR só lê; medir build frio/quente e espaço no CI antes de concluir ganho; pruning seletivo ainda em avaliação |
| A14 | P2 · Teste JS não cobria orquestrador | Local: fixture de ciclo/abort/sync; navegador E2E ainda pendente |
| A15 | P2 · Docs divergentes e cronologia repetida | Consolidação desta etapa; conferir links, configuração e limites |
| A16 | P2 · Develop/feature sem fechamento de main | Pendência Git: comparar/integrar com autorização antes de limpar branches |
| A17 | P3 · Sete módulos no mesmo ciclo de imports | Portas/consultas por caso; testes de arquitetura não provam DDD puro |
| A18 | P3 · Quatro grupos de imagens idênticas | Até 1.026.882 B removíveis só após mapa DB/URLs/fallback; não remover agora |
| A19 | P3 · PNG admin e overrides CSS | Otimização com validação visual e mapa de consumidores |
| A20 | P2 · Sem reavaliação periódica de CVEs publicadas | Planejar scan do inventário/digest com alerta, sem deploy implícito |

Dependências dinâmicas devem ser verificadas antes de remoção:
package-info tem nulabilidade, metadados Spring sustentam editor/agendamentos,
relatório standalone tem rota/fallback, uploads classpath têm fallback no
ConfiguracaoWeb e possíveis referências no banco. Duplicação de bytes não
prova que uma URL pode desaparecer.

### Sequência e critério de conclusão

1. Confirmar identidade SSH e decisões externas P1 (1–3 h de configuração,
   mais disponibilidade da infraestrutura/plano).
2. Revisar/integrar mitigações já locais em lotes coerentes:
   CI/armazenamento; diário; série; identidade; documentação.
   Preservar comportamento e testes; não fazer squash de causas diferentes
   sem justificativa. Validar/reverter cada lote independentemente.
3. Executar CI/PostgreSQL/scan/smokes e Verifly no SHA autorizado; depois PR/deploy.
4. Sincronizar branches antes de exclusões (estimativa 2–4 h com revisão).
5. Backup externo/restauração, UID/recursos, coleta de produção e CVEs periódicas:
   ações próprias com infraestrutura, sem bloqueios de acesso improvisados.
6. Medir o cache já preparado localmente; depois, consultas/arquitetura por módulo e assets
   (2–5 h com inspeção visual). Estimativas não são prazos garantidos.

Medições futuras precisam usar mesma revisão/carga/JVM/limites e registrar:
build frio/quente, startup, CPU, RSS/heap, disco, latência p95 e SQL.
Economia comprovada hoje é redução de consultas por request e cancelamento
possível de PR obsoleto; não há base para prometer percentual de CPU, RAM,
latência ou economia financeira.
