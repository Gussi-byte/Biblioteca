# Guia de desenvolvimento

Este é o ponto de entrada para instalar e executar a Biblioteca Digital.

## Requisitos

- Git;
- Java 26;
- Node.js 24 com npm;
- PostgreSQL 16;
- Docker ou Podman somente para validar a imagem/deploy.

O Maven Wrapper acompanha o repositório. Confirme as versões:

```powershell
java --version
node --version
npm.cmd --version
psql --version
```

## Instalação local passo a passo

1. Clone ou abra o repositório e entre na raiz:

```powershell
Set-Location C:\Pasta_programador\Biblioteca
```

2. Crie o arquivo local de configuração:

```powershell
Copy-Item Auth.env.example Auth.env
```

3. Crie banco e usuário descartáveis de desenvolvimento:

```sql
CREATE ROLE biblioteca_user LOGIN PASSWORD 'troque-esta-senha';
CREATE DATABASE biblioteca OWNER biblioteca_user;
```

4. Preencha `Auth.env`. Nunca faça commit desse arquivo.

```dotenv
# Banco
DB_URL=jdbc:postgresql://localhost:5432/biblioteca
DB_USERNAME=biblioteca_user
DB_PASSWORD=troque-esta-senha
DB_NAME=biblioteca
FLYWAY_BASELINE_ON_MIGRATE=false
FLYWAY_ENABLED=true

# Instituição e arquivos
BIBLIOTECA_SLUG_PADRAO=biblioteca-municipal
UPLOAD_DIR=uploads
SERVER_PORT=8080

# Google OIDC (opcional no desenvolvimento)
GOOGLE_CLIENT_ID=
GOOGLE_CLIENT_SECRET=

# Login persistente e sessão
REMEMBER_ME_KEY=gere-uma-chave-aleatoria-com-no-minimo-32-caracteres
REMEMBER_ME_DAYS=14
REMEMBER_ME_SECURE_COOKIE=false
REMEMBER_ME_CLEANUP_MS=86400000
SESSION_COOKIE_SECURE=false
SESSION_TIMEOUT=30m

# Proteção contra tentativas repetidas
AUTH_LOGIN_MAX_FAILURES=5
AUTH_LOGIN_MAX_FAILURES_PER_ORIGIN=20
AUTH_LOGIN_WINDOW=15m
AUTH_LOGIN_BLOCK_DURATION=1m
AUTH_LOGIN_MAX_ENTRIES=10000

# Regras e tarefas
BIBLIOTECA_RENOVACAO_PRAZO_DIAS=7
BIBLIOTECA_RESERVA_PRAZO_DIAS=3
BIBLIOTECA_RESERVA_VERIFICACAO_EXPIRACAO_MS=60000
BIBLIOTECA_NOTIFICACAO_EMPRESTIMO_AVISO_DIAS=2
BIBLIOTECA_NOTIFICACAO_RESERVA_AVISO_HORAS=24
BIBLIOTECA_NOTIFICACAO_VERIFICACAO_LEMBRETES_MS=60000

# Open Library
OPEN_LIBRARY_ENABLED=true
OPEN_LIBRARY_USER_AGENT=BibliotecaHub/0.3.1
OPEN_LIBRARY_CONTACT_EMAIL=desenvolvedor@example.com
OPEN_LIBRARY_MIN_INTERVAL=1s

# Diagnóstico JPA opcional
JPA_SHOW_SQL=false
JPA_FORMAT_SQL=false
```

Para gerar `REMEMBER_ME_KEY` no PowerShell:

```powershell
$gerador = [Security.Cryptography.RandomNumberGenerator]::Create()
$bytes = New-Object byte[] 48
$gerador.GetBytes($bytes)
[Convert]::ToBase64String($bytes)
$gerador.Dispose()
```

5. Instale dependências e gere os bundles:

```powershell
npm.cmd ci
npm.cmd run build:css
```

6. Inicie a aplicação:

```powershell
.\mvnw.cmd spring-boot:run
```

Acesse `http://localhost:8080/`. Flyway aplica o schema e Hibernate apenas o
valida. Sem uma `REMEMBER_ME_KEY` estável, o desenvolvimento usa chave
temporária e logins lembrados expiram ao reiniciar.

## Variáveis exclusivas de teste

Use somente banco descartável:

```powershell
$env:TEST_POSTGRES_URL = "jdbc:postgresql://localhost:5432/biblioteca_test"
$env:TEST_POSTGRES_USERNAME = "biblioteca_test"
$env:TEST_POSTGRES_PASSWORD = "biblioteca_test"
.\mvnw.cmd test
```

## Secrets do GitHub Actions

Configure em **Settings → Secrets and variables → Actions**:

| Secret | Exemplo/uso |
| --- | --- |
| `SERVER_HOST` | IP ou DNS do servidor |
| `SERVER_PORT` | Porta SSH, normalmente `22` |
| `SERVER_USER` | Usuário restrito de deploy |
| `SSH_PRIVATE_KEY` | Chave privada exclusiva do deploy |
| `DB_PASSWORD` | Senha forte do PostgreSQL remoto |
| `GOOGLE_CLIENT_ID` | Cliente OAuth do ambiente |
| `GOOGLE_CLIENT_SECRET` | Segredo OAuth do ambiente |
| `REMEMBER_ME_KEY` | Chave aleatória estável, mínimo 32 caracteres |

`GITHUB_TOKEN` é fornecido pelo Actions. Não copie secrets reais para
`Auth.env.example`, documentação, issue ou log.

## Próximas leituras

- [Arquitetura](arquitetura.md)
- [Frontend](frontend.md)
- [Banco e deploy](banco-e-deploy.md)
- [Testes e contribuição](testes-e-contribuicao.md)
