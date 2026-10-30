# Contexto e arquitetura

> Estado técnico registrado em 30/10/2026. Confirme Git, banco, remoto e
> infraestrutura antes de qualquer operação.

## Estado atual

- produto: Biblioteca Digital whitelabel e multibiblioteca;
- release Maven atual: `0.3.0`;
- schema versionado: Flyway V1–V15;
- branch de trabalho no checkpoint: `refactor/modularizacao-componentes`;
- worktree: refatoração local ainda não commitada;
- CSS: 12 entradas/bundles Lightning reproduzíveis;
- JavaScript: 81 testes aprovados no gate atual;
- Maven: 296 testes, 0 falhas, 0 erros e 1 integração opcional ignorada;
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
