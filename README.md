# Portal de Bibliotecas

Aplicação web para acessar bibliotecas, consultar acervos e gerenciar usuários,
empréstimos, reservas e notificações.

**Pilha:**

- Temurin 27.0.1.1+4 (bytecode Java 26),
- Spring Boot 4.1.3,
- PostgreSQL 16,
- Flyway,
- Thymeleaf,
- Spring Security,
- JavaScript ES Modules e Lightning CSS.

**Primeiros passos:**

- [Instalar e executar localmente](docs/desenvolvedor/Guia_Dev.md)
- [Arquitetura e principais classes](docs/desenvolvedor/arquitetura.md)
- [Índice da documentação](docs/INTRO.md)
- [Regras operacionais do Codex](docs/codex/Guia_Codex.md)

A versão do código está no [pom.xml](pom.xml), e a evolução do schema nas
[migrations](src/main/resources/db). Consulte commits, tags e releases do GitHub
para acompanhar o histórico das mudanças.
