# Contexto e arquitetura

## Estado atual

- produto: Biblioteca Digital whitelabel e multibiblioteca;
- versão publicada: `0.4.3`, portal responsivo e conta central, `main` em
  `9996d165cc061dc083723b68896c7457b7bb810d`;
- Java 26, Spring Boot 4.1.2, Node 24 e PostgreSQL 16;
- schema: Flyway V1–V15;
- central administrativa e observabilidade integradas em `develop` pelo PR #52,
  merge `f587b75`; CI pós-merge aprovado na segunda tentativa;
- correções de avisos JDT e prefixos HTTP integradas em `develop` pelo PR #53,
  merge `c24e241`, com CI aprovado;
- homologação da equipe confirmada; release `0.5.0` escolhida pelo usuário,
  preparada na branch temporária `release/0.5.0` para PR em `main`;
- `main`, `develop` e `feature/multibiblioteca` preservadas; a worktree antiga
  da release foi removida e não foi criada outra pasta duplicada;
- produção ainda na 0.4.3; preparar PR não significa release ou deploy concluído;
- base funcional consolidada: `a6fb60e`;
- refactors concluídos na branch:
  - `263582b`: módulos de dados e empréstimos do perfil;
  - `f803b4a`: pacote compartilhado sem dependência de negócio;
  - `1adbc00`: templates por contexto funcional.

Checkpoint de preparação de release: 06/11/2026, sobre a base Git `2e854a2`.
Release escolhida pelo usuário: `0.4.1`. A versão é definida em `pom.xml` e
propagada ao runtime, rodapé, changelog e User-Agent da Open Library pelo build.
Preparação local não significa merge, imagem publicada, tag remota ou deploy.

Publicação concluída: tag `v0.4.1` e `main` no SHA
`04aa96fd01d6947027d445b1bc2e6ea5ee1d5c37`; origem de develop
`26ef380801f2eae583ac30894985affd3f4c4c06`. CI, imagem e deploy foram aprovados.
Patch posterior concluído: materializar CSRF antes de renderizar a galeria,
pois primeira visita sem sessão truncava a resposta HTTP. A reprodução e a
regressão HTTP real constam em `seguranca-e-recuperacao.md`. A publicação da
correção como 0.4.2 foi concluída em `main`, SHA `42942a2`, e sincronizada com
`develop`, SHA `4c30a08`. O patch não altera schema nem a política CSRF.

Checkpoint de integração de 10/11/2026: fechar os ajustes de identidade central,
vínculos locais, foto global e responsividade do portal/galeria. Destino autorizado:
`feature/multibiblioteca` → PR para `develop`, sem release, tag ou deploy.

Incremento de 11/11/2026: central administrativa em `/portal/administracao`,
com visão geral e navegação para Usuários, Bibliotecas, Relatórios e Feedback.
As abas agora alternam painéis locais sem redirecionar. Nesta primeira etapa,
Usuários, Bibliotecas e Feedback apresentam conteúdo em preparação; não simular
listagens ou ações de gestão não implementadas. Relatórios mostra o resumo
mensal dentro da central, preservando a rota completa por compatibilidade.
Relatório administrativo global preservado em
`/portal/administracao/relatorios`, com agregados de contas, bibliotecas,
vínculos e circulação. Autorização explícita por IDs de contas ativas em
`PORTAL_ADMIN_IDS`; padrão vazio nega a todos. Configuração operacional de
primeira versão, não um cadastro de cargos globais persistido. Cargos locais
não concedem acesso; não reutilizar `Usuario.perfil` como administrador do portal.

Checkpoint de 13/11/2026: aba técnica Logs na central e rota independente
`/portal/administracao/logs`, exclusiva de administradores globais. O módulo
`observabilidade` captura metadados HTTP e falhas tratadas, persiste JSONL por
Logback e consulta uma janela limitada em memória. Não usa tabelas novas nem
depende do banco para escrever o diário. A autorização do painel ainda exige
consultar a conta global no banco; indisponibilidade dele pode impedir o acesso.

Infraestrutura continua no Grafana; logs internos não incluem automaticamente
todo stdout, tarefas agendadas ou logs de bibliotecas externas. O painel não
atesta saúde global do servidor, disponibilidade externa ou segurança absoluta.
Não há novo endpoint Actuator exposto, serviço cloud nem alerta externo neste
lote. O incremento foi integrado em `develop` pelo PR #52; ainda não foi
publicado em `main`. O patch posterior de avisos não altera coleta, métricas,
retenção nem permissões: troca referências de métodos por lambdas explícitas e
concentra prefixos de rotas nos controllers, sem alterar seus endereços.

Revisão pré-deploy em 13/11/2026: suíte Java com 353 testes contabilizados
(um skip PostgreSQL), 122 testes JS e 14 bundles CSS aprovados. Autorização
global, cookies, tratamento de erros e recuperação JSONL têm cobertura local.
Sincronização, intervalo de uma hora do gráfico e layout dos detalhes foram
verificados em navegador com dados sintéticos. Evidências, correções e gates
pendentes estão em `workflow-qualidade-git.md`; não confundir revisão local com
aprovação Verifly ou liberação de produção.

## Produto e contextos

Existem dois ecossistemas de interface:

```text
Portal de Bibliotecas
  identidade global, autenticação, descoberta e acesso institucional

Biblioteca selecionada
  catálogo, acervo, circulação, perfil institucional, gestão e white label
```

O portal usa identidade neutra. Tema e marca white label começam somente após
entrar no contexto de uma biblioteca.

## Backend

O sistema é um monólito modular organizado por feature:

| Módulo | Escopo |
| --- | --- |
| `biblioteca` | instituição, portal, visibilidade, sessão e vínculos |
| `usuario` | conta global, autenticação, perfil e gestão |
| `catalogo` | obra bibliográfica, edição e catálogo externo |
| `acervo` | registro, exemplar, capa e compatibilidade legada |
| `emprestimo` | empréstimo, devolução, renovação e atendimento |
| `reserva` | solicitação e decisão administrativa |
| `notificacao` | mensagens, eventos e lembretes |
| `preferencia` | tema e identidade visual institucional |
| `integracao` | registro de referências externas |
| `observabilidade` | metadados HTTP, diário privado, consulta e resumo técnico |
| `compartilhado` | exceções e contratos transversais |
| `configuracao` | segurança e infraestrutura global |

Camadas usuais: `dominio`, `aplicacao`, `persistencia`, `web` e
`configuracao`. DTOs de entrada e saída ficam na aplicação. Controllers não
devem conter regra de negócio.

### Limites reais

A arquitetura é parcial e pragmática:

- entidades de domínio usam anotações JPA;
- `biblioteca` e `usuario` ainda se conhecem;
- `emprestimo` e `notificacao` ainda possuem dependência bidirecional lógica;
- `usuario` coordena dados de circulação para gestão;
- compatibilidade do acervo preserva o modelo legado durante a transição.

Não remover esses acoplamentos em massa. Introduzir portas, eventos ou serviços
de consulta somente com caso concreto, teste e migração incremental.

`compartilhado` está protegido por teste e não pode importar módulos de negócio.

O incremento de observabilidade preserva domínio, aplicação, persistência e web.
O controller autoriza e valida entrada; a aplicação calcula consultas e métricas;
a persistência limita memória, fila e arquivos. A camada web depende da segurança
de `usuario` e dos contratos de erro compartilhados. O diário não importa módulos
de circulação. Os acoplamentos legados listados acima não foram eliminados por
esta separação; testes de camadas não provam ausência de todos os ciclos.

## Identidade central e autoridade

Modelo atual:

```text
Usuario                       identidade global do portal
VinculoUsuarioBiblioteca      perfil e estado na instituição
ContextoBibliotecaSessao      biblioteca selecionada e validada
```

Invariantes:

- uma conta pode possuir perfis diferentes em bibliotecas diferentes;
- autoridade institucional vem do vínculo ativo;
- `Usuario.perfil` é compatibilidade, não fonte final desejada;
- `bibliotecaId`, slug ou papel enviados pelo cliente não autorizam operação;
- suspensão institucional preserva login global, perfil e notificações, mas
  bloqueia reserva, empréstimo e renovação naquela biblioteca;
- administradores protegidos não podem ser rebaixados pela gestão comum.

### Portal implementado

- `/` e `/portal` exibem o portal público;
- somente instituições públicas e ativas podem ser selecionadas;
- seleção efetiva usa `POST /bibliotecas/{slug}/acessar` com CSRF;
- `GET` legado apenas valida e redireciona, sem mutar sessão ou criar vínculo;
- login e cadastro são centrais em `portal/autenticacao/`;
- autenticar/cadastrar não cria vínculo institucional; login local e Google
  retornam a `/portal` com autoridade `ROLE_PORTAL`, sem cargo de biblioteca;
- entrada explícita autenticada cria/recupera o vínculo e atualiza as autoridades;
- visitante que tenta entrar vai ao cadastro/login e depois retorna ao portal,
  onde escolhe novamente a biblioteca, sem entrada automática;
- `POST /bibliotecas/sair` exige autenticação/CSRF, preserva sessão e Remember-Me
  e troca os cargos institucionais por `ROLE_PORTAL`. O slug permanece como
  último acesso; os fallbacks de contexto legados ainda existem;
- somente “Sair da conta” no perfil do portal usa `/logout` e encerra a sessão;
- primeiro acesso autenticado pode garantir vínculo idempotente `LEITOR`;
- a última biblioteca válida pode aparecer como atalho no portal.

A descoberta fica em `/portal/bibliotecas`: filtros locais por texto, cidade e
bairro/endereço; ordenação por nome; paginação de 12 cards; detalhes em `dialog`
nativo; entrada por POST com CSRF. Somente bibliotecas públicas ativas são
publicadas. A aba privada ainda é uma explicação sem dados reais. Horários,
distância e status aberto/fechado não são calculados: o modal mostra
“Não informado” e filtros futuros permanecem desativados.

Conta local nova recebe `Usuario.perfil = LEITOR`, independentemente de campo
extra `perfil` enviado no cadastro. A entrada em outra biblioteca cria vínculo
LEITOR mesmo para conta com perfil legado administrativo. **Exceção atual:** na
biblioteca padrão, `ServicoVinculoBiblioteca.perfilInicial` preserva o perfil
legado de uma conta administrativa sem vínculo. Vínculos existentes não são
promovidos, rebaixados ou reativados pela entrada. Não remover essa ponte de
compatibilidade sem migração dos perfis legados e testes.

### Lacunas planejadas

- papel próprio de administrador do portal;
- solicitação, análise e aprovação de nova biblioteca;
- criação do vínculo `ADMINISTRADOR` para o solicitante aprovado;
- convite de uso único para bibliotecas privadas;
- área central `Minha conta` e `Minhas bibliotecas`;
- remoção segura dos fallbacks de `Usuario.perfil` e biblioteca padrão;
- teste concorrente da criação do primeiro vínculo.

## Fluxos principais

### Cadastro e login

Conta local usa BCrypt. Google OIDC exige identidade e e-mail verificado; login
Google não cria conta implicitamente. Remember-Me usa token persistente JDBC,
revogável, separado da senha. A chave precisa ser estável em produção.
“Autenticado” não significa e-mail local confirmado. O cadastro local ainda
não comprova posse do e-mail. Vincular Google pelo perfil institucional conserva
o retorno ao perfil; login/cadastro Google normal retorna ao portal.

### Gestão de usuários

Bibliotecário consulta histórico, envia mensagem e suspende/reativa vínculos.
Administrador também altera perfil, remove vínculo e reverte alterações
permitidas. A listagem parte exclusivamente de `usuario_biblioteca`, incluindo
vínculos suspensos para permitir reativação; contas só do portal ficam de fora.

O DELETE administrativo existente remove apenas o vínculo e o histórico encerrado
do usuário na biblioteca atual: renovações, empréstimos, reservas e alterações
em que ele é o alvo. Conta, credenciais, avatar, tokens persistentes e vínculos/
históricos de outras bibliotecas são preservados. A caixa de notificações ainda
é global, sem `biblioteca_id`; não apagá-la por esta operação nem inferir a origem
por texto. Registros em que o usuário foi operador de outra pessoa permanecem.

Bloquear remoção com empréstimo ativo ou reserva pendente/aprovada; manter as
proteções de administrador e de autoalteração. Toda limpeza é transacional,
respeita FKs (renovações → empréstimos → reservas → histórico → vínculo) e usa
sempre usuário + biblioteca. A criação de vínculo e novas operações de circulação
compartilham bloqueio da conta com a remoção. Retorno posterior à instituição
pode criar novo vínculo, sem recuperar o histórico removido.

### Catálogo e acervo

Catálogo representa obra e edição. Acervo representa registro institucional e
exemplar físico. Open Library auxilia importação, mas dados externos não são
autoridade de acesso. Capas são normalizadas antes da persistência.

### Reserva e circulação

Reserva pertence à biblioteca e ao usuário. Aprovação administrativa pode ser
atendida como empréstimo. Devolução, cancelamento e renovação preservam estado e
histórico. Repositórios filtram por biblioteca e usam lock quando há disputa de
disponibilidade.

A fila administrativa abre em `Emprestados`, sem aba agregadora `Todos`.
Devoluções exibidas e contabilizadas são apenas as do mês atual, considerando a
data real de devolução. A consulta usa o relógio do servidor e o intervalo
`[primeiro dia do mês, primeiro dia do próximo mês)`. O navegador recalcula o
período à meia-noite e ao retomar uma aba. Não há exclusão mensal de dados:
histórico institucional, reservas e renovações são preservados.

## Frontend

```text
templates/
├── portal/
├── biblioteca/
└── fragments/

static/js/<feature>/
├── api/
├── regras/
├── componentes/
└── orquestrador.js

static/css/
├── entries/
├── pages/
├── components/
└── bundles/
```

Thymeleaf compõe shells e partes. ES Modules evitam globais. Lightning CSS
preserva uma cascata explícita; bundles são gerados. Portal e autenticação não
carregam tema institucional.

## Dados, arquivos e integrações

- Flyway comum em `db/migration` e PostgreSQL em `db/migration-postgresql`;
- Hibernate somente valida o schema;
- uploads fora do classpath e ignorados pelo Git;
- Google OIDC pode ficar desativado localmente;
- Open Library usa hosts fixos, timeout e intervalo mínimo;
- PostgreSQL é obrigatório em runtime; H2 serve a testes isolados.

No Windows atual, `mvnw.cmd` falha durante o bootstrap PowerShell e o Maven pode
existir no cache sem estar no `PATH`. A execução local deve resolver o
`mvn.cmd` instalado/cacheado e confirmar `--version`; o wrapper permanece
funcional no CI Linux. Corrigi-lo exige lote próprio e teste nos dois ambientes.

## Deploy

O CI executa barreira, CSS, JavaScript, Java e PostgreSQL. `main` produz imagem
no GHCR e aciona deploy SSH. Antes de migration pendente, o servidor gera dump
privado não vazio. A aplicação anterior pode ser restaurada, mas rollback de
imagem não reverte schema.

## Próximas prioridades arquiteturais

1. concluir a identidade central sem fallback institucional silencioso;
2. modelar administração do portal e criação de bibliotecas;
3. implementar convite privado seguro;
4. reduzir ciclos backend por portas/eventos comprovados;
5. modularizar shells HTML extensos sem alterar contratos;
6. ampliar observabilidade e supply-chain security;
7. manter testes de arquitetura como barreira contra regressão estrutural.

## Checkpoint de parada e integração

Lote inclui galeria, cabeçalho/rodapé compartilhados, versão global no rodapé,
changelog exclusivo do portal, refinamentos visuais e fila mensal de devoluções
sem exclusão de histórico. A revisão visual foi realizada incrementalmente pelo
usuário; responsividade ainda é um protótipo sujeito a revisão dedicada.

Regressões adicionadas em `ApplicationContextTest` cobrem o HTML da galeria com
payload persistido, seleção institucional sem CSRF e cadastro/login/entrada
como LEITOR, incluindo tentativa de enviar perfil administrativo no cadastro.
Testes de circulação, reserva, gestão, login e uploads fazem parte do gate
completo. Resultados e pendências atuais estão em
[segurança e recuperação](seguranca-e-recuperacao.md) e
[workflow e qualidade](workflow-qualidade-git.md).

Próxima sequência: concluir gate local → registrar commit → inspeção Verifly
do SHA com ambas as worktrees limpas → push/PR autorizados para `develop` → CI
PostgreSQL → revisão → preparação separada da release para `main`.
