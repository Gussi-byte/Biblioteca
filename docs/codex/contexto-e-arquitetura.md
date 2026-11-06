# Contexto e arquitetura

## Estado atual

- produto: Biblioteca Digital whitelabel e multibiblioteca;
- versão do projeto: `0.4.2`, hotfix da renderização HTTP da galeria;
- Java 26, Spring Boot 4.1.2, Node 24 e PostgreSQL 16;
- schema: Flyway V1–V15;
- branch do patch: `hotfix/0.4.2`, baseada em `main` da release 0.4.1;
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
Patch posterior em andamento: materializar CSRF antes de renderizar a galeria,
pois primeira visita sem sessão truncava a resposta HTTP. A reprodução e a
regressão HTTP real constam em `seguranca-e-recuperacao.md`. A publicação da
correção como 0.4.2 foi autorizada; acompanhar Verifly, CI e deploy para
confirmar o resultado. O patch não altera schema nem a política CSRF.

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

### Gestão de usuários

Bibliotecário consulta histórico, envia mensagem e suspende/reativa vínculos.
Administrador também altera perfil, avalia exclusão e reverte alterações
permitidas. Exclusão global é recusada quando vínculos ou histórico exigem
preservação.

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
