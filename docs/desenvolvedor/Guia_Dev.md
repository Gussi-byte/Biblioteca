# Guia para desenvolvimento

Use este guia para localizar código, preparar o banco e validar mudanças.

## Leitura recomendada

1. [Arquitetura](arquitetura.md)
2. [Classes e responsabilidades](classes.md)
3. [Testes](testes.md)
4. [Banco de dados e Flyway](banco-de-dados.md), quando a tarefa alterar dados

## Estrutura do repositório

```text
src/main/java              Código Java
src/main/resources         Configuração, templates, arquivos estáticos e migrations
src/test/java              Testes Java
src/test/js                Testes JavaScript
.github/workflows          CI, deploy e retenção de backups
docs                       Documentação do projeto
```

## Configuração

As propriedades têm valores padrão em `application.properties`. Segredos são
recebidos por variáveis de ambiente.

As variáveis mais usadas são:

| Variável | Uso |
| --- | --- |
| `DB_URL` | Endereço JDBC do PostgreSQL |
| `DB_USERNAME` | Usuário do banco |
| `DB_PASSWORD` | Senha do banco |
| `GOOGLE_CLIENT_ID` | Login Google |
| `GOOGLE_CLIENT_SECRET` | Login Google |
| `UPLOAD_DIR` | Diretório de capas e imagens |
| `BIBLIOTECA_SLUG_PADRAO` | Biblioteca usada durante a transição multibiblioteca |

Não use `FLYWAY_BASELINE_ON_MIGRATE=true` em um banco comum. Essa opção existe
somente para registrar um banco legado, depois de backup e revisão.
