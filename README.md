# Biblioteca Municipal

Sistema web para administrar acervo, usuários, empréstimos, reservas e
notificações. O projeto está evoluindo para atender mais de uma biblioteca na
mesma aplicação.

## Tecnologias principais

- Java 26 e Spring Boot
- PostgreSQL e Flyway
- Thymeleaf e JavaScript
- Lightning CSS para empacotamento dos estilos
- Spring Security, login local e Google
- Maven Wrapper

## Rodar localmente

É necessário ter Java 26 e PostgreSQL. As credenciais ficam em variáveis de
ambiente e nunca devem ser adicionadas ao Git.

Instale as dependências e gere os bundles CSS ao preparar a worktree:

```powershell
npm.cmd ci
npm.cmd run build:css
```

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
REMEMBER_ME_KEY=uma_chave_aleatoria_com_ao_menos_32_caracteres
REMEMBER_ME_SECURE_COOKIE=false
```

O login Google é opcional no ambiente local. Para habilitá-lo, configure
`GOOGLE_CLIENT_ID` e `GOOGLE_CLIENT_SECRET`.

O `Lembrar-me` usa token persistente revogável e não armazena senha no
navegador. Em produção, o workflow exige `REMEMBER_ME_KEY` como secret e ativa
o cookie exclusivo para HTTPS.

## Verificações antes de enviar uma mudança

```powershell
npm.cmd run check:css
npm.cmd run test:js
.\mvnw.cmd clean verify
```

## Documentação

A documentação foi separada por público:

- [Guia para desenvolvimento](docs/desenvolvedor/Guia_Dev.md)
- [Guia para o Codex](docs/codex/Guia_Codex.md)

O primeiro explica o funcionamento do projeto. O segundo registra padrões de
código, Git, PRs e o fluxo seguro de trabalho.
