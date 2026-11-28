# Auditoria técnica e otimização incremental — 28/11/2026

## Resultado e escopo

**APROVADO COM RESSALVAS para revisão do lote local.** A validação não autoriza publicação nem certifica a segurança de toda a aplicação. A validação PostgreSQL está registrada na segunda etapa e as medições do frontend na terceira; carga e integração de infraestrutura ainda precisam das verificações indicadas abaixo.

A arquitetura permanece um **monólito organizado por funcionalidades**, com convenções úteis de DDD, ES Modules, BEM, SMACSS e ITCSS. Não há razão comprovada para uma reescrita ou para multiplicar pastas. Na primeira etapa foram corrigidos um N+1 reproduzido, regras CSS sem consumidores e duas duplicações de lógica JS. A segunda separa o histórico dos comandos de gestão, centraliza a elegibilidade de reversão e amplia as verificações de autorização e PostgreSQL. A terceira separa apresentação/polling de notificações e corrige inicialização duplicada, respostas obsoletas e validação de destinos.

### Procedência

- Ordem de serviço: `OS_Auditoria_Codex.md`, disponibilizada em Downloads e lida nesta execução.
- Base integrada: `ae16a491eacbf5668222334d73e2fa58e60dcf62`, merge da [PR #63](https://github.com/Gussi-byte/Biblioteca/pull/63), candidata 0.5.3.
- Pasta principal: `C:\Pasta_programador\Biblioteca`, branch `teste/testes`, HEAD `6641e4f`, com alterações anteriores e arquivos privados. Foi preservada.
- Branch de origem dos lotes: `refactor/auditoria-qualidade-20261128`, criada de main. A pedido do usuário, os commits locais foram preparados na `release/0.5.3`, sem push/PR.
- Cópia de trabalho usada: `C:\Pasta_programador\Biblioteca-auditoria-qualidade`; temporária, com conteúdo exclusivo agora preservado nos commits da release.
- O baseline e as primeiras verificações foram executados em uma worktree temporária, depois movida pelo Git para a pasta acima. A validação de encerramento foi executada no destino estável.
- Sem leitura de `Auth.env`, sem cópia de secrets, sem acesso a banco operacional e sem alteração de migrations, infraestrutura, ngrok ou deploy. Os testes HTTP/SQL usam fixtures locais; SMTP real não foi acionado.
- O POM declara 0.5.3; o README ainda declarava 0.5.2 e foi corrigido sem afirmar implantação da candidata.

## Inventário inicial e contratos

Contagem de arquivos físicos de fonte, incluindo `package-info.java` e suporte de teste; exclui bundles gerados, dependências e o painel acadêmico independente.

| Área | Quantidade | Maior concentração observada |
| --- | ---: | --- |
| Java de produção | 342 arquivos / 92 pacotes | `usuario/seguranca`: 20 arquivos; DTOs de usuário: 15 |
| JavaScript de produção | 109 módulos | `portal/componentes`: 9; compartilhados e logs: 8 cada |
| CSS fonte | 148 folhas / 15 entradas | Perfil: 14; empréstimos: 13; portal: 12 |
| Thymeleaf | 43 templates/fragmentos | `fragments`: 8 arquivos diretamente no diretório |
| Java de teste/suporte | 99 arquivos | Migrações H2: 15; segurança unitária: 11 |
| JavaScript de teste/suporte | 42 arquivos, dos quais 41 suítes | Logs e recursos comuns já divididos por responsabilidade |

Essa densidade não prova desorganização nem piora de processamento. `usuario/seguranca` concentra tarefas relacionadas, e `package-info`, configuração Spring, listeners, agendamentos e repositórios derivados têm usos indiretos.

| Fluxo | Contratos consultados e preservados |
| --- | --- |
| Conta e gestão | Conta global, vínculo institucional, `/api/gestao/usuarios` paginado no servidor, identidade resolvida no backend |
| Circulação | `/api/emprestimos`, `/api/emprestimos/opcoes`; mesmo JSON, filtros institucionais e regras de disponibilidade |
| Reserva | `/api/reservas`, `/api/admin/reservas`; transições, locks e expiração mantidos |
| Portal | `/portal`, `/portal/bibliotecas`, fragmentos compartilhados e autenticação central |
| Administração e logs | Autorização global em `/portal/administracao/**` e nos controllers; diário limitado a 10 mil eventos |
| Suporte | `/portal/suporte`, `/api/portal/suporte`; CSRF, validação, destinatário fixo e limites mantidos |

Dependências: 18 declarações diretas no bloco principal do POM, com escopos diferentes; nenhuma adicionada, atualizada ou removida neste lote. Node continua com Lightning CSS como dependência de desenvolvimento. A instalação fixada auditou quatro pacotes e não encontrou vulnerabilidades npm. Isso não é um novo scan de CVEs do JAR ou da imagem.

## Aderência aos padrões

| Prática | Avaliação baseada no código |
| --- | --- |
| CLEAN / KEEP / KISS | Nomes e separação por feature são legíveis. As maiores classes ainda combinam casos de uso, mapeamento e apresentação. Mantida a semântica existente; não houve alteração só para reduzir linhas. |
| DRY | Há utilitários reutilizados. Corrigidas duplicações exatas de normalização de busca e iniciais; funções apenas parecidas, como datas e normalização para exibição, não foram fundidas. |
| DDD | Organização por feature e linguagem de negócio presentes. Dependências entre entidades, repositórios e serviços de features distintas impedem tratar os módulos como contextos isolados. |
| ES Modules | Imports relativos com extensão, APIs separadas e regras reutilizáveis. Não foram encontrados ciclos nem imports relativos ausentes no grafo estático dos 109 módulos. Orquestradores de UI ainda têm responsabilidades extensas. |
| SMACSS | Base, componentes, páginas, estados e temas têm separação identificável. Permanecem ajustes tipográficos e responsivos acumulados. |
| ITCSS | Entradas Lightning CSS preservam ordem e identidade institucional; temas externos às bibliotecas não foram movidos. Não é necessário impor sete diretórios. |
| BEM | Presente em componentes novos, inclusive suporte e portal; legado conserva outras convenções. Renomeação geral acrescentaria risco sem benefício demonstrado. |

### Dependências Java

O levantamento usa **imports de produção por feature**, não dependências dos testes. Encontrou um componente fortemente conexo com:

`acervo ↔ biblioteca ↔ usuario ↔ emprestimo ↔ reserva ↔ notificacao`, também envolvendo `configuracao`.

São relações transitivas; a sequência acima não afirma uma aresta direta entre cada par adjacente. Exemplos verificáveis:

- `GestaoUsuarioService.java:16–30` importa biblioteca, empréstimos, reservas e notificações.
- `ServicoNotificacao.java:16–23` importa entidades de empréstimo, reserva e usuário.
- `PortalBibliotecasService.java:12–17` importa persistência do acervo.
- `ConfiguracaoSeguranca.java` conecta segurança de usuário e contexto institucional.

Isso é acoplamento estático real, **não prova de ciclo entre beans Spring**. A inicialização passou. `compartilhado` não importa features de negócio; catálogo depende de integração/compartilhado, preservando uma fronteira útil. As barreiras atuais de arquitetura verificam pacotes e direções de camadas, mas não impõem ausência global de ciclos entre features. Há também acoplamento HTTP na aplicação: `PortalBibliotecasService.java:9–10,56` lança `ResponseStatusException`. Uma extração futura deve usar a exceção de negócio e seu mapeamento HTTP, com teste do mesmo 404 e do corpo de resposta antes de trocar o contrato.

## Achados

P0: segurança/integridade crítica; P1: regressão/gargalo grave; P2: manutenção ou escalabilidade; P3: organização/cosmético. Não foi confirmado achado P0/P1 nesta revisão delimitada.

| ID | Prioridade | Evidência | Impacto e proposta | Risco / validação | Estado |
| --- | --- | --- | --- | --- | --- |
| A01 | P2 | `EmprestimoService.java:126` carregava todas as obras, filtrava em memória e inicializava autores lazy; `ObraRepository.java:23` | N+1 reproduzido: 5 consultas com uma opção e 10 com seis. Nova consulta por biblioteca/status com EntityGraph de autores. | Baixo: somente leitura; conferir instituição, status, ausência de autor e duplicatas. | Corrigido e medido: 4/4 |
| A02 | P2 | `pages/perfil/typography.css`, base: linhas 6–128 | Regras para `.profile-content` sem elemento consumidor, seguidas de correções para o ancestral existente. Remover somente regras comprovadamente sem uso. | Baixo: preservar navegação e comparar estilos; feito em navegador. | Corrigido |
| A03 | P2 | `regras-exibicao-acervo.js:1`; `apresentacao-usuario.js:1` | Busca e iniciais repetiam conhecimento já em `compartilhado/utilitarios/textos.js`. Reutilizar com alias e manter fallback U e exports antigos. | Baixo: 24 entradas de caracterização e suíte Node. | Corrigido |
| A04 | P2 | Ciclo de sete features; exemplos acima | Alterações de negócio atravessam repositórios e entidades de outros módulos. Introduzir fronteiras de consulta/casos de uso onde o impacto justificar, começando pelo histórico da gestão. | Médio/alto: preservar transações, locks e retornos; não criar interfaces vazias só para esconder imports. | Parcial: consulta extraída; ciclo permanece |
| A05 | P2 | `GestaoUsuarioService`: 495 linhas; `ServicoNotificacao`: 461; `OpenLibraryClient`: 576 na base | Gestão mistura histórico/mapeamento com comandos; notificações combinam composição e caixa pessoal; cliente externo mistura transporte e conversão de metadados. Extrair por responsabilidade comprovada. | Médio: caracterizar contratos e falhas antes de mover; manter fachada pública. | Parcial: gestão separada; demais serviços pendentes |
| A06 | P2 | `painel-notificacoes.js`: 570 linhas; `emprestimos.js`: 543; `editor-avatar.js`: 522 | Renderização, eventos, estado, polling/upload e modais concentrados. Separar renderizadores e ciclo de vida; API/regras existentes devem continuar únicas. | Médio: testes DOM/browser, abrir/fechar repetidamente, concorrência e foco. Polling oculto já é suprimido; não foi comprovado vazamento. | Parcial: apresentação/polling de notificações separados; corridas corrigidas |
| A07 | P2 | `PortalBibliotecasService.java:35`; `ReservaService.java:108`; `EmprestimoRepository.java:42` | Galeria materializa todas as públicas, reservas administrativas retornam lista integral e fila de empréstimos não tem teto. Paginação visual não limita SQL/HTML. | Médio: contrato paginado exige backend e consumidores juntos; preservar totais, filtros e autorização. | Planejado |
| A08 | P2 | `typography.css` ainda possui 20 !important; `header/responsive.css` tem 1.032 linhas | Cascata aumenta custo de manutenção. Agrupar por faixa/componente e reduzir especificidade somente com equivalência visual. | Médio: não remover !important em massa nem trocar ordem das media queries. | Parcial: apenas regras mortas removidas |
| A09 | P2 | JaCoCo e fronteiras de teste descritas abaixo | Alta cobertura de linhas não cobre todas as recusas/ramos nem prova concorrência em PostgreSQL ou jornada browser completa. Priorizar testes pelo risco da próxima extração. | Médio: não trocar testes de integração por mocks nem excluir classes do relatório. | Parcial: novos cenários e PostgreSQL na segunda etapa |
| A10 | P3 | `ApplicationContextTest.java`: 1.907 linhas / 33 @Test; `emprestimos.html`: 808 linhas | Smoke test reúne vários fluxos; HTML agrega filtros, tabelas e modais. Separar fixtures/cenários e partes exclusivas próximas do shell. | Médio: preservar descoberta, número de casos, cache de contextos, IDs e Thymeleaf. | Planejado |
| A11 | P3 | `README.md:15` divergia do POM | Versão declarada confundia código e publicação. Atualizar somente a declaração do POM; não criar tag/release. | Baixo; comparação com pom.xml. | Corrigido |
| A12 | P2 | `SuporteRestController.java:29`; limitador por origem local | Atrás de proxy, o peer original pode ser o mesmo para vários visitantes, compartilhando a quota de três envios/15 min. Não foi medido em produção. | Exige definição confiável de proxies antes de usar IP encaminhado; nunca aceitar X-Forwarded-For arbitrário. | Hipótese operacional a validar |

| A13 | P2 | Central de notificações, caracterização JS e Edge desta terceira etapa | Inicialização repetida duplicava GETs/timers; GET atrasado podia repor uma notificação excluída ou o contador já zerado. Não desfazia a operação no banco, mas exibia estado incorreto. | Guardar uma instância por elemento e invalidar leituras anteriores às mutações, com reprodução antes/depois. | Corrigido no terceiro lote |
| A14 | P2, condicional | `notificacao/regras/regras-notificacoes.js`, `destinoSeguro` | `/\\externo.invalid` e controles entre barras eram aceitos como caminho interno; o parser os normaliza para outra origem. Para exploração, o campo link precisaria chegar de uma origem não confiável; hoje os produtores Java usam destinos fixos. | Rejeitar barras invertidas/controles sem alterar URLs internas válidas; sem evidência de exploração atual. | Prevenção aplicada no terceiro lote |

Não foram removidos `package-info`, repositórios derivados, rotinas agendadas, configuração Spring, handlers OAuth, compatibilidade do acervo ou assets com possíveis URLs no banco. A busca nominal encontrou referências para todos os módulos JS; não é prova formal de alcance em runtime. As remoções deste lote têm evidência mais forte: seletor inexistente em HTML/JS ou função exatamente substituída por utilitário já consumido.

## Primeiro lote — mudanças aplicadas e contratos preservados

1. `ObraRepository`: consulta exclusiva de opções com filtro de status e carregamento de autores. `findAllByBibliotecaId` foi mantido porque outros consumidores ainda o utilizam.
2. `EmprestimoService.opcoes`: usa a consulta otimizada. Mesmo JSON, mesmo escopo institucional, mesma seleção de contas e mesmo fallback “Autor não informado”.
3. `ConsultasListagensIntegrationTest`: novo cenário com crescimento da massa, obra indisponível, outra biblioteca, dois autores e obra sem autor. Contexto JPA é limpo antes das medições.
4. `EmprestimoServiceTest`: mock adaptado à nova consulta; asserções funcionais mantidas e fixtures que não participavam da resposta removidas.
5. Dois módulos JS passam a importar os utilitários comuns, preservando nomes exportados.
6. Tipografia do perfil conserva apenas regras aplicáveis; o tamanho herdado das abas foi explicitado, preservando o resultado anterior.
7. README alinhado ao POM. Nenhuma alteração em schema, permissões, controllers, templates, workflows ou dependências.

## Primeiro lote — medições e validação

### Consultas SQL — H2 descartável

| Cenário | Antes | Depois | Interpretação |
| --- | ---: | ---: | --- |
| Opções, uma obra disponível | 5 SELECTs | 4 SELECTs | Elimina a consulta separada de autores |
| Opções, seis disponíveis | 10 SELECTs | 4 SELECTs | 60% menos SELECTs nesta fixture; não é estimativa de latência/CPU |
| Galeria, duas/sete bibliotecas | 2 / 2 | 2 / 2 | Verificação anterior de contagem agrupada preservada |
| Fila de empréstimos, um/sete registros | 3 / 3 | 3 / 3 | Verificação anterior de relações carregadas preservada |

A regressão nova foi observada falhando antes da correção: esperado custo constante, obtido 5 → 10. Depois passou com 4 → 4. Não foram executados EXPLAIN/carga em PostgreSQL, nem propostos índices ou migrations.

### CSS e navegador

- Bundle do perfil: **50.137 → 48.055 bytes**, redução de **2.082 bytes (4,15%)**.
- Gzip local Node: **10.329 → 10.042 bytes**, redução de **287 bytes (2,78%)**. O proxy pode usar outra compressão.
- As outras 14 saídas CSS permaneceram com os mesmos tamanhos observados; ordem de imports e contratos de tema mantidos.
- Comparação Edge headless com fixture representativa dos elementos afetados, antes/depois, em 375, 390, 430, 768, 1024, 1366 e 1920 px, com duas paletas institucionais sintéticas: **14/14 comparações de estilos computados e pixels idênticas**.
- Isso compara a alteração CSS; não substitui a jornada autenticada completa, inspeção em aparelhos reais ou validação de todos os templates.

### Execuções

| Verificação | Referência | Encerramento |
| --- | --- | --- |
| Maven, clean verify | 505 casos: 504 aprovados, 1 ignorado | **506 casos: 505 aprovados, 1 ignorado**, 96 suítes; zero falhas/erros |
| JaCoCo, linhas | 5.496 / 6.280 = 87,52% | **5.496 / 6.280 = 87,52%** |
| JaCoCo, ramificações | 1.621 / 2.549 = 63,59% | **1.620 / 2.547 = 63,60%** |
| JavaScript | 176 aprovados | **176 aprovados**, zero falhas/ignorados |
| Lightning CSS | 15 bundles gerados/verificados | **15 verificados** |
| Barreiras de scripts | Falha inicial por Bash fora do PATH | **23 aprovadas, 1 ignorada** com BASH_PATH explícito |
| Barreira Repository | — | **Aprovada**, 882 arquivos verificados |
| Navegador, fixture CSS | Snapshot anterior | **14 comparações idênticas** |
| Caracterização JS | 10 nomes e 14 buscas | **24 resultados preservados** |

O caso ignorado no Maven é `FlywayPostgresIntegrationTest`, condicionado a `TEST_POSTGRES_URL`, não configurada. Nenhum banco PostgreSQL foi usado na primeira etapa; a execução da segunda está registrada adiante. Os cenários de circulação/isolamento que passaram aqui foram executados no ambiente H2 definido pelas respectivas suítes.

A variação do denominador de ramificações decorre da retirada do filtro Java substituído pela condição SQL; não foram mudadas exclusões JaCoCo. Não interpretar o aumento percentual mínimo como ampliação significativa de cobertura. A seleção de disponibilidade agora também é conferida por teste real de persistência.

Build completo: 101 s na referência e 98 s no encerramento. Cache, processos concorrentes e um teste adicional impedem atribuir a diferença à refatoração. JAR final: **81.573.497 bytes**; sem artefato inicial equivalente preservado para afirmar economia do JAR.

A primeira tentativa das barreiras Bash falhou por `spawnSync bash ENOENT`, antes de executar os scripts. A repetição com `BASH_PATH` explícito passou; não houve mudança em PATH global, asserções ou workflow. O skip de symlink é limitação de permissão Windows, não aprovação desse cenário.

### Comandos principais

Na pasta isolada, sem Auth.env:

```powershell
java -version
node --version
.\mvnw.cmd -v
npm.cmd ci --ignore-scripts
npm.cmd run build:css
npm.cmd run check:css
npm.cmd run test:js
.\mvnw.cmd -B -ntp clean verify

# Reprodução antes da correção: falha esperada e registrada.
.\mvnw.cmd -B -ntp "-Dtest=ConsultasListagensIntegrationTest#opcoesDeEmprestimoDevemFiltrarNoBancoSemConsultaPorAutor" test

# Validação dirigida depois.
.\mvnw.cmd -B -ntp "-Dtest=ConsultasListagensIntegrationTest,EmprestimoServiceTest" test

$env:BASH_PATH = 'C:\Program Files\Git\bin\bash.exe'
node --test scripts/ci/protecoes-workflows.test.mjs scripts/git/verificar-integridade.test.mjs
git diff --check
```

Ambiente: Windows, JDK Oracle 27.0.1.1+4-22, bytecode 26, Maven Wrapper 3.9.16, Node 24.22.1, Spring Boot 4.1.3. As medições SQL da primeira etapa são H2; a matriz PostgreSQL aparece na segunda etapa. CPU, RSS/heap, latência de produção e tempo de startup não foram medidos; não há ganho declarado nessas métricas.

## Segurança e limites da avaliação

A inspeção conferiu autorização global dos logs/relatórios, isolamento nas consultas alteradas, limites do suporte, CSRF, destinatário SMTP fixo, cotas e timeout. Os testes existentes de sessão, injeção, permissões, circulação e suporte participaram da regressão. Não houve flexibilização de cookies, autenticação, CSP ou controle de objetos.

Continuam relevantes: componentes de sessão/limitação/diário locais à instância; necessidade de estratégia antes de escalar horizontalmente; dependência da infraestrutura para proteção da origem e SSH; scan atualizado de imagem/JAR antes de futura publicação. Nenhuma dessas condições foi tratada por instalação de serviços ou dependências novas nesta OS.

Não foram realizados pentest externo, avaliação de credenciais, scan do host, teste de carga, nova coleta do Grafana ou alteração de produção. Consultas sem limite e acoplamento são riscos de evolução demonstráveis, não evidência de incidente atual.

## Plano de execução

| Ordem | Lote proposto | Preservar / verificar |
| --- | --- | --- |
| 1 | Revisar os três lotes locais: SQL, utilitários JS e CSS; documentação em lote separado | Diff pequeno por responsabilidade, testes verdes e retorno independente |
| 2 | Reproduzir as consultas no PostgreSQL descartável e executar a migration condicional | Mesmo filtro, ausência de duplicatas, obras sem autor e custo SQL constante; sem usar banco real |
| 3 | Extrair leitura/mapeamento de histórico da gestão de usuários | Autorização por vínculo, limite/ordem do histórico, reversão e atomicidade; manter API/fachada |
| 4 | Extrair apresentação de notificações e componentes do formulário de empréstimo | Polling único, estados de erro, foco, teclado, CSRF e respostas obsoletas; testes DOM e browser |
| 5 | Paginar galeria e listas administrativas no servidor | Filtros antes do limite, totais corretos e publicação coordenada dos consumidores |
| 6 | Consolidar CSS responsivo e fragmentar HTML de circulação | Preservar ordem/especificidade, IDs/data-*, temas e screenshots em larguras/estados equivalentes |
| 7 | Dividir smoke/fixtures e ampliar ramos dos próximos componentes alterados | Mesmos cenários existentes, isolamento de dados e execução H2/PostgreSQL identificada |
| 8 | Planejar desacoplamento entre features por casos de uso reais | Regra arquitetural incremental; não declarar DDD puro nem introduzir abstrações especulativas |

Estimativas de esforço para planejamento: revisão dos lotes atuais, pequena; extração de histórico/JS, média; paginação e fronteiras transacionais, média/alta. Não há base para estimar economia financeira ou redução percentual de CPU/RAM.

## Segunda etapa — histórico, autorização e PostgreSQL

**Escopo de 28/11/2026:** A04/A05/A09, preservando a primeira etapa. Não foi confirmado P0/P1 que justificasse uma mudança emergencial de contrato. A prioridade foi separar uma leitura administrativa dos comandos sensíveis e validar seu isolamento, sem reorganização geral do repositório.

### Hipótese verificada e descartada

As consultas Top20 de empréstimos e reservas carregam autores por EntityGraph. A suspeita era paginação em memória. Com 25 registros por usuário, dois autores por obra, um registro da mesma conta em outra biblioteca e `hibernate.query.fail_on_pagination_over_collection_fetch=true`, ambas passaram no Hibernate atual:

- retornaram exatamente os 20 registros mais recentes da biblioteca selecionada;
- fizeram uma consulta cada, inclusive ao acessar o título da obra;
- o SQL continha a cláusula de limite;
- o mesmo cenário foi executado em H2 e PostgreSQL.

**Não foi removido o fetch nem alterada a consulta por essa hipótese.** Os testes ficaram como regressão. Isso não resolve A07: galeria e filas integrais continuam sem paginação de servidor.

### Organização aplicada

| Componente | Responsabilidade nesta etapa |
| --- | --- |
| `GestaoUsuarioService` | Comandos de perfil, suspensão, mensagem, exclusão e reversão. Conserva `consultarHistorico` como delegação compatível para o controller. |
| `ConsultaHistoricoUsuariosService` | Autorização institucional, consultas e composição dos 30 itens, com totais completos e transação somente de leitura. |
| `UsuarioHistoricoMapper` | Conversão e ordenação dos itens existentes; auxiliar interno, sem repositórios ou HTTP. |
| `usuario.dominio.RegrasReversaoGestaoUsuario` | Elegibilidade pura compartilhada entre a indicação no histórico e o comando; sem Spring, banco ou DTO. |

A classe de gestão passou de **495 para 342 linhas**. Isso mede redução de concentração, não redução de CPU ou eliminação dos ciclos Java. Os comandos ainda têm dependências entre features e a fachada acrescenta uma dependência para preservar seu consumidor. Não foi criada uma interface especulativa para disfarçar esse acoplamento.

A consulta mantém validação de IDs, operador ativo administrador/bibliotecário, alvo da biblioteca corrente, limite e ordenação, flags de reversão, contadores e JSON. A reversão continua exigindo administrador, bloqueia a própria conta e administradores-alvo e recusa alteração antiga, já revertida ou incompatível com o estado atual. A leitura não grava dados. As transações e os locks existentes dos comandos não foram substituídos.

### Testes por comportamento

- **13 cenários de caracterização** passaram no serviço anterior e depois no serviço extraído: identificador inválido, operador sem acesso, leitor, alvo externo, mescla e recorte dos três fluxos, totais completos e elegibilidade da reversão.
- **8 cenários do comando** verificam conta própria, bibliotecário, administrador protegido, registro externo, três recusas de estado e reversão válida de perfil. As recusas não gravam o vínculo nem o registro.
- **2 cenários SQL parametrizados** verificam empréstimos e reservas Top20, ordem, limite efetivo no SQL e isolamento entre bibliotecas.
- Os 14 testes anteriores de gestão foram preservados e a fachada continua exercitada; não houve exclusão de asserções funcionais.
- Uma falha intermediária no teste novo foi corrigida na expectativa: o campo `perfil` do DTO é a String `"LEITOR"`, não o enum. O contrato de produção foi preservado.

Na primeira execução completa com PostgreSQL, duas asserções das listagens falharam porque as fixtures usavam a biblioteca padrão, que já continha registros persistidos por outras suítes. O ajuste foi selecionar, pela sessão real de teste, uma biblioteca exclusiva por caso e limpar o contexto ao final. Não foram apagados registros alheios nem relaxadas asserções de quantidade. Os serviços e repositórios continuam reais.

### Resultado da segunda etapa

- **529 testes Java aprovados em 98 suítes**, zero falhas, erros ou ignorados; `clean verify` concluiu em 1 min 44 s. São 23 cenários a mais que no encerramento da primeira etapa; a migration PostgreSQL antes condicional também executou.
- **58 casos em cinco suítes opt-in PostgreSQL**: concorrência da circulação (9), circulação/permissões HTTP (37), paginação de usuários (6), consultas de listagem (5) e migrations PostgreSQL (1). As demais suítes usam H2 ou mocks conforme seus contratos.
- JaCoCo: **5.548/6.289 linhas (88,22%)** e **1.646/2.543 ramificações (64,73%)**. O denominador mudou com a extração; os percentuais não são uma comparação do mesmo binário nem prova de segurança completa.
- Consulta extraída: 51/51 linhas e 4/4 ramificações; política de reversão: 7/7 linhas e 12/12 ramificações. Gestão: 150/157 linhas e 34/42 ramos. Mapper: 32/36 linhas e 11/18 ramos; ainda há caminhos de datas nulas/mapeamento sem exercício.
- Listagens no PostgreSQL, inclusive com dados de outras suítes: opções 4→4 consultas para 1→6 obras; fila 3→3 para 1→7 empréstimos; galeria 2→2 consultas com 77→82 bibliotecas existentes na rodada conjunta. As contagens 77/82 são fixtures acumuladas do banco descartável, não dados de produção.
- Históricos: 25→20 itens, uma consulta por fluxo, com limite no SQL e isolamento institucional.
- **176 testes JavaScript aprovados**, **15 bundles CSS verificados** e barreira de integridade aprovada com 887 arquivos; `git diff --check` sem problemas.
- JAR: **81.578.043 bytes**, contra 81.573.497 no encerramento anterior (+4.546 bytes; sem dependência nova). O tempo da suíte varia com ambiente e casos adicionais; não foi medido ganho de CPU, RAM, startup ou latência.

A versão final das cinco listagens também foi revalidada em H2: cinco casos aprovados, zero falhas. O resultado de cobertura acima foi consolidado no `clean verify` completo, antes dessa rodada dirigida.

O PostgreSQL 18.6 foi iniciado em um cluster **novo e descartável**, vinculado somente a 127.0.0.1:55438. Não foi usado o serviço PostgreSQL existente nem Auth.env. O opt-in das listagens reutiliza `BancoPostgresTeste`, já presente; não foi adicionada dependência. As demais suítes mantêm os bancos declarados em suas configurações: aprovação geral não significa que todos os casos foram executados no PostgreSQL.

O cluster foi encerrado e seu diretório temporário removido ao final. Foram preservados apenas os logs de teste e o resumo Surefire/JaCoCo em `%TEMP%\auditoria-parte2-*`, fora do repositório; eles não integram commits.

Comandos adicionais:

```powershell
# Sem TEST_POSTGRES_URL: matriz H2.
.\mvnw.cmd -B -ntp "-Dtest=ConsultasListagensIntegrationTest" test

# Com as três variáveis TEST_POSTGRES_* apontando exclusivamente para o banco descartável:
.\mvnw.cmd -B -ntp "-Dtest=ConsultaHistoricoUsuariosServiceTest,ReversaoGestaoUsuarioServiceTest,GestaoUsuarioServiceTest,ConsultasListagensIntegrationTest,FlywayPostgresIntegrationTest,PackageArchitectureTest" test
.\mvnw.cmd -B -ntp clean verify
```

### Continuidade e reversão do lote

A04/A05 estão parcialmente tratados: a concentração da gestão diminuiu, mas as fronteiras entre features e os serviços de notificações/OpenLibrary continuam pendentes. A09 ganhou cenários de autorização, estado e banco real; carga, OAuth externo e E2E completos ainda não foram realizados. A12 continua dependente de uma política confiável de proxy; não foi afrouxada a proteção por origem.

Revisar a extração junto de seus três componentes e da adaptação do construtor nos testes. Para revertê-la, restaurar esse conjunto, preservando a primeira etapa. Os testes SQL podem ficar separados: já passaram na consulta anterior. Nenhuma migration, transformação de dados, permissão HTTP, dependência, imagem ou workflow exige reversão neste lote.



## Terceiro lote — central de notificações

### Escopo e correções verificadas

O lote trata A06 e adiciona evidência para A09, mantendo as mudanças Java dos lotes anteriores. A leitura do código e os testes identificaram dois defeitos de estado no frontend (A13) e uma validação incompleta de destino (A14, condicionada à origem do link). Nenhum P0/P1 foi confirmado.

A caracterização inicial teve **5 aprovações e 5 falhas em 10 cenários**. A extração mecânica manteve esse resultado; as correções vieram depois. Não se atribui a simples movimentação de funções a correção dos defeitos.

| Arquivo | Responsabilidade / contrato |
| --- | --- |
| `notificacao/componentes/painel-notificacoes.js` | Estado, ações e coordenação. Inicializa uma vez por elemento; leituras carregam revisão/ordem e não sobrescrevem mutações posteriores. Consulta não inicia durante mutação pendente. |
| `notificacao/componentes/apresentacao-notificacoes.js` | Itens, vazio, carregamento e erro; recebe callbacks. Mantém classes BEM, textos, datas, data-*, ARIA e uso de textContent. Sem HTTP, polling ou estado da conta. |
| `notificacao/componentes/atualizacao-notificacoes.js` | Um timer ativo; pausa com aba oculta/pagehide e retoma com visibilitychange/pageshow sem repetir timer. |
| `notificacao/regras/regras-notificacoes.js` | Preserva URLs internas legítimas e recusa controles/barras invertidas que o parser pode tratar como outra origem. |

As URLs, payloads, CSRF, tratamento de erros da API e autorização no backend foram preservados. Não houve mudança de CSS, HTML, Java, banco, dependências ou workflows neste lote. A preferência de tema e o white label continuam no mecanismo existente.

### Medições antes e depois

| Cenário / medida | Antes do terceiro lote | Depois | Limite da conclusão |
| --- | ---: | ---: | --- |
| Duas chamadas de inicialização no mesmo elemento | 4 GETs / 2 timers | 2 GETs / 1 timer | Repetição controlada; no uso com uma inicialização já eram 2 GETs e isso permanece. |
| Contador pendente entregue após “ler todas” confirmado | Contador voltava a 1 | Contador permanece 0 | Estado local; os testes não simulam transação de banco. |
| Lista pendente entregue após exclusão confirmada | Item reaparecia / contador 2 | Item ausente / contador 1 | Havia 2 não lidas antes da exclusão; uma permaneceu fora da lista carregada. |
| Timer em aba oculta ou após pagehide | Timer permanecia registrado | Nenhum timer ativo; 1 após retomada | Na aba oculta o código anterior já evitava o GET; não há redução adicional comprovada de HTTP nesse estado. |
| Linhas do orquestrador | 570 | 378 | Menor concentração; novos módulos têm 222 e 33 linhas. Não é redução do total de código. |
| Fonte dos componentes + regras alteradas | 15.851 bytes | 17.870 bytes | +2.019 bytes, pelas proteções e fronteiras adicionais. |
| Soma gzip por arquivo, mesma ferramenta local | 4.035 bytes | 5.041 bytes | +1.006 bytes; não inclui cabeçalhos nem representa tráfego medido no servidor. |

Os dois componentes novos acrescentam dois módulos ao carregamento inicial, cacheáveis separadamente. O benefício comprovado é evitar estado obsoleto e duplicação por reinicialização; não foi demonstrada redução de CPU, RAM, latência do servidor ou uso normal de rede.

### Validação e rastreabilidade

- **199 testes JavaScript aprovados**, sem falhas/ignorados: 23 casos novos (16 do painel, 7 das regras de destino).
- Os testes do painel usam DOM/timers mínimos e respostas controladas; transportes HTTP, CSRF e funções de produção são reais. Exercitam texto literal, estados, recusa 403, repetição, concorrência, recuperação, teclado e navegação segura.
- **14 execuções no Edge headless**, via servidor temporário somente loopback, com o fragmento real do header e bundle real. As respostas da API são sintéticas; a aplicação Spring e dados de usuários não foram acessados.
- DOM e estilos computados equivalentes em **quatro combinações**: larguras 768/1366 e duas paletas sintéticas azul/roxa. Oito execuções comparam antes/depois; outras seis reproduzem inicialização, contador e exclusão em ambas as versões. Não equivale a testar todas as telas/dispositivos nem a screenshot comparativa.
- **44 testes Java de arquitetura/integridade aprovados** (24 frontend, 12 pacotes, 8 recursos); **15 bundles CSS verificados**. Barreira de integridade aprovada com **891 arquivos**, e `git diff --check` sem problemas. Nenhuma asserção/gate foi removida.
- A regressão completa Java da segunda etapa permanece a referência: **529 aprovados/98 suítes, 58 casos em PostgreSQL** e JaCoCo **88,22% linhas / 64,73% ramos**. Não foi repetida para este lote exclusivamente JS; os 44 acima são a execução Java desta etapa, não outra suíte completa.
- Evidências sintéticas em `%TEMP%\auditoria-parte3-*`, fora do Git. A fixture do browser usa a cópia do painel antes da extração; os testes automatizados ficam no repositório.

Comandos principais:

```powershell
# Primeiro comando executado antes/depois da extração e depois das correções.
node --test src/test/js/notificacao/painel-notificacoes.test.js
node --test src/test/js/notificacao/regras-notificacoes.test.js
npm.cmd run test:js
npm.cmd run check:css
.\mvnw.cmd -B -ntp "-Dtest=FrontendArchitectureTest,ResourceIntegrityTest,PackageArchitectureTest" test
git diff --check
powershell.exe -NoProfile -ExecutionPolicy Bypass -File scripts/git/verificar-integridade.ps1 -Mode Repository
```

### Pontos que continuam faltando

- A06 está **parcial**: empréstimos e editor de avatar ainda concentram responsabilidades. O painel preserva estado/ações como uma coordenação local; não foram criadas abstrações genéricas sem consumidor.
- O ciclo entre features (A04), composição/caixa no backend de notificações e OpenLibrary (A05), paginação no servidor (A07) e o restante da cascata responsiva (A08) permanecem.
- Leituras HTTP em andamento são ignoradas quando obsoletas; não foi acrescentado cancelamento de transporte nem timeout. A sincronização entre dispositivos continua eventual, pelo polling, sem prometer atualização instantânea.
- A desmontagem dinâmica de componentes numa futura SPA exige descarte explícito de listeners. A aplicação atual troca documentos; o lote cobre pagehide/pageshow e o mesmo elemento reinicializado, sem afirmar cobertura de uma SPA.
- Logs/limitação/sessões por instância, origem/Cloudflare e confiança de proxy (A12) continuam dependendo de decisões de infraestrutura; nenhuma proteção foi flexibilizada.

Para revisão futura, separar o recorte mecânico de apresentação/polling, as correções concorrentes e a prevenção de destinos. Reverter a extração exige restaurar o orquestrador e remover seus dois imports/módulos em conjunto; manter os testes evidencia os comportamentos que voltariam a falhar. Não publicar a movimentação sem os módulos que ela importa.


## Checkpoint e reversão

- Correções commitadas localmente na `release/0.5.3`, a pedido do usuário; sem push, merge, PR, tag ou deploy.
- Para revisão: `git -C C:\Pasta_programador\Biblioteca diff ae16a49..release/0.5.3` e `git log ae16a49..release/0.5.3`.
- Não aplicar reset/clean/restore na pasta principal para “sincronizar” esta auditoria.
- Reverter o lote SQL exige reverter conjuntamente repositório, serviço e adaptação dos testes. O novo teste de desempenho deve falhar na implementação anterior, como registrado.
- JS e CSS podem ser revisados/revertidos separadamente. Após reverter CSS, regenerar pelo Lightning CSS, nunca editar bundle minificado.
- Sem migration, transformação de dados ou integração externa a desfazer.
- Evidências locais ficam fora do Git, em `%TEMP%\auditoria-20261128-*`, `%TEMP%\auditoria-parte2-*`, `%TEMP%\auditoria-parte3-*` e nos diretórios target da cópia isolada. São evidências desta execução, não um sistema permanente de retenção.

### Commits locais das correções

A branch `release/0.5.3` foi avançada por fast-forward de `bcc51fa` para a base auditada `ae16a49`, sem mudança de conteúdo nessa sincronização. A separação abaixo preserva a extração mecânica de apresentação antes da correção concorrente. O registro e os guias ficam em um commit documental posterior.

| Commit | Alteração |
| --- | --- |
| `febde9c` | perf(emprestimos): evita consultas repetidas nas opcoes |
| `690d492` | refactor(usuarios): separa consulta do historico institucional |
| `90fe37d` | refactor(notificacoes): separa apresentacao do painel |
| `61bfdce` | fix(notificacoes): evita polling duplicado e respostas obsoletas |
| `79f6e78` | fix(notificacoes): restringe navegacao a destinos internos |
| `8b1177f` | refactor(frontend): reutiliza normalizacao e iniciais compartilhadas |
| `dde7415` | refactor(css): remove regras de perfil sem consumidores |

Os hooks e a barreira `Staged` passaram em cada commit, sem `--no-verify`. Na revisão final, os 199 testes JavaScript e os 15 bundles foram confirmados novamente; a evidência Java permanece a já registrada nos lotes. Nenhuma credencial, arquivo acadêmico privado, relatório gerado, dependência instalada ou log entrou no índice.

### Cópias temporárias

Após os commits, a remoção das worktrees `C:\Pasta_programador\Biblioteca-release-0.5.3` e `C:\Pasta_programador\Biblioteca-auditoria-qualidade` foi autorizada. A conferência de nomes mostrou somente `node_modules`, `target`, bundles CSS e Maven Wrapper JAR como ignorados. São regeneráveis; o conteúdo de fonte e os guias estão no Git. Tamanhos lógicos medidos antes da limpeza: 152,39 e 150,80 MiB, respectivamente (~303 MiB; não é medição de espaço físico alocado).

Usar `git worktree remove` a partir da pasta principal depois de comprovar árvore limpa e commits alcançáveis. A pasta principal e suas alterações anteriores não são descartáveis; as branches também permanecem. Não ler `Auth.env`, reescrever histórico ou remover tags como parte da limpeza.
