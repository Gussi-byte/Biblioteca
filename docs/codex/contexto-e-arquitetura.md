# Contexto e arquitetura

> Estado técnico atualizado em 02/11/2026. Confirme Git, banco, remoto e
> infraestrutura antes de qualquer operação.

## Estado atual

- produto: Biblioteca Digital whitelabel e multibiblioteca;
- release implantada: `v0.3.1`;
- schema versionado: Flyway V1–V15;
- branch de trabalho: `feature/autenticacao-central-portal`;
- base estável da branch:
  `15c59d79b98024fdaff5889a8f4adf41d87b9222` (`v0.3.1`);
- worktree: implementação do acesso central, ainda sem integração em `develop`;
- CSS: 12 entradas/bundles Lightning reproduzíveis;
- JavaScript: 83 testes aprovados;
- Maven: 299 testes, 0 falhas, 0 erros e 1 integração
  opcional ignorada;
- arquitetura, recursos frontend e 12 bundles: aprovados após a reorganização;
- barreira de integridade: 665 arquivos aprovados;
- Verifly ainda deve ser executado depois do commit autorizado.

Nunca deduza o estado atual apenas desta seção. Execute
`git status --short --branch` e consulte `flyway_schema_history`.

## Checkpoint de parada — 02/11/2026

### Identidade Git

- branch: `feature/autenticacao-central-portal`;
- upstream: `origin/feature/autenticacao-central-portal`;
- HEAD no momento da parada: `ddd3c00` (`feat(portal): centraliza acesso e
  contexto institucional`);
- worktree contém alterações locais ainda sem commit e sem push;
- não integrar em `develop` ou `main` antes de nova revisão e autorização.

### Escopo local concluído

- acesso central do portal preparado em `portal/autenticacao/login.html` e
  `portal/autenticacao/cadastro.html`, com
  identidade visual grafite independente do white label institucional;
- portal redesenhado com banner, hero responsivo, carrossel acessível de quatro
  imagens, controles manuais e respeito a movimento reduzido;
- seção principal convertida em atalho para a última biblioteca pública e ativa
  selecionada na sessão;
- FAQ e área de orientação adicionados, incluindo referência futura à seção de
  transparência;
- rodapé modularizado em `footer.css`, com assinatura
  `@Portal da Biblioteca`, crédito destacado à Universidade Estadual de Goiás e
  link externo para `https://www.ueg.br/piresdorio/`;
- ornamentos SVG/CSS do banner e das demais seções ajustados sem participação na
  árvore de acessibilidade;
- todos os itens do FAQ iniciam fechados; somente a interação do usuário altera
  o estado de cada elemento `details`.

### Validações registradas

- `npm.cmd run check:css`: 12 entradas/bundles aprovados;
- `FrontendArchitectureTest`: 21 testes aprovados;
- `ResourceIntegrityTest`: 8 testes aprovados;
- validação combinada mais recente: 29 testes, 0 falhas e 0 erros;
- `git diff --check`: aprovado;
- validações anteriores deste estágio registraram 86 testes JavaScript
  aprovados e os testes direcionados do portal/backend aprovados.

### Retomada segura

1. executar `git status --short --branch` e confirmar que o trabalho permanece
   na branch acima;
2. iniciar a aplicação e concluir a revisão visual em desktop e mobile,
   principalmente banner, carrossel, FAQ, acesso recente e rodapé;
3. revisar todo o diff, incluindo arquivos não rastreados e ativos PNG;
4. executar novamente CSS, JavaScript, testes direcionados e suíte Maven
   proporcional ao commit pretendido;
5. executar a inspeção do Verifly sem gerar backup no mesmo volume;
6. somente então preparar commit e push mediante autorização explícita.

## Backend

Monólito modular Spring Boot com Spring Security, Data JPA, Thymeleaf e Flyway.
Módulos diretamente sob `com.library.demo`: biblioteca, usuário, catálogo,
acervo, empréstimo, reserva, notificação, preferência, compartilhado e
configuração.

Camadas por feature:

```text
web/controller → aplicacao → dominio
                      ↘ persistencia
```

- aplicação não depende da web;
- domínio/persistência não dependem de camadas superiores;
- controller não contém consulta nem regra extensa;
- repository não decide autorização;
- contratos do caso de uso usam `Request` e `Response`;
- `PackageArchitectureTest` protege fronteiras.

## Multibiblioteca

`Usuario` é conta global. `VinculoUsuarioBiblioteca` contém perfil e estado
por instituição. `Biblioteca` possui visibilidade `PUBLICA` ou `PRIVADA`;
novas instituições são privadas por padrão.

Portal e atalhos expõem somente bibliotecas públicas e ativas. A seleção
validada é armazenada em sessão por `ContextoBibliotecaSessao` e priorizada por
`ServicoBibliotecaAtual`; `BIBLIOTECA_SLUG_PADRAO` é somente fallback. Ainda não
declarar multitenancy completa enquanto fluxos privados, papéis do portal e os
usos legados de `Usuario.perfil` não forem removidos.

Toda consulta/mutação institucional resolve biblioteca e vínculo no servidor.
Um `bibliotecaId` do cliente nunca é autorização.

### Decisão registrada em 02/11/2026

Autenticação é central no Portal de Bibliotecas. Os templates em
`portal/autenticacao/` preservam validações, OAuth, CSRF e responsividade, mas usam
`portal-auth-theme.css`, marca neutra e paleta grafite fixa. É proibido voltar a
carregar `theme.css`, `configuracaoVisual` ou `identidadeVisual` nessas telas.

Modelo de autoridade desejado:

```text
identidade global autenticada
        +
papel global do portal
        +
biblioteca resolvida no servidor
        +
VinculoUsuarioBiblioteca ativo
        =
autoridade efetiva da requisição
```

Regras invariantes:

- conta do portal não recebe vínculos com todas as instituições no cadastro;
- ao primeiro acesso a uma biblioteca pública, criar vínculo `LEITOR` ausente
  de forma transacional e idempotente;
- biblioteca privada exige convite/aprovação;
- aprovação de nova biblioteca cria a instituição e o vínculo
  `ADMINISTRADOR` do solicitante na mesma transação;
- os demais vínculos desse usuário não mudam;
- perfil institucional vem de `VinculoUsuarioBiblioteca`, nunca de parâmetro do
  cliente;
- papel de administrador do portal não equivale automaticamente a
  `ADMINISTRADOR` de todas as bibliotecas;
- conta global desativada bloqueia autenticação; vínculo suspenso bloqueia
  somente operações institucionais daquela biblioteca;
- rotas de retorno não podem permitir redirecionamento externo aberto.

### Estado e lacunas confirmadas no backend atual

Implementado neste estágio:

- clique em biblioteca pública valida o slug no servidor e seleciona o contexto
  na sessão;
- identidade anônima ou não reconhecida segue para o cadastro central;
- login local e Google garantem o vínculo ausente na biblioteca selecionada;
- vínculos de bibliotecas adicionais nascem como `LEITOR`;
- a autoridade da sessão é recalculada ao trocar de biblioteca pelo portal.

Lacunas restantes:

1. sucessos de login local e Google ainda redirecionam sempre para `/inicio`;
2. o cadastro ainda cria um vínculo operacional com a biblioteca resolvida; a
   separação estrita entre identidade central e primeiro vínculo não terminou;
3. `Usuario.perfil` ainda convive com o perfil do vínculo e é consultado por
   partes de `GestaoUsuarioService`;
4. não existem papel de portal, solicitação de biblioteca, fila de análise ou
   aprovação transacional;
5. bibliotecas privadas ainda não possuem fluxo de convite/entrada;
6. o isolamento integral precisa ser homologado com duas instituições reais.

Pontos já preparados:

- `Usuario` é uma conta única e e-mail é validado como identidade global;
- `usuario_biblioteca` possui unicidade por usuário/biblioteca;
- biblioteca, acervo, empréstimo, reserva, renovação, preferências e histórico
  já persistem ou filtram `biblioteca_id` em partes relevantes;
- portal já lista somente instituições públicas e ativas;
- login local, Google, BCrypt, CSRF, remember-me e limitação de tentativas devem
  ser preservados.

### Ordem futura obrigatória

#### Checkpoint estável

1. concluir esta documentação;
2. revisar diff e executar gates proporcionais e completos;
3. integrar e publicar o patch atual pelo fluxo `develop → main`;
4. verificar deploy, Flyway, saúde e logs;
5. registrar SHA/tag implantado;
6. criar backup externo verificável do código estável, sem `.git`, secrets,
   uploads, logs, `target`, `node_modules` ou bundles gerados;
7. se houver mudança de schema/dados, preservar também dump PostgreSQL
   restaurável em armazenamento separado.

#### Interface central concluída neste estágio

1. `portal/inicio.html` e `portal/autenticacao/` usam identidade central;
2. login/cadastro não consomem configurações white label;
3. cards possuem somente expansão e entrada, sem cadastro institucional;
4. estados anônimo, conta reconhecida, vínculo novo e vínculo suspenso possuem
   decisão no servidor;
5. acessibilidade, OAuth, CSRF, remember-me, toasts e navegação por teclado são
   invariantes obrigatórias.

#### Integração posterior

1. criar contratos e testes antes das migrations;
2. separar papel do portal de perfil institucional;
3. tornar autenticação independente de vínculo;
4. introduzir resolvedor confiável de contexto institucional;
5. migrar autorizações globais de biblioteca para validação contextual;
6. criar solicitação/aprovação de biblioteca e vínculo inicial;
7. manter aliases/redirecionamentos das rotas antigas durante a transição;
8. testar duas bibliotecas com papéis diferentes para o mesmo usuário;
9. testar isolamento de leitura e escrita, suspensão local e concorrência na
   criação do vínculo;
10. só remover `Usuario.perfil` e o fallback da biblioteca padrão após migração,
    backfill, compatibilidade e recuperação comprovados.

Não implementar interface administrativa falsa como se estivesse funcional.
Enquanto não houver API, ações mutáveis devem permanecer identificadas como
protótipo, desabilitadas ou atrás de ambiente de desenvolvimento.

## Catálogo e acervo

Modelo alvo:

```text
ObraBibliografica → Edicao → RegistroAcervo → Exemplar
```

ISBN identifica edição. Reserva referencia registro; empréstimo referencia o
exemplar entregue. `CirculacaoAcervoService` preserva a cadeia institucional.

`Obra`, `ObraService` e `SincronizadorAcervoLegado` permanecem enquanto
houver consumidores. Não remover por estética.

## Autenticação

- login local: Spring Security, BCrypt e limitação em memória;
- Google: OIDC, `email_verified` e `sub` estável;
- CSRF habilitado; chamadas mutáveis enviam token;
- Remember-Me: tabela `persistent_logins`, cookie `HttpOnly`, token aleatório
  e revogável;
- produção: `REMEMBER_ME_KEY` estável (mínimo 32 caracteres), cookies
  `Secure` e HTTPS;
- telefone: libphonenumber, Brasil como padrão e persistência E.164;
- validação sintática de e-mail não prova posse.

Suspensão deve atingir o vínculo institucional e circulação, não apagar a conta
global nem impedir acesso às funções públicas permitidas.

## Convites planejados

Convite futuro pertence à biblioteca e não é credencial:

1. token aleatório; somente hash persistido;
2. biblioteca, e-mail normalizado, perfil, criador, expiração e revogação;
3. autenticação obrigatória antes de criar vínculo;
4. e-mail da conta deve corresponder ao destinatário;
5. consumo transacional, único e auditável;
6. respostas não enumeram contas;
7. privadas exigem convite; públicas seguem política própria.

Não usar e-mail, slug, URL ou `localStorage` como fonte de autorização.

## Frontend

- HTML: shells em `templates/portal/` ou `templates/biblioteca/`, separados por
  módulo; partes exclusivas junto ao shell em `partes/`; compartilhados em
  `templates/fragments`;
- JS: orquestrador na raiz da feature; `api`, `regras` e `componentes`;
- CSS: `entries`, `pages`, `components` e bundles gerados;
- Lightning CSS oficial; CSS Modules desabilitado;
- BEM para novos componentes, SMACSS por responsabilidade e ITCSS para ordem;
- `theme.css` permanece depois do bundle;
- caminhos de `img` e `uploads` são contratos públicos.

## Banco, arquivos e integrações

PostgreSQL em produção; H2 em testes isolados. Migrations comuns e variantes de
dialeto devem produzir efeito equivalente. Uploads usam `UPLOAD_DIR`, fora do
classpath.

Integrações: Google OIDC e Open Library com base configurada, timeout,
redirecionamento desabilitado e sem URL arbitrária fornecida pelo usuário.

## Pendências arquiteturais relevantes

- seleção multibiblioteca persistida e confiável;
- remoção gradual do modelo de obra legado;
- observabilidade e alertas;
- endurecimento de container/rede;
- SCA, SBOM e scan de imagem;
- CSP ainda em `Report-Only`;
- confirmação de e-mail e convites;
- Verifly em modo de inspeção sem backup no mesmo volume.
