# Testes, Git e pipeline

## Planejar a validação

Leia os consumidores e riscos antes de escolher testes.
Comece pelos cenários afetados; execute a suíte/gates exigidos antes da integração.
Não crie testes que apenas repitam implementação de ajuste reversível trivial.
Mudanças de autorização, concorrência, migrations e descarte exigem regressões reais.

- Java: unitários, HTTP, integração e arquitetura por funcionalidade.
- PostgreSQL: schema vazio, upgrade, constraints e concorrência quando afetados.
- JavaScript: contratos de transporte, regras e comportamento dos componentes.
- CSS: build e check; navegador para layout, foco, temas e responsividade.
- Pipeline: contratos dos scripts e ensaio sintético quando mudar recuperação.

H2 não substitui PostgreSQL. Node não substitui navegador.
JaCoCo mede código exercitado, não qualidade global.
Informe skips e limites; não somar suítes sobrepostas ou execuções antigas.
Comandos de uso diário: [guia de testes](../desenvolvedor/testes-e-contribuicao.md).

## Critérios de teste por requisito

| Mudança | Evidência necessária |
| --- | --- |
| Regra de negócio | Resultado permitido, recusas e estado preservado na falha |
| Permissão/contexto | Usuário indevido, biblioteca diferente, CSRF e resposta sem vazamento |
| Escrita concorrente | Disputa real e ausência de duplicação/inconsistência |
| Migration | Banco vazio, upgrade e constraints no PostgreSQL descartável |
| Coleta/limpeza | Limites de lote/fila, expiração, falha e recuperação sem dados fictícios |
| UI/ES Modules | Contrato HTTP/DOM, estados, resposta antiga e liberação de recursos |
| CSS/responsividade | Build/check e inspeção das larguras/temas afetados |

Cada teste prepara cenário, executa uma ação e verifica o resultado observável.
Use relógio controlado e dados sintéticos; evite sleeps frágeis e dependência
da ordem de execução.
Mocks substituem fronteiras quando isso isola a regra; não podem esconder
precisamente a integração ou a concorrência que o teste pretende comprovar.

Para regressão, reproduza o bug antes da correção sempre que viável.
Cobertura é pista de lacunas: cenários de recusa, limites e isolamento importam
mais que testes que apenas chamam métodos para elevar o percentual.

## Organização e custo dos testes de integração

- Dividir uma suíte exige mapear cenários antes/depois e preservar asserts,
  anotações transacionais e limpeza. Não aumentar a contagem duplicando o mesmo
  caso nem trocar integração real por mock para reduzir tempo.
- Fluxos que exigem a mesma aplicação podem herdar ContextoAplicacaoHttp.
  A base contém apenas configuração e apoio HTTP; dependências de negócio e
  fixtures pertencem à classe que as usa. Não criar hierarquia por funcionalidade.
- O cache Spring depende da configuração efetiva. Confirmar contextos criados,
  pools retidos e tempo antes/depois: separar arquivos não deve multiplicar
  inicializações. Evitar overrides, propriedades e DirtiesContext por método sem
  necessidade demonstrada.
- O pool de duas conexões e mínimo ocioso zero da base atende cenários seriais;
  não reduzir globalmente pools de testes concorrentes nem serializar uma
  disputa no pool e interpretá-la como concorrência validada.
- Contextos PostgreSQL exclusivos de uma classe devem fechar após a classe.
  Preserve encerramento após falhas e teste os mesmos casos sem skips. Não
  alterar o pool ou max_connections operacional para resolver retenção de testes.
- Testes transacionais usam rollback; cenários de commit/rollback do caso de uso
  mantêm transações reais e compensação explícita. Não envolver estes últimos
  em uma transação de teste que esconda o comportamento verificado.
- spring.task.scheduling.enabled=false controla a autoconfiguração do Boot,
  mas não desliga sozinho EnableScheduling explícito. A configuração SemAgendamento
  remove o processador de Scheduled apenas da base de fluxos. Não levar essa
  configuração para produção ou compartilhá-la com testes que precisam dos jobs.
  EventListener de inicialização continua sendo um mecanismo distinto.
- Sondas de tempo/contextos/pools são artefatos locais temporários. Não publicar
  listeners ou assertions de diagnóstico sem um contrato duradouro. Uma execução
  não comprova ganho de latência; separar tempo Maven, inicialização e testes,
  registrando condições diferentes de compilação e aquecimento.
- Ao alternar versões na cópia isolada, confirme recompilação e contagem real
  dos casos. Timestamps restaurados podem manter bytecode antigo. Limpe somente
  a saída compilada da cópia própria e preserve os relatórios antes de repetir.

## Integridade e preparação

Preserve a worktree e seus relatórios. Quando clean verify apagaria evidências
ou conflitaria com aplicação ativa, use checkout isolado com os arquivos do lote.
Não copie Auth.env, dumps ou dados reais para o ensaio.

Confira diff, UTF-8, marcadores de conflito, referências e assets.
Execute scripts/git/verificar-integridade.ps1 em modo Repository e, antes do
commit, Staged. Mantenha hooks ativos. Investigue erro de integridade;
não regenere em massa arquivos do usuário.

Na fronteira Git/PowerShell, capture nomes como bytes UTF-8 estritos e use NUL
para delimitar as listagens. Não dependa da página de código do console nem
divida nomes por linhas. A raiz e os caminhos devem ser tratados literalmente.
Falha do Git ou saída inválida bloqueiam a verificação; nunca viram lista vazia
aprovada. Preserve o hash dos legados, a lista de proibições e a separação entre
índice e worktree. Valide essa fronteira sob PowerShell 5/7 e captura Node/pipes
com nomes acentuados, hash adulterado, caminho proibido e texto UTF-8 inválido.

Use allowlist de caminhos no staging. Confira conteúdo e blobs que serão
comitados, incluindo exclusões e arquivos novos.
git fsck é verificação complementar quando houver risco de corrupção;
não comprova semântica ou funcionamento.

## Limpeza local e cópias de recuperação

- Inventarie origem, consumidores, tamanho, mudanças e arquivos ignorados. Use alvos absolutos dentro do workspace; recuse links/reparse points. Compare o estado antes/depois. Ignorado não significa descartável; não use prune/gc ou exclusão de dados de runtime como limpeza.
- Antes de descartar clone, confira refs, objetos, worktrees, alternates e dados não comitados. `git -C` pode encontrar o repo pai: confira a raiz ou use `--git-dir` explícito. Exija fsck completo e grafo de cada ref; refs recriadas não comprovam objetos íntegros. Diferencie dangling, ausência e corrupção.
- Recupere metadados em cópia privada isolada, sem config/hooks/reflogs/index antigos; use refs e SHAs comprovados, objetos opacos e proveniência. Não extrair blobs privados, dumps ou segredos; não mascarar perda com shallow/alternates ou diretórios vazios.
- Valide bundle completo em repositório vazio sem checkout, alternates, fetch remoto ou dependência do repo pai. Bundle preserva histórico Git, não trabalho não comitado nem dados de runtime. Preserve originais enquanto houver dados locais sem revisão. Inventários e evidências locais não entram no produto.

## Commits, PR e revisão

Integração em `develop`; publicação por PR para `main`. Confira branch de trabalho e refs reais antes de agir.
Não criar estado de branches, versão ou aprovação com base em texto histórico.

Separe commits por responsabilidade. A mensagem explica o incremento concreto.
PRs são simples, com título que descreve o resultado e bullets por mudança:

- Comportamento adicionado ou corrigido.
- Outro incremento relevante, se houver.
- Validação executada e limitação material, quando aplicável.

Evite cronologia, inventário de arquivos e texto repetido.
Use corpo estruturado ou --body-file com newlines reais.
Não publicar scripts temporários, dumps, relatórios privados ou credenciais.
Não alterar/remover trabalho manual fora do lote.

Inspeção Verifly deve usar o SHA final e checkout limpo, inclusive em clone
isolado quando necessário. Doctor não equivale a Inspect.
Não simular inspeção nem mudar gates para contornar falha.
A ferramenta fica fora do repositório; consulte seu contrato antes de executar.

Respeite autorização existente para cada operação.
Revisão humana e CI aprovados antecedem integração; não contornar ruleset.
Tag/release só após verificar versão, SHA entregue e resultado da publicação.

## CI

Fonte: [deploy.yml](../../.github/workflows/deploy.yml).
Preserve testes Java, Node, CSS, PostgreSQL descartável, npm audit e scan do JAR.
PR para main também valida build/scan e smoke de runtime Docker, incluindo
o cenário de permissões legado, sem publicar nem usar credenciais operacionais.

Actions ficam fixadas por SHA. Use contents:read por padrão e permissões
maiores somente no job que precisa delas.
Não oferecer secrets a código não confiável de PR ou pull_request_target.

Trivy deve cobrir dependências Java e sistema operacional na imagem.
Falha do scanner ou relatório sem cobertura esperada bloqueia a entrega;
não aceitar resultado vazio como ausência de vulnerabilidade.
Não ignorar HIGH/CRITICAL em massa para obter verde.

Os testes PostgreSQL precisam ser efetivamente acionados. Confira assumptions,
variáveis e propriedades JVM: ter um serviço PostgreSQL no job não garante que
todas as suítes o utilizem. Engajamento e demais consumidores de
BancoPostgresTeste compartilham TEST_POSTGRES_URL/USERNAME/PASSWORD.
O helper aceita apenas localhost/127.0.0.1, porta válida explícita, banco e
papel biblioteca_test, sem parâmetros na URL. Credencial parcial é erro.
TEST_POSTGRES_REQUIRED=true é obrigatório no job: configuração ausente ou
inválida deve falhar, sem fallback H2 ou skip silencioso. Schemas próprios
de engajamento são descartados em AfterEach, inclusive após falhas.
Verificar os skips reais antes de considerar a integração coberta.

Ao otimizar o CI, registre custo medido e risco coberto por etapa. Scan do JAR,
scan de bibliotecas/SO da imagem e smoke do runtime têm fronteiras distintas;
repetir a revisão no digest de produção não é automaticamente redundância.
A promoção reutiliza o digest testado. Não retirar gates por contagem de passos.

## Build e imagem

[Dockerfile](../../Dockerfile) separa Node/CSS, build Java e runtime.
Não copiar testes, Auth.env, credenciais ou volumes para a imagem.
Maven dependency:go-offline falha de forma bloqueante; não mascarar com || true.

Confira a JVM efetiva com
[verificar-java.sh](../../scripts/docker/verificar-java.sh) no build/runtime.
Mantenha pisos de segurança de OpenSSL e outros pacotes ao trocar a base;
só remova workaround após verificar a nova base e os scans.
Versão do host não comprova a versão dentro da imagem.

Caches não substituem build/scan. Produção não deve consumir cache gravado por
PR não confiável. A imagem promovida usa o mesmo digest inspecionado;
não reconstruir no host.
DOCKER_BUILD_RECORD_UPLOAD=false evita artefato automático .dockerbuild;
relatórios de scan seguem a retenção configurada.

## Orquestração e SSH

[validar-ref-producao.sh](../../scripts/ci/validar-ref-producao.sh)
confere main e a revisão remota antes da operação de produção.
Falha da API interrompe a ação, sem fallback para ref presumida.

Deploy, diagnóstico e retenção compartilham exclusão de concorrência;
não cancelar deploy em execução por nova solicitação.
Não presumir ordem FIFO dos jobs.

YAML coordena ambiente; scripts em scripts/deploy concentram Bash remoto.
preparar-script-remoto.mjs aceita somente a lista prevista de scripts,
normaliza LF e não interpola secrets como código.
Use heredoc literal; não executar env com eval.
Permissões e identidade SSH precisam ser avaliadas: a configuração atual não
fixa fingerprint do host. CI verde não resolve essa limitação operacional.

## Deploy e recuperação

Antes de parar a versão anterior, valide banco, diretórios, UID/GID,
montagens e escrita do runtime.
Mantenha filesystem restrito, capabilities reduzidas, no-new-privileges,
tmpfs e limites existentes. Não aplique chmod/chown recursivo a uploads legados.

Predump é exigido conforme mudança de migration; valide sucesso e arquivo.
A versão Flyway esperada vem do código/workflow, sem constante documental.
psql usa -X -w -v ON_ERROR_STOP=1, timeouts e verificação de status e resultado.
Saída inválida não equivale a contagem zero.

Use [verificar-prontidao.sh](../../scripts/docker/verificar-prontidao.sh)
para prontidão HTTP e integridade do HTML.
Isso não testa TLS do proxy nem todos os fluxos autenticados.
Só promova tags estáveis após saúde e revisão corretas.
Conserve o contêiner anterior até validar o novo; recuperação ocorre uma vez,
sem traps duplicados. Rollback não reverte migrations.

Sob `pipefail`, preserve o status dos produtores de logs; evite falso erro por encerramento antecipado do consumidor. Nunca exponha secrets em diagnóstico.

## Retenção e ensaio de restauração

[reter-backups.sh](../../scripts/deploy/reter-backups.sh) valida diretório,
nomes, arquivos regulares e proteção de cópias mínimas antes de excluir.
Exigir caminho absoluto canônico, sem links inclusive nos diretórios ancestrais;
não ampliar a limpeza para o volume inteiro. Falha ao resolver o caminho bloqueia a exclusão.
O [workflow](../../.github/workflows/retencao-backups.yml) separa dry-run de execução.

```powershell
node scripts/ci/testar-recuperacao-postgres.mjs --executar --bin 'C:\Program Files\PostgreSQL\16\bin'
```

Localmente, o comando é opt-in: use caminho real dos binários e dados sintéticos.
No CI, a execução real é obrigatória dentro do job testes, além dos contratos do
helper. Usar os binários PostgreSQL 16 do runner, sem fallback ou skip se ausentes.
Não fornecer conexão externa, serviço Java, dump real ou credencial de operação.
A amostra deve incluir dados nas tabelas das funcionalidades novas, não apenas
comparar tabelas vazias. Verificar também recusas de constraints após o restore.
Somente o resumo JSON pode ser publicado, com retenção de sete dias; dump,
senhas e logs dos clientes permanecem no temporário e não viram artefatos.
Parada e limpeza confirmadas fazem parte do sucesso do ensaio.
O ensaio verifica dump/restore, schema, dados, sequências e papéis em cluster
descartável. Não certifica o backup operacional, uploads ou fluxo JPA completo.
Detalhes de proteção de dados: [segurança](seguranca-e-recuperacao.md).
