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
| Alta | Utilitários de HTML, datas, capas, busca, HTTP e toast estavam repetidos | Correções parciais e comportamento inconsistente | Centralizar somente regras realmente genéricas em `components/biblioteca.js` |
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

## Plano incremental

### Etapa 1 — estabilizar e retirar divergências

- centralizar utilitários repetidos do frontend;
- remover controladores legados e logs de depuração;
- eliminar dependências comprovadamente sem uso;
- manter testes e documentação sincronizados.

### Etapa 2 — cobrir riscos do negócio

- criar testes de serviço para reserva, notificação e expiração;
- cobrir transições inválidas, concorrência e idempotência;
- adicionar testes de contrato para endpoints administrativos;
- testar JavaScript crítico, começando pelos utilitários compartilhados e pelo
  fluxo de renovação do perfil;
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
