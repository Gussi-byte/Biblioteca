# Contexto, arquitetura e estado

## Checkpoint

**Referência: 22/11/2026.** Confirmar Git e infraestrutura ao retomar.

**Hotfix atual — Java4Shell:** usuário solicitou atualização e reinício da
aplicação Docker. Base: `3f7087557cb64d8c202e90081962ac159b5577ff`, PR #58,
produção 0.5.1/V16 confirmada pelo
[deploy 44773087676](https://github.com/Gussi-byte/Biblioteca/actions/runs/44773087676).
Nova branch `fix/java4shell-temurin-27`, versão 0.5.2 em preparação. Spring
permanece 4.1.3; sem migration ou mudança de fluxo. JDK/JRE Docker e CI passam
para Temurin 27.0.1.1+4, com digests oficiais fixados e conferência da JVM antes
e depois da troca. O bytecode permanece 26 para limitar a mudança ao runtime.
Testes, Verifly, PR/CI e deploy deste hotfix ainda precisam ser concluídos.
Validação inicial: 23 testes de workflow/changelog aprovados, um cenário de
symlink ignorado no Windows; 14 bundles CSS e barreira de 809 arquivos aprovados.
Sem Docker local disponível: os smokes Linux pertencem ao CI. O Java Oracle
local detectado foi 27.0.1.0.3; isso não é o build corrigido de produção.
Os registros anteriores abaixo são históricos e não substituem este estado.

**Estado atual de 19/11:** 0.5.1 publicada no código em `main`, `develop` e
`feature/multibiblioteca`, todas em `3fae4e9a940bc598a9a153bd4a89e4ee35df6d3f`.
A publicação direta em main foi excepcional e autorizada para essa entrega.
[CI 44606938482](https://github.com/Gussi-byte/Biblioteca/actions/runs/44606938482)
aprovou testes, PostgreSQL, análise de dependências/imagem e runtime Docker;
o deploy foi bloqueado pela autenticação SSH antes dos comandos de instalação.
A chave passou a ser interpretada, mas o servidor ainda recusou a autenticação
por chave pública. Produção permanece na última versão comprovada, 0.5.0.
`docs/desenvolvedor/pedido.md` é documento local do usuário, fora da publicação.

**Retomada de publicação em 20/11:** usuário autorizou publicar main e os
patches recentes. O diagnóstico somente leitura
[44770464553](https://github.com/Gussi-byte/Biblioteca/actions/runs/44770464553)
autenticou por SSH e consultou o servidor com sucesso: a nova chave foi aceita.
Isso resolve o bloqueio de autenticação, sem provar sucesso do próximo deploy
nem implementar pinning da identidade do host. Integrar o patch Spring somente
após Verifly/CI; preservar backup pré-Flyway, prontidão, rollback e promoção
condicionada à saúde do deploy.

**Atualização Spring em preparação:** branch `fix/spring-boot-4.1.3`, baseada
em `3fae4e9`. Parent 4.1.2 → 4.1.3; Framework 7.0.11, Security 7.1.3,
Hibernate 7.4.15.Final e Jackson 3.1.8 conferidos no JAR. Sem mudança da versão
da aplicação (0.5.1), Java, banco ou migrations. Validação em checkout temporário,
com npm ci/build CSS, 403 testes Java (zero falhas/erros, um PostgreSQL ignorado)
e empacotamento/cobertura concluídos. JDK local 27, compilação release 26;
CI Java 26 e nova aprovação Verifly ainda pendentes. Não atribuir correção de
CVE específica sem identificar o aviso correspondente. Trivy 0.76.2 com base
atualizada em 19/11 verificou 73 pacotes Java do JAR, sem achados HIGH/CRITICAL;
não inclui o sistema operacional da imagem Docker. Barreira de integridade
aprovou 808 arquivos. Sem commit/push deste lote.

**Demonstração temporária encerrada em 20/11:** ngrok desligado por pedido do
usuário; nenhum processo do agente ou listener da porta 4040 permaneceu.
A aplicação local foi preservada. Credenciais e logs da demonstração ficam
em TEMP, fora do Git. O build isolado não substituiu seu JAR Spring 4.1.2.
Os detalhes abaixo registram os lotes que compuseram 0.5.1; indicações antigas
de alterações locais não substituem este estado atual.

**Responsividade local de 19/11:** administração com título menor em notebooks
e menu regular de três/duas colunas; logs com indicadores em quatro/duas/uma
colunas conforme largura, filtros adaptáveis, diário com quebra de rotas,
setas abaixo do gráfico no celular e modal contido na tela. Regras específicas
consolidadas em `logs-responsive.css`, somente para tela; impressão preservada.
32 testes Java de arquitetura/integridade, 16 testes JS de logs e 14 bundles
aprovados. Inspeção Chrome com templates/renderizadores reais e dados sintéticos
em nove larguras (320–1440 px), ambos os temas, modal mobile e texto a 200%,
sem rolagem horizontal. Fontes/ícones externos, autenticação e backend não fazem
parte dessa prova visual. Sem commit, push ou deploy deste lote; aguarda revisão
visual do usuário.

Refino adicional de 19/11: faixa de notebook
ampliada até 100rem (1600 px no tamanho de texto padrão), com três colunas;
até 48rem, duas; acima de 100rem, seis. Logs acompanham a faixa ampliada e
título do banner usa escala fluida. Matriz Chrome com templates/JS reais e
dados sintéticos: 40 larguras de 320 a 1920 px, ambos os temas, Google Sans e
Font Awesome carregados; 80 cenários sem rolagem horizontal ou corte das abas.
Inclui pontos 1280/1281, 1300/1309 e 1600/1601, além de texto 125% em 320 px,
150% em 640 px e 200% em 1280 px. Prova de viewport, sem equivalência a teste
em aparelho físico, Safari/iOS ou autenticação real. 14 bundles verificados;
aguarda revisão visual, sem commit/push/deploy.

Acabamento atual do menu: contornos visíveis por aba em desktop, notebook e
mobile; ícone/título centralizados e altura mínima padrão de 52 px. Usuários,
Bibliotecas e Feedback têm aparência desativada e `aria-disabled`; não abrem
por clique, teclado ou atalho. “Em breve” entra antes do ícone/título com
deslizamento para a esquerda e destaque em gradiente; em mobile, fica abaixo
do título para caber no botão. Aparece no hover/foco e permanece visível em
toque; movimento reduzido respeitado. Setas podem focar essas abas sem trocar
o painel; Visão geral, Relatórios e Logs continuam funcionais. Banner mobile
com última consulta à esquerda e “← Voltar” à direita. Diário compacto mantém
rota em duas linhas, data, HTTP/duração e modal completo. Agrupador experimental
removido. WARN do arquivo opcional do DevTools diagnosticado sem silenciar logs.
Validação funcional anterior: 36 testes Java de arquitetura/integridade/renderização
e 21 testes JS de navegação/logs aprovados. Alterações seguem locais, sem commit
ou deploy; a inspeção de viewport usa dados sintéticos, sem equivalência a
aparelho físico ou autenticação real.
Acabamento conferido no Chrome em 26 cenários (320–1920 px, ambos os temas),
com Google Sans/Font Awesome carregados: contornos visíveis, tag sem colisão,
altura estável no hover e preferência de movimento reduzido respeitada.
14 bundles recompilados e verificados.
Gráfico mobile refinado: período com data/hora separados, controles nomeados,
legendas em caixas e grade menos densa. SVG acompanha ambas as dimensões sem
nova consulta; zeros seguem nas linhas, com círculos somente nas ocorrências.
17 testes JS de logs e prova Chrome em 16 cenários (320–1920 px, ambos os temas)
aprovados, incluindo navegação temporal e desenho contido no viewport.

**Ajuste local de 18/11:** contraste do autofill de login/cadastro uniformizado
ao fundo dos campos, inclusive no foco e na troca claro/escuro, com pequeno
recuo interno no texto. Chrome com autofill simulado confirmou sincronização
em 168 quadros dos dois bundles e movimento reduzido sem transição; não é
teste da prévia do gerenciador real de senhas. 14 bundles verificados.
Sem mudança funcional de autenticação, commit, push ou deploy neste ajuste.

| Dimensão | Estado comprovado |
| --- | --- |
| Versão / schema | Código 0.5.2 em preparação; produção comprovada 0.5.1/V16 |
| Base do incremento | `3f7087557cb64d8c202e90081962ac159b5577ff`, merge da PR #58 em main |
| Branch local | `fix/java4shell-temurin-27` |
| Main | `3f7087557cb64d8c202e90081962ac159b5577ff`; develop/multibiblioteca devem ser conferidas separadamente |
| Último deploy comprovado | [Actions 44773087676](https://github.com/Gussi-byte/Biblioteca/actions/runs/44773087676), versão 0.5.1 em 20/11 |
| Imagem publicada | Digest registrado no job de promoção da execução acima; não confundir com imagem candidata do hotfix |
| Escopo autorizado atual | Corrigir a JVM para 27.0.1.1+4 e recriar a aplicação de produção, preservando Verifly, CI, prontidão e rollback |

**Mitigações integradas em develop, sem publicação nova:** PR #57, revisada
pelo usuário e integrada antes desta feature. Cancelamento de validações
substituídas, serialização de produção e conferência do SHA,
retenção de dumps, prontidão HTTP, promoção de tags após deploy saudável,
saúde do diário, endpoint de série dos logs, identidade durante a mesma
requisição e consolidação documental.

Verifly aprovou a origem `7321aeeec2772a07506b9c9c9a65cc1b2b1ef25a`, com árvore
idêntica ao merge; [CI pós-merge 43868903960](https://github.com/Gussi-byte/Biblioteca/actions/runs/43868903960)
aprovado, incluindo PostgreSQL/Linux. Essa aprovação não cobre alterações
locais posteriores. Main/deploy não avançaram nesta etapa.

**Incremento local atual:** acesso identificado por texto na navbar e modo
claro/escuro para início, galeria, login, cadastro e administração do portal.
Preferência por conta via GET/PUT `/api/usuarios/me/tema-portal`, protegida por
sessão/CSRF; visitante mantém preferência local. V16 cria tabela isolada do
perfil. Bibliotecas preservam white label. Tokens e componentes compilados
por Lightning CSS; nenhuma dependência nova ou alteração de permissão.
Refinamentos locais: ícones distintos de sol/biblioteca, ornamentos afastados
dos títulos e modo compacto da galeria em lista, com adaptação mobile.
Galeria usa um interruptor de exibição com dois ícones, indicador deslizante
e estado acessível; azulejos têm contraste/relevo no modo escuro, preservando
grupos `fill="none"` para evitar preenchimentos triangulares. O teste HTTP revelou criação
tardia da sessão no login; o fragmento CSRF foi antecipado ao head, como no cadastro.
Contrato detalhado em [frontend](frontend-e-pipeline.md#aparência-do-portal).

**Lote de segurança local, separado da aparência:** CSP passa a bloquear scripts
inline/remotos/eval e handlers inline; formulários restritos à origem e ao
provedor Google. Demais recursos continuam em Report-Only, com compatibilidade
de blob: nos recortes e fotos Google. 36 testes Java e prova sintética Chrome
aprovados; contrato e limites em [segurança](seguranca-e-recuperacao.md#csp-endurecimento-local-de-17112026).
Sem dependências, banco ou infraestrutura novos nesse lote CSP. A exposição direta
relatada pelo pentest continua pendente da infraestrutura; este lote não a fecha.

**Lote anterior de tema por conta:** 111 testes Java e 139 JavaScript aprovados;
Chrome sintético confirmou bootstrap, gravação com CSRF e Cropper sob CSP.
V16 testada em H2 vazio e upgrade V15; PostgreSQL e CI não executados neste lote.
A preferência exige EXPECTED_FLYWAY_VERSION=16 no workflow, além da refatoração
de CI descrita abaixo. Dois logins reais coexistiram; logout
de um não encerrou o outro. O lote seguinte limita sessões e protege páginas
antigas; a seleção institucional ainda é compartilhada entre abas. Contrato
em [segurança](seguranca-e-recuperacao.md#dispositivos-abas-e-aparência-da-conta).

**Sessões e abas, lote local:** decisão do usuário: três sessões por conta,
encerrando a menos recentemente usada no novo login. Contagem global por ID
para senha/Google/Remember-Me; expiração 401/aviso de login e eventos Servlet.
Mutações/login/logout ordenados por sessão, snapshots por request e marcador
de página antiga (409). Contextos OAuth agora vinculados ao state com limite
de cinco e validade de dez minutos. Sem dependência ou migration adicional.
Abas ainda não mantêm bibliotecas independentes: clientes legados sem marcador
e leituras seguem a seleção da sessão; não prometer isolamento total.

Na disputa real de circulação, ausência de exemplar elegível estava resultando
em erro interno. Corrigida para conflito 409, assim como cancelamento de
reserva já alterada. Cinco cenários de duas transações H2 verificam uma única
confirmação e consistência final; há deadlock controlado por rollback, cuja
ordem de locks/frequência deve ser revista no PostgreSQL. Achado separado:
`/api/usuarios/me` de conta global sem vínculo ainda depende do contrato
institucional e pode retornar 500; não corrigido neste lote de sessões.

**Validação final de sessões/circulação em 17/11:** `mvnw.cmd --batch-mode test`
executou 403 testes Java, sem falhas/erros e com um teste PostgreSQL ignorado
por ausência de ambiente descartável configurado. `npm.cmd run test:js` aprovou
142 testes; `check:css` confirmou 14 bundles; barreira de integridade aprovou
809 arquivos e `git diff --check` passou. Inclui HTTP real com clientes/cookies
independentes, concorrência do registro de sessões, callbacks OAuth simulados
e cinco disputas transacionais de circulação em H2. Não comprova concorrência
no PostgreSQL, autenticação externa Google, ambiente com réplicas ou carga de
produção. Sem novo Verifly, CI remoto, commit, push ou deploy desse lote.

**SSH no workflow:** exigência de `SERVER_FINGERPRINT` removida localmente
por solicitação explícita do usuário em 17/11. Chave privada, guard de main/SHA,
trava de produção e demais checks permanecem. A04 continua risco aberto;
remoção não foi publicada nem validada contra o servidor remoto.

**Simplificação local do CI:** três blocos remotos extraídos para
`scripts/deploy/`, enviados pelo helper com Bash/heredoc literal; diretórios por
ambiente, sem nova cópia no servidor ou dependência. Os seis jobs, gatilhos,
checks, validações, serialização e recuperação permanecem. BuildKit v2 com
cache escrito só em main e consultado pelos PRs; desempenho/custo ainda não
medidos remotamente. 17 testes de CI aprovados, um caso de symlink condicionado
à permissão do Windows e oito testes Java de integridade aprovados.
Actionlint 1.7.12, ShellCheck 0.11.0 e Bash sem achados nos arquivos alterados.
Deploy/SQL simulados; sem conexão de produção, novo CI ou Verifly nesta etapa.

**Evidências anteriores da aparência, complementadas pela validação final acima:**

- 130 testes JavaScript aprovados, incluindo seis cenários do tema.
- 46 testes Java direcionados aprovados: arquitetura frontend/pacotes,
  integridade de recursos e renderização HTTP real com H2/CSRF.
- 14 bundles compilados e verificados. Impressão mantém variante clara.
- Inspeção Chrome headless com HTML estático de verificação, assets reais e
  dados sintéticos: início, galeria, login, cadastro, administração e logs em
  320, 390 e 1440 px, sem rolagem horizontal. Não equivale a E2E autenticado;
  Thymeleaf real é coberto separadamente pelo teste HTTP.
- Alternância e preferência persistida verificadas no navegador. Contrastes
  ajustados por camada, preservando fotografias e logotipos.
- Refinamento compacto: sete testes existentes da galeria aprovados; inspeção
  em 320, 390, 768 e 1440 px nos dois temas, com nome longo e imagem ausente.
  Nos exemplos verificados, cards menores, sem rolagem lateral, com botões
  de pelo menos 44 px e os mesmos formulários de acesso.

A suíte completa anterior contou 369 testes Java no CI e 124 JavaScript;
este lote usa testes direcionados, sem alegar nova execução integral. Não
houve carga, DAST, avaliação de produção ou nova inspeção Verifly neste lote.
Java local 27; alvo/CI 26. Docker indisponível nesta sessão local.

**Retomada:**

1. Revisão visual do usuário nos dois temas, especialmente SVGs, modais e
   telas autenticadas. Corrigir divergências com alterações locais pequenas.
2. Manter alterações de aparência e segurança em lotes revisáveis separados.
   Separar também a extração de scripts/cache do lote de aparência; conferir
   os dois smokes reais e medir cache frio/quente no CI autorizado.
   Commit/push/PR dependem de autorização própria. Executar
   Verifly sobre o SHA final e CI, preservando gates e separação de lotes.
3. Confirmar com a infraestrutura a exposição direta e o transporte protegido.
   SSH usa a chave privada; a fingerprint deixou de ser requisito local por
   decisão do usuário, mantendo o risco A04 documentado.
4. Integração em main dispara deploy e exige autorização própria.
   Publicação exige o fluxo de [workflow](workflow-qualidade-git.md) e
   [segurança](seguranca-e-recuperacao.md).

## Produto e limites de entrega

| Contexto | Implementado | Em planejamento |
| --- | --- | --- |
| Portal público | Início, FAQ, acesso recente, galeria pública, perfil, edição de foto e autenticação central | Transparência completa, convites e criação/aprovação de bibliotecas |
| Galeria | Busca local por nome/cidade/endereço, ordenação, 12 cards/página, modal de detalhes | Distância, agenda de funcionamento e aberto/fechado calculado |
| Administração global | Visão geral, relatórios e logs | Gestão nas abas Usuários, Bibliotecas e Feedback; são placeholders |
| Biblioteca | Catálogo, acervo, circulação, gestão de vínculos, notificações e white label | Evolução da separação institucional e eliminação dos fallbacks legados |

A aba privada não enumera bibliotecas privadas reais. Recursos indisponíveis
não devem simular autorização, horários, localização ou ações concluídas.
“Autenticado” não significa que o e-mail local foi confirmado.

## Mapa do backend

Raiz: [com.library.demo](../../src/main/java/com/library/demo).
Organização por feature; camadas usuais `dominio/aplicacao/persistencia/web`.

| Módulo | Escopo |
| --- | --- |
| `biblioteca` | Instituição, visibilidade, contexto, vínculo e relatório da rede |
| `usuario` | Identidade global, autenticação, foto e gestão |
| `catalogo` | Obra/edição e importação Open Library |
| `acervo` | Registro, exemplar, capa e compatibilidade legada |
| `emprestimo` | Empréstimo, renovação, devolução e atendimento de reserva |
| `reserva` | Solicitação e decisão administrativa |
| `notificacao` | Mensagens, eventos e lembretes agendados |
| `preferencia` | Tema e identidade institucional |
| `integracao` | Referências externas |
| `observabilidade` | Metadados HTTP, diário privado e consulta |
| `compartilhado` | Exceções e contratos sem importar negócio |
| `configuracao` | Segurança, propriedades, relógio e recursos web |

Referências de classes e suas funções:
[arquitetura para desenvolvedores](../desenvolvedor/arquitetura.md).
Persistência operacional PostgreSQL; `open-in-view=false`;
Flyway comum + variante por vendor; Hibernate apenas valida.

### Limites reais da arquitetura

Entidades usam JPA, alguns serviços dependem diretamente de persistência,
e existem dependências cruzadas. A auditoria por imports explícitos encontrou
o mesmo componente cíclico de sete módulos antes/depois da atualização:
acervo, biblioteca, configuracao, emprestimo, notificacao, reserva e usuario.
Relatórios acrescentaram dependências de biblioteca para circulação.
Observabilidade depende de segurança do usuário e contratos compartilhados,
sem introduzir novo ciclo nesse levantamento.

Isso não mede reflexão nem toda dependência dinâmica. Não afirmar modularidade
somente por existir camadas. Refatorar por caso concreto, com portas/eventos
quando houver benefício; não redesenhar todo o domínio.
`GraficosRelatorioPortal` ainda calcula coordenadas SVG em DTO de aplicação:
candidato a separação futura, sem prioridade sobre correções de segurança.

## Identidade e contexto institucional

- `Usuario`: conta global.
- `VinculoUsuarioBiblioteca`: perfil e estado na instituição.
- `ContextoBibliotecaSessao`: biblioteca selecionada e validada pelo servidor.
- `Usuario.perfil` e biblioteca padrão mantêm compatibilidade; não são a
  arquitetura final desejada.

Cadastro local sempre atribui LEITOR, ignorando papel extra do cliente.
Login/cadastro local ou Google retorna ao portal com `ROLE_PORTAL`, sem
criar vínculo. Google OIDC exige identidade/e-mail verificado; login Google
não equivale a cadastro implícito.

A seleção efetiva usa POST `/bibliotecas/{slug}/acessar`, com CSRF, para
instituição pública/ativa. Visitante passa pelo cadastro/login e volta ao
portal para escolher novamente. GET legado valida/redireciona sem mutar estado.

Primeiro vínculo é LEITOR. Exceção: `ServicoVinculoBiblioteca.perfilInicial`
preserva cargo administrativo legado na biblioteca padrão quando ainda não
há vínculo. Entrar novamente não promove, rebaixa nem reativa vínculo.
Remover essa ponte exige migração/teste, não troca simples de condição.

POST `/bibliotecas/sair` preserva login/Remember-Me, troca cargos por
`ROLE_PORTAL` e conserva o último slug. POST `/logout` encerra a conta global.
Não trocar esses destinos. Administração global usa conta ativa + IDs
operacionais em `PORTAL_ADMIN_IDS`, sem herdar ADMINISTRADOR institucional.

## Gestão, circulação e dados

A gestão institucional lista apenas vínculos daquela biblioteca, inclusive
suspensos. Bibliotecário consulta histórico, envia mensagem e suspende/reativa
vínculos permitidos. Administrador pode alterar perfis, remover vínculo e
reverter alterações permitidas; preservar proteção administrativa e autoalteração.

Remoção é transacional e restrita a usuário + biblioteca: renovações,
empréstimos/reservas encerrados, histórico do alvo e vínculo.
Empréstimo ativo ou reserva pendente/aprovada bloqueia remoção.
Conta, avatar, credenciais, tokens, outras bibliotecas, notificações globais
e registros em que a pessoa atuou sobre outra são preservados.
Revalidar no DELETE; GET prévio não garante ausência de corrida.
Remoção e operações de circulação compartilham bloqueio da conta.

Suspensão local preserva login global, mas impede nova reserva, empréstimo e
renovação. Empréstimo direto ou atendimento de reserva usa disponibilidade
institucional/transação/locks; devolução preserva histórico.
A aba de devoluções filtra `[início do mês, início do próximo)` pela data
real da devolução. Não existe tarefa de apagar histórico todo mês.

Catálogo descreve obra/edição; acervo representa registro e exemplar da
instituição. Não confundir obra compartilhável com autorização sobre exemplar.
`ObraService` em compatibilidade não é sobra removível sem mapa de consumidores.

Foto é da conta global, editada somente pelo portal. Remover upload restaura
Google ou iniciais. Notificações ainda são globais, sem biblioteca_id.

## Integrações e prioridades posteriores

Open Library usa hosts fixos, timeout de conexão 3 s/leitura 8 s e intervalo
mínimo padrão 1 s. Google OIDC, fontes e recursos externos têm requisitos
próprios de privacidade e disponibilidade. Libphonenumber não verifica posse.

Grafana Cloud recebeu telemetria **local** pelo Java Agent/Alloy fora do POM.
Isso não confirma integração de produção. Não confundir relatórios de negócio,
diário técnico e observabilidade de infraestrutura.

Após mitigações: teste concorrente do primeiro vínculo, redução dos fallbacks
de contexto, confirmação de e-mail, convites privados, aprovação de bibliotecas,
E2E e avaliação de consultas da galeria (carrega coleção pública; paginação
local não limita a consulta no servidor). Novas features exigem escopo próprio.
