# Contexto e arquitetura

> Estado técnico atualizado em 02/11/2026. Confirme Git, banco, remoto e
> infraestrutura antes de qualquer operação.

## Estado atual

- produto: Biblioteca Digital whitelabel e multibiblioteca;
- release Maven candidata: `0.3.1`;
- schema versionado: Flyway V1–V15;
- branch de trabalho no checkpoint: `feature/multibiblioteca`;
- SHA observado antes desta atualização documental:
  `6ea4e9b602dbbcbb6567c92ef9ad9932b53e8719`;
- worktree observada antes desta atualização: limpa e sincronizada com
  `origin/feature/multibiblioteca`;
- CSS: 12 entradas/bundles Lightning reproduzíveis;
- JavaScript: 81 testes aprovados na auditoria de 30/10/2026;
- Maven na mesma auditoria: 296 testes, 0 falhas, 0 erros e 1 integração
  opcional ignorada;
- arquitetura, recursos frontend e 12 bundles: aprovados após a reorganização;
- barreira de integridade: 680 arquivos aprovados;
- Verifly ainda deve ser executado depois do commit autorizado.

Nunca deduza o estado atual apenas desta seção. Execute
`git status --short --branch` e consulte `flyway_schema_history`.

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

Portal e atalhos expõem somente bibliotecas públicas e ativas. Entretanto, a
resolução protegida ainda usa `BIBLIOTECA_SLUG_PADRAO`. Não ativar múltiplas
instituições reais até existir contexto confiável por requisição, sessão ou
domínio e autoridades derivadas desse contexto.

Toda consulta/mutação institucional resolve biblioteca e vínculo no servidor.
Um `bibliotecaId` do cliente nunca é autorização.

### Decisão registrada em 02/11/2026

Autenticação será central no Portal de Bibliotecas. `login.html` e
`cadastro.html` serão preservados como base funcional e responsiva, mas passarão
a usar identidade visual neutra do portal. Bibliotecas não possuirão cadastros
ou credenciais duplicadas; suas páginas apenas encaminharão ao fluxo central e
preservarão um destino interno validado.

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

### Lacunas confirmadas no backend atual

1. `ServicoDetalhesUsuario` exige vínculo com a biblioteca padrão para concluir
   login local.
2. `ServicoUsuarioOidcGoogle` também deriva autoridade do vínculo padrão.
3. `ServicoBibliotecaAtual` resolve apenas `BIBLIOTECA_SLUG_PADRAO`.
4. sucessos de login local e Google redirecionam sempre para `/inicio`.
5. `Usuario.perfil` ainda convive com o perfil do vínculo e é consultado por
   partes de `GestaoUsuarioService`.
6. não existem ainda papel de portal, solicitação de biblioteca, fila de análise
   ou aprovação transacional.
7. o parâmetro `biblioteca` já chega ao login/cadastro pelos atalhos do portal,
   mas ainda não determina o contexto após autenticação.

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

#### Interface primeiro

1. definir SVG oficial neutro do portal; manter o ícone 3D apenas decorativo;
2. adaptar `portal.html`, `login.html` e `cadastro.html`;
3. remover identidade white label das telas centrais sem retirar validações;
4. trocar ações dos cards por acesso à biblioteca, sem cadastro institucional;
5. desenhar estados anônimo, autenticado, sem vínculo, ativo, suspenso e
   solicitação pendente;
6. prototipar conta do portal, bibliotecas do usuário, solicitação e painel do
   administrador;
7. preservar acessibilidade, responsividade, OAuth, CSRF, remember-me, toasts e
   navegação por teclado.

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

- HTML: shell em `templates/<pagina>.html`, partes exclusivas em
  `templates/<feature>/partes`, compartilhados em `templates/fragments`;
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
