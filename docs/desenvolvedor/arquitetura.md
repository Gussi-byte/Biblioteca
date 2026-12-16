# Arquitetura backend

Monólito Spring organizado por funcionalidade, com DDD como referência. A conta é global; acervo, circulação, vínculo e identidade visual pertencem à instituição. O servidor determina o contexto e as permissões.

## Tecnologias

- Java, Spring Boot, Spring MVC e Thymeleaf.
- Spring Security, OAuth2/OIDC e Jakarta Validation.
- Spring Data JPA, Hibernate, JDBC, PostgreSQL e Flyway.
- Actuator, Micrometer e Spring Mail.
- Maven Wrapper, Docker e GitHub Actions.

Versões: [pom.xml](../../pom.xml) e [Dockerfile](../../Dockerfile).

## Estrutura

Raiz Java: [com.library.demo](../../src/main/java/com/library/demo).

| Pacote | Responsabilidade |
| --- | --- |
| biblioteca | Instituições, contexto e vínculos |
| usuario | Conta, autenticação e gestão |
| catalogo / acervo | Obras, edições, registros e exemplares |
| reserva / emprestimo | Reservas e circulação |
| notificacao | Mensagens e lembretes |
| preferencia / integracao | Personalização e serviços externos |
| suporte | Contato por e-mail |
| observabilidade | Diário técnico e indicadores HTTP |
| engajamento | Coleta e indicadores de uso |
| compartilhado / configuracao | Contratos comuns e configuração |

Cada funcionalidade organiza suas responsabilidades em `web`, `aplicacao`, `dominio`, `persistencia` e, quando necessário, configuração/infraestrutura.

Fluxo habitual: controller → serviço de aplicação → domínio/repositório → resposta.

## Diretórios do projeto

- `src/main/java`: backend.
- `src/main/resources`: templates, assets, configuração e migrations.
- `src/test`: testes Java e JavaScript.
- `scripts`: automação, validação e operação.
- `.github/workflows`: CI/CD.
- `target` e `node_modules`: saídas locais, não fontes.

## Conceitos essenciais

- Conta global e vínculo institucional são entidades distintas.
- Pedidos de biblioteca são moderados no portal. A aprovação cria instituição, horários e vínculo GESTOR para o criador em uma transação, sem alterar o perfil global. O gestor pode gerenciar administradores e remover vínculos com pendências, encerrando reservas, descartando empréstimos e renovações e apagando o histórico de gestão local.
- Bibliotecas privadas exigem vínculo ativo prévio; entrar pelo endereço não cria autorização.
- Obra/edição, registro institucional e exemplar têm responsabilidades distintas.
- Aprovação de reserva e registro do empréstimo são operações distintas.
- Consultas extensas filtram e paginam no banco.
- PostgreSQL é operacional; H2 e PostgreSQL descartável atendem aos testes.

Contratos: [arquitetura e negócio](../codex/contexto-e-arquitetura.md).
