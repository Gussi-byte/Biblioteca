# Biblioteca Municipal

Sistema web para administrar acervo, usuários, empréstimos, reservas e
notificações. O projeto está evoluindo para atender mais de uma biblioteca na
mesma aplicação.

## Tecnologias principais

- Java 26 e Spring Boot
- PostgreSQL e Flyway
- Thymeleaf e JavaScript
- Spring Security, login local e Google
- Maven Wrapper

## Rodar localmente

É necessário ter Java 26 e PostgreSQL. As credenciais ficam em variáveis de
ambiente e nunca devem ser adicionadas ao Git.

No PowerShell, carregue seu `Auth.env` local e inicie a aplicação:

```powershell
Get-Content .\Auth.env | ForEach-Object {
    if ($_ -match '^\s*([A-Za-z_][A-Za-z0-9_]*)=(.*)$') {
        [Environment]::SetEnvironmentVariable(
            $matches[1],
            $matches[2].Trim('"').Trim("'"),
            'Process'
        )
    }
}

.\mvnw.cmd spring-boot:run
```

Configuração mínima:

```text
DB_URL=jdbc:postgresql://localhost:5432/biblioteca
DB_USERNAME=postgres
DB_PASSWORD=sua_senha
```

O login Google é opcional no ambiente local. Para habilitá-lo, configure
`GOOGLE_CLIENT_ID` e `GOOGLE_CLIENT_SECRET`.

## Verificações antes de enviar uma mudança

```powershell
.\mvnw.cmd clean verify
npm run test:js
```

## Documentação

A documentação foi separada por público:

- [Guia para desenvolvimento](docs/desenvolvedor/Guia_Dev.md)
- [Guia para o Codex](docs/codex/Guia_Codex.md)

O primeiro explica o funcionamento do projeto. O segundo registra padrões de
código, Git, PRs e o fluxo seguro de trabalho.
