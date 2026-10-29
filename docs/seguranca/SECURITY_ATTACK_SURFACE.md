# OS-SEC-001 — Mapa da superfície de ataque

## Escopo auditado

- Data: 29/10/2026.
- Alvo auditado originalmente: worktree local da branch
  `security/baseline-hardening`.
- Commit-base da auditoria: `0e25c1b`.
- Correções validadas: `f13ad7a`.
- Integração: PR #36 no merge `a4c7c0c` de `feature/multibiblioteca`; a branch
  temporária foi removida após comprovação de ancestralidade.
- Ambiente dinâmico: Spring Boot + MockMvc + H2 em memória, com dados
  sintéticos e transações descartáveis.
- Fora do escopo: produção, Google OAuth real, URLs públicas, banco de
  desenvolvimento e infraestrutura remota.
- Referências: [OWASP WSTG](https://owasp.org/www-project-web-security-testing-guide/),
  [OWASP ASVS](https://owasp.org/www-project-application-security-verification-standard/)
  e [OWASP Top 10:2025](https://owasp.org/Top10/2025/).

Este documento representa a implementação observada. Não presume que uma
tecnologia, biblioteca ou configuração seja segura apenas por estar presente.

## Inventário resumido

| Item | Quantidade/estado | Evidência principal |
|---|---:|---|
| Controllers MVC/REST | 20 | `src/main/java/**/web/controller` e `ControladorWeb` |
| Rotas mapeadas | 73 | 35 GET, 16 POST, 6 PUT, 11 PATCH e 5 DELETE |
| Queries JPQL customizadas | 10 | Repositories por feature |
| Queries nativas encontradas | 0 | Busca por `nativeQuery=true` e `createNativeQuery` |
| Uso direto de JDBC | 1 classe | Limpeza parametrizada de tokens Remember-Me |
| Uploads | capa, avatar e branding | `/uploads/**` publicado como recurso estático |
| Integrações externas | Google OAuth e Open Library | OAuth2 Client e `RestClient` com timeout |
| Persistência | PostgreSQL + Flyway V1–V13 | `ddl-auto=validate` |

## Zonas de exposição

### Pública

- páginas `/`, `/login`, `/cadastro`, `/acervo` e `/estante/**`;
- assets e `/uploads/**`;
- leitura de `/api/acervo/**` e `/api/preferencias/tema`;
- criação de conta em `POST /api/usuarios`;
- início e retorno dos fluxos Google OAuth.

Riscos prioritários: brute force, enumeração de contas, XSS persistente por
cadastro, abuso de cadastro, exposição de uploads e consumo excessivo de busca.

### Usuário autenticado

- perfil e foto em `/api/usuarios/me/**`;
- empréstimos próprios, reservas próprias e pedidos de renovação;
- notificações próprias.

Riscos prioritários: IDOR, reutilização de sessão, CSRF, acesso a registros de
outro usuário e abuso de regras de circulação.

### Bibliotecário

- tela e leitura da gestão de usuários;
- suspensão/reativação e envio de mensagens;
- repositório, obras, empréstimos, reservas e parte do acervo administrativo.

Riscos prioritários: elevação para Administrador, acesso excessivo a dados
pessoais, upload de capa e alteração de registros de outra biblioteca.

### Administrador

- preferências e identidade visual;
- alteração de papéis, exclusão e reversão de histórico;
- Actuator e todas as operações administrativas.

Riscos prioritários: comprometimento de sessão privilegiada, alterações
destrutivas, upload de branding e uso indevido de integrações.

## Controles HTTP e autenticação observados

- Spring Security mantém CSRF habilitado; não foi encontrada exclusão global.
- A autorização é definida por método HTTP, rota e papéis `LEITOR`,
  `BIBLIOTECARIO` e `ADMINISTRADOR`.
- O login local usa BCrypt e mensagem genérica de falha.
- O login Google exige identidade OIDC e e-mail verificado.
- A sessão troca o identificador após autenticação e não usa URL rewriting.
- Cookies de sessão são `HttpOnly`, `SameSite=Lax` e `Secure` no deploy.
- Remember-Me usa token persistente, `HttpOnly`, `SameSite=Lax`, rotação do
  token e remoção no logout.
- Headers incluem `nosniff`, `DENY`, Referrer-Policy, Permissions-Policy e HSTS
  em requisições HTTPS.
- A CSP permanece somente em `Report-Only`; portanto ainda não bloqueia uma
  violação no navegador.
- Não há rate limiting ou bloqueio temporário de autenticação identificado.
- Não há trilha central de eventos de segurança ou alertas de autenticação.

## Entradas e sinks relevantes

### Banco de dados

- Repositories usam derivação de métodos ou JPQL com parâmetros nomeados.
- O único `JdbcTemplate` usa placeholder `?`.
- Não foram encontrados `Statement`, concatenação de SQL, query nativa ou
  `EntityManager.createNativeQuery`.
- Payloads SQL foram executados contra login, pesquisa e cadastro no H2 sem
  alterar a estrutura ou ampliar resultados.

### HTML e JavaScript

- Não foi encontrado `th:utext` nos templates.
- Gestão de usuários, notificações e toasts usam `textContent` para dados
  externos.
- Telas que geram marcação por `innerHTML` usam `escaparHtml` nos campos vindos
  da API, mas esse padrão exige revisão contínua.
- A CSP em `Report-Only` fornece observação, não contenção.

### Arquivos

- Avatar: valida MIME, formato real, dimensões e reprocessa a imagem.
- Branding: limita tamanho, valida assinatura e gera nome UUID.
- Capa: gera nome UUID e impede path traversal, mas aceita conteúdo arbitrário
  quando extensão e MIME declarado parecem imagem; não decodifica nem
  reprocessa o arquivo.
- `/uploads/**` é público e reúne capas, branding e fotos de perfil.

### Integrações externas

- Open Library tem hosts configurados no servidor, timeouts, User-Agent e não
  segue redirects automaticamente.
- O usuário não controla diretamente a URL-base; o risco de SSRF observado é
  baixo no fluxo atual.
- O fluxo Google real não foi exercitado para evitar tráfego de terceiro.

## Infraestrutura e cadeia de fornecimento

- O CI testa Java, JavaScript, CSS e PostgreSQL antes de publicar a imagem.
- A imagem é identificada também pelo SHA do commit.
- As Actions dos workflows estão fixadas por SHA completo. Atualizações futuras
  precisam ocorrer por PR revisado para preservar essa garantia.
- O container final não declara `USER`, `HEALTHCHECK`, filesystem somente
  leitura, `cap-drop`, `no-new-privileges`, limite de CPU ou memória.
- Aplicação e PostgreSQL usam publicação de portas em todas as interfaces por
  padrão (`8080:8080` e `5433:5432`); a exposição efetiva depende do firewall e
  não foi comprovada nesta execução.
- Não existe SCA Java reproduzível no CI. O `npm audit` local não encontrou
  vulnerabilidades; o Dependency-Check foi bloqueado por ausência de chave NVD.

## Priorização da superfície

| Prioridade | Superfície | Motivo |
|---|---|---|
| Mitigado | integridade das Actions | referências executáveis fixadas por SHA completo |
| Mitigado localmente | autenticação pública | rate limit por conta+origem e origem; falta estado distribuído |
| P0 | logs de segurança | autenticação possui eventos; faltam centralização, alertas e demais ações sensíveis |
| Mitigado | upload de capas | PNG/JPEG são decodificados, limitados e reencodados |
| P1 | container e portas | alto impacto caso a camada de host falhe |
| P1 | SCA Maven | vulnerabilidades transitivas não são avaliadas continuamente |
| P2 | enumeração no cadastro | revela existência de e-mail/nome por mensagens distintas |
| P2 | minimização de dados | telefone continua presente no DTO administrativo |
