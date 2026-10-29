# Guia de desenvolvimento

## Preparação local

Requisitos: Java 26, Node.js com npm e PostgreSQL.

1. Crie `Auth.env` na raiz a partir de `Auth.env.example`.
2. Configure ao menos `DB_URL`, `DB_USERNAME` e `DB_PASSWORD`.
3. Instale as dependências e gere os estilos.
4. Inicie o Spring Boot.

```powershell
npm.cmd ci
npm.cmd run build:css
.\mvnw.cmd spring-boot:run
```

`Auth.env` é importado opcionalmente por `application.properties`. Ele é local,
ignorado pelo Git e nunca deve ser anexado a commits ou relatórios.

Para que a opção `Lembrar-me` sobreviva a reinicializações, defina uma
`REMEMBER_ME_KEY` aleatória com no mínimo 32 caracteres. Sem ela, o ambiente
local usa uma chave temporária segura e invalida os logins lembrados ao reiniciar.
Em HTTPS use `REMEMBER_ME_SECURE_COOKIE=true`; o deploy exige ambos.

## Onde começar

| Assunto | Documento |
| --- | --- |
| Módulos Java, camadas e segurança | [Arquitetura](arquitetura.md) |
| CSS, bundles e convenções | [Arquitetura CSS](arquitetura-css.md) |
| Tipos importantes | [Classes](classes.md) |
| Suítes e comandos | [Testes](testes.md) |
| Schema e migrations | [Banco de dados](banco-de-dados.md) |

## Estrutura principal

```text
src/main/java/                       módulos Java por funcionalidade
src/main/resources/templates/       páginas e fragments Thymeleaf
src/main/resources/static/          JavaScript, CSS, imagens e assets
src/main/resources/db/migration/    migrations Flyway compartilhadas e imutáveis
src/main/resources/db/migration-postgresql/  variantes exclusivas do PostgreSQL
src/test/resources/db/migration-h2/           equivalentes usadas somente em testes H2
src/test/java/                       testes Java e de arquitetura
src/test/js/                         testes JavaScript
scripts/                             build CSS e barreiras locais
docs/                                documentação por público
```

## Ciclo diário

Antes de editar, confira branch e worktree. Durante a implementação, execute os
testes próximos da mudança. Antes de entregar:

```powershell
npm.cmd run check:css
npm.cmd run test:js
.\mvnw.cmd clean verify
powershell.exe -NoProfile -ExecutionPolicy Bypass `
  -File .\scripts\git\verificar-integridade.ps1 -Mode Repository
```

Mudanças visuais também exigem inspeção nos tamanhos de tela afetados. Não edite
bundles CSS gerados, migrations já publicadas, segredos ou dados reais.
