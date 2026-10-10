# Diagnóstico de qualidade e plano de refatoração

> Checkpoint técnico realizado em 8 de outubro de 2026. Este documento registra
> evidências do estado atual e orienta refatorações incrementais, sem reescrever
> o sistema nem alterar contratos por preferência estética.

## Resumo executivo

O sistema já possui uma divisão útil por domínios, DTOs de entrada e saída,
serviços transacionais, regras de segurança e uma suíte automatizada estável.
Não é um código sem arquitetura. O principal risco atual está no crescimento
desigual: o frontend acumula módulos grandes e convenções diferentes, enquanto
alguns domínios do backend se conhecem nas duas direções.

Baseline encontrado antes desta refatoração:

- 98 tipos Java de produção, além de 9 arquivos `package-info.java`;
- 19 arquivos JavaScript, com aproximadamente 6,9 mil linhas;
- 75 testes aprovados em 17 classes;
- 17 testes estruturais ou de integridade de recursos;
- nenhum teste comportamental de JavaScript e nenhuma medição de cobertura;
- 14 arquivos de upload versionados junto com o código;
- somente 2 classes Java com logger e 40 chamadas `console.*` no frontend;
- ciclos estáticos entre domínios, como `emprestimo` ↔ `notificacao` e
  `reserva` ↔ `notificacao`.

O número de testes não deve corresponder ao número de funções. Um bom teste
protege comportamento, regra ou contrato observável; várias funções auxiliares
podem ser exercitadas pelo mesmo cenário. A lacuna real é outra: `reserva` e
`notificacao` não possuem testes de serviço dedicados, e boa parte do frontend
é protegida apenas por buscas de texto nos arquivos.

## Achados priorizados

| Prioridade | Evidência | Risco | Direção recomendada |
| --- | --- | --- | --- |
| Crítica | `perfil.js` e `perfil-dados.js` controlavam o mesmo modal; o primeiro ainda continha ações simuladas | Dois handlers podiam responder à mesma ação e divergir | Remover o controlador legado e manter um único dono por componente |
| Alta | Utilitários de HTML, datas, capas, busca, HTTP e toast estavam repetidos | Correções parciais e comportamento inconsistente | Manter capacidades genéricas coesas em `js/compartilhado` |
| Alta | Há dependências bidirecionais entre domínios e `compartilhado` importa domínios concretos | Mudanças locais propagam e dificultam testes isolados | Introduzir portas/eventos de aplicação ou serviços de orquestração; impedir novos ciclos por teste de arquitetura |
| Alta | `ddl-auto=update` é o padrão e não há migrações versionadas | Alterações de schema não são reproduzíveis nem auditáveis em produção | Adotar Flyway ou Liquibase antes da primeira implantação comercial |
| Alta | O frontend ainda não possui testes; no Java, a cobertura atual é 73,6% de linhas e 52,5% de desvios | Regressões de interface e ramificações pouco exercitadas podem passar apesar da suíte verde | Testar utilitários e fluxos críticos; usar cobertura como diagnóstico, não como meta cega |
| Média | Arquivos JavaScript chegam a mais de mil linhas e o frontend tem mais linhas que o backend Java | Alta carga cognitiva e responsabilidades misturadas | Separar por caso de uso e componente, mantendo estado privado por módulo |
| Média | 14 uploads de execução estão em `src/main/resources/static/uploads` | Crescimento do repositório e mistura de dados com artefatos | Migrar amostras necessárias para fixtures nomeadas e ignorar uploads de execução |
| Média | Logs de backend são raros e o frontend usa `console.*` sem política | Diagnóstico de produção inconsistente e ruído local | Definir eventos operacionais, níveis e contexto; nunca registrar senha, token ou conteúdo sensível |
| Média | A documentação contava 96 tipos, mas o catálogo já descrevia 98 | Documentação perde confiabilidade | Validar contagens e links automaticamente no build |
| Baixa | Getters, setters, métodos derivados do Spring Data e contratos OAuth permanecem em inglês | Tradução mecânica quebraria convenções e integrações | Tratar esses nomes como exceções técnicas explícitas |

## Padrão de linguagem

O português é o idioma do domínio, do código autoral e da documentação. Devem
ser escritos em português nomes de casos de uso, variáveis, funções internas,
mensagens e comentários.

Permanecem no idioma exigido pela tecnologia:

- métodos JavaBeans (`get...` e `set...`);
- consultas derivadas do Spring Data (`findBy...`, `existsBy...`);
- métodos implementados de APIs (`loadUser`, por exemplo);
- termos e contratos externos como OAuth, OIDC, HTTP, JSON e nomes de campos de
  bibliotecas;
- seletores CSS e atributos HTML já publicados, até que exista uma migração
  coordenada entre HTML, CSS e JavaScript.

Essa fronteira evita uma renomeação ampla que gere risco sem melhorar o domínio.
Código novo não deve introduzir sinônimos para um conceito já nomeado.

## Avaliação por princípio

- **CLEAN:** a divisão por domínio é uma boa base, mas ciclos e serviços com
  mais de uma responsabilidade enfraquecem as fronteiras.
- **DRY:** havia repetição concreta no frontend; a centralização deve ocorrer
  apenas depois da segunda ocorrência comprovada.
- **KISS:** o projeto usa uma pilha direta e renderização no servidor, o que é
  adequado ao escopo. Uma nova framework de frontend não se justifica agora.
- **YAGNI:** recursos simulados e código legado devem sair; abstrações devem
  nascer de casos existentes, não de possibilidades futuras.
- **coesão e baixo acoplamento:** cada modal, tarefa agendada e regra de negócio
  deve ter um único dono identificável.

## Dependências

Depois da retirada do console H2, o projeto possui 14 dependências diretas:
11 de aplicação e 3 exclusivas de teste. As dependências restantes possuem uso
identificável:

- Web, Thymeleaf, Security, OAuth2, Validation e Data JPA formam a aplicação;
- PostgreSQL é o driver de produção;
- Actuator fornece o endpoint operacional protegido em `ConfiguracaoSeguranca`;
- Cropper.js atende os dois editores de imagem;
- DevTools é opcional e voltado ao desenvolvimento;
- H2 agora existe somente no classpath de testes;
- os dois starters de teste atendem testes gerais e MVC no Spring Boot 4.

`maven-dependency-plugin:analyze` marca starters como “não usados” porque o
código importa seus artefatos transitivos. Esse aviso, isoladamente, não prova
ociosidade. Toda remoção deve ser confirmada pela árvore de dependências, busca
de uso, teste limpo e conteúdo do artefato final.

## Distribuição atual dos testes

| Área | Testes | Observação |
| --- | ---: | --- |
| Usuário e autenticação | 32 | Melhor cobertura atual, incluindo OAuth e upload de avatar |
| Acervo | 9 | Serviço, API e upload |
| Preferências | 9 | Configuração e identidade visual |
| Empréstimo e renovação | 26 | Criação, devolução idempotente, exclusão, prazos, autorização, reservas concorrentes e decisões de renovação |
| Tratamento compartilhado | 2 | Contratos básicos de erro |
| Smoke/contexto | 2 | Inicialização e renderização das páginas principais |
| Arquitetura e recursos | 18 | Estrutura e presença de contratos; não substituem testes de comportamento |
| Reserva | 11 | Criação, duplicidade, expiração, autorização, transições administrativas e cálculo dos prazos expostos pela API |
| Notificação e lembretes | 11 | Conteúdo, leitura, pertencimento, janelas temporais e prevenção de reenvio |

Total atual: **120 testes aprovados**. O relatório JaCoCo mediu **73,6%**
das linhas, **52,5%** dos desvios e **70,9%** dos métodos Java. Esses números são
um mapa de investigação; cobertura de mutações ainda não é medida.

Os serviços de empréstimo e renovação atingiram **98,4% das linhas**; o fluxo de
locks usado pelas duas decisões de renovação também foi centralizado. As próximas
lacunas prioritárias são os contratos HTTP administrativos, `ServicoNotificacao`
(62,3%) e `ReservaService` (71,9%). Classes de integração como
`ServicoUsuarioOidcGoogle` exigem testes próprios, mas sua baixa cobertura não deve
receber prioridade maior que regras de circulação do acervo.

## Checkpoint da modularização JavaScript

Em 9 de outubro de 2026, as primeiras etapas de desacoplamento da interface
foram aplicadas:

- utilitários, CSRF e toast passaram a usar módulos ES nativos;
- as APIs internas `window.Biblioteca`, `window.toast`, `window.csrfFetch`,
  `window.profileAvatar`, `window.carregarEmprestimos` e
  `window.prepararEdicao` foram removidas;
- login e cadastro passaram a compartilhar um único componente de senha;
- o handler inline do repositório foi substituído por delegação de evento;
- API e filtros de obras foram extraídos e hoje pertencem ao contexto
  `js/acervo`;
- acesso HTTP e regras puras de empréstimos foram extraídos para
  `js/emprestimo`, reduzindo o orquestrador de 924 para 798 linhas;
- acesso HTTP e regras de notificações foram extraídos para
  `js/notificacao`, reduzindo o componente de 665 para 572 linhas;
- o resumo mensal passou a considerar somente devoluções efetivamente ocorridas
  no mês de referência, e filtros sem período deixaram de descartar registros
  sem data;
- destinos recebidos pelas notificações são validados antes da navegação, com
  rejeição de URLs externas, relativas a protocolo ou executáveis;
- API, regras e editor de recorte das preferências foram extraídos para
  `js/preferencia`, reduzindo o componente de 1.138 para 660 linhas;
- formulário, capa e modal de exclusão do repositório foram separados em módulos,
  reduzindo o orquestrador de 810 para 124 linhas e removendo seu controle
  duplicado da sidebar móvel;
- tabela, filtros, abas e indicadores de empréstimos foram encapsulados em um
  painel próprio, reduzindo `emprestimos.js` de 798 para 448 linhas e eliminando
  o handler de erro embutido nas imagens geradas;
- reservas do perfil foram separadas em API, painel e modal de cancelamento,
  reduzindo `perfil-reservas.js` de 628 para 79 linhas;
- a fila administrativa passou a ter API e apresentação próprias, reduzindo
  `emprestimos-reservas.js` de 499 para 229 linhas e isolando reservas de
  renovações no transporte;
- imports relativos, globais internos e handlers inline passaram a ser
  protegidos por testes de arquitetura;
- vinte e três testes JavaScript executam com o test runner nativo do Node, sem novas
  dependências de produção ou desenvolvimento.

Em 10 de outubro de 2026, os módulos já desacoplados de acervo, empréstimos,
reservas, notificações e preferências foram migrados das pastas técnicas
`js/funcionalidades` e `js/components` para contextos de domínio próprios. Cada
contexto passou a reunir seus pontos de entrada e as camadas internas `api`,
`regras` e `componentes`, mantendo ES Modules nativos e sem alterar os contratos
HTTP. Notificações também passaram a ter um ponto de entrada mínimo, separado do
componente responsável pelo painel e pelo polling.

Na mesma etapa, capacidades transversais foram movidas para `js/compartilhado`.
O agregador `components/biblioteca.js` foi removido e suas responsabilidades
foram separadas em módulos de HTTP, datas, textos e recursos. CSRF, toast, campo
de senha, cabeçalho e sidebar também passaram a compor explicitamente essa
fronteira compartilhada.

Por fim, as entradas de acervo e usuário foram movidas para seus respectivos
contextos e o antigo `script.js` passou a ser
`js/configuracao/inicializacao.js`. Com isso, a raiz de `js` deixou de misturar
pontos de entrada de domínios diferentes.

A suíte possui agora **123 testes Java e 23 testes JavaScript**. Os fluxos de
perfil são os próximos candidatos prioritários para separar renderização,
modais e estado da interface.

## Plano incremental

### Etapa 1 — estabilizar e retirar divergências

- **concluído:** centralizar utilitários repetidos do frontend;
- **concluído:** remover controladores legados;
- **em andamento:** remover logs de depuração e definir logs operacionais;
- eliminar dependências comprovadamente sem uso;
- manter testes e documentação sincronizados.

### Etapa 2 — cobrir riscos do negócio

- criar testes de serviço para reserva, notificação e expiração;
- cobrir transições inválidas, concorrência e idempotência;
- adicionar testes de contrato para endpoints administrativos;
- **iniciado:** testar JavaScript crítico; utilitários e regras puras de
  empréstimos, notificações, preferências e repositório possuem suíte nativa,
  enquanto o fluxo de renovação do perfil permanece pendente;
- produzir relatório de cobertura e revisar lacunas por risco, sem impor uma
  porcentagem arbitrária.

### Etapa 3 — corrigir fronteiras

- mapear e quebrar um ciclo de domínio por vez;
- retirar composição de domínios do pacote `compartilhado`;
- substituir mapas genéricos de resposta por DTOs explícitos;
- reduzir serviços grandes extraindo regras puras e testáveis;
- desabilitar `open-in-view` depois que as views deixarem de depender de
  carregamento tardio.

### Etapa 4 — preparar operação comercial

- versionar o banco com migrações;
- definir perfis de configuração para desenvolvimento, teste e produção;
- estabelecer logs estruturados, métricas e alertas úteis;
- armazenar uploads fora do artefato da aplicação;
- automatizar verificação de dependências, cobertura, arquitetura e recursos no
  pipeline de integração.

## Critério de pronto para cada refatoração

Uma refatoração só termina quando:

1. preserva ou explicita a mudança de comportamento;
2. possui teste proporcional ao risco alterado;
3. não cria uma nova dependência circular;
4. remove a implementação substituída;
5. atualiza documentação e contratos afetados;
6. passa pela suíte completa sem logs de depuração acidentais.
