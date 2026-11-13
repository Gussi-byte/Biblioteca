# Instalar e executar localmente

Este é o único guia de preparação do ambiente local.

O painel técnico fica em **Administração → Logs**, ou `/portal/administracao/logs`.
Exige a conta global autorizada em `PORTAL_ADMIN_IDS`, não um cargo de biblioteca.
Ele consulta requisições e falhas HTTP; infraestrutura continua no Grafana.

Logs privados são gravados em `logs/`, ignorados pelo Git. `LOG_DIR` permite
outro diretório privado; `LOG_PERSIST=false` mantém apenas memória. Não use uploads
ou recursos públicos. Consulta: últimos 10 mil eventos disponíveis, com filtros.
Alerta visual: mais de dez falhas 5xx em cinco minutos, sem envio de mensagens.
P95 mede tempo no servidor, não a demora total percebida no navegador.

## Requisitos

- Git;
- Java 26;
- Maven 3.9+ disponível como `mvn.cmd`;
- Node.js 24 e npm;
- PostgreSQL 16, local ou por Docker/Container Tools.

Confirme:

```powershell
java --version
node --version
npm --version
mvn.cmd --version
docker --version
```

Se `mvn.cmd` não estiver no `PATH`, mas o wrapper já tiver baixado uma
distribuição Maven, habilite-a na sessão atual:

```powershell
$maven = Get-ChildItem "$env:USERPROFILE\.m2\wrapper\dists" `
  -Recurse -Filter mvn.cmd | Sort-Object LastWriteTime -Descending `
  | Select-Object -First 1
if (-not $maven) { throw "Instale o Maven 3.9+ antes de continuar." }
$env:Path = "$(Split-Path $maven.FullName);$env:Path"
mvn.cmd --version
```

Para uso permanente, instale o Maven e adicione sua pasta `bin` ao `Path` do
usuário.

## 1. Obter o projeto

```powershell
git clone https://github.com/Gussi-byte/Biblioteca.git
Set-Location Biblioteca
```

Não copie `.git`, `target`, `node_modules`, uploads ou arquivos de ambiente de
outra instalação.

## 2. Configurar o ambiente

```powershell
Copy-Item Auth.env.example Auth.env
```

Edite `Auth.env`. Exemplo mínimo para PostgreSQL local na porta 5432:

```properties
DB_URL=jdbc:postgresql://localhost:5432/biblioteca
DB_USERNAME=biblioteca_user
DB_PASSWORD=troque-esta-senha
DB_NAME=biblioteca
FLYWAY_BASELINE_ON_MIGRATE=false
GOOGLE_CLIENT_ID=
GOOGLE_CLIENT_SECRET=
REMEMBER_ME_KEY=troque-por-uma-chave-aleatoria
REMEMBER_ME_DAYS=14
REMEMBER_ME_SECURE_COOKIE=false
SESSION_COOKIE_SECURE=false
PORTAL_ADMIN_IDS=
```

Gere uma chave local estável:

```powershell
$bytes = New-Object byte[] 48
[Security.Cryptography.RandomNumberGenerator]::Fill($bytes)
[Convert]::ToBase64String($bytes)
```

Cole o resultado em `REMEMBER_ME_KEY`. `Auth.env` é ignorado pelo Git; nunca o
commite. Google OAuth é opcional em desenvolvimento.

### Relatório administrativo do portal

Após cadastrar a conta, um responsável pelo ambiente pode consultar seu ID
na tabela `usuarios` e definir `PORTAL_ADMIN_IDS` no `Auth.env` (IDs separados
por vírgula). Reinicie a aplicação. Não use IDs de exemplo sem conferir o banco.
Vazio significa que ninguém tem acesso. Ser administrador de uma biblioteca
não concede esse acesso global.

O link **Administração** aparece na navegação do portal e abre a central em
`/portal/administracao`. As abas alternam o conteúdo na própria página, sem
redirecionamento, com navegação por teclado. Usuários, Bibliotecas e Feedback
mostram áreas em preparação; sua gestão ainda não está disponível. Relatórios
mostra o resumo do período na central. Também é mantido o acesso ao relatório
completo em `/portal/administracao/relatorios`, com mês de referência, totais
atuais, evolução de cadastros, distribuição das bibliotecas e taxas.
Os gráficos têm valores em texto e não dependem de bibliotecas externas.
Logs técnicos e monitoramento ficam reservados à futura instalação do Grafana.

## 3. Iniciar o PostgreSQL

### Opção A — Docker

O compose publica o banco na porta 5433 do host:

```powershell
docker network create biblioteca-network
docker compose -f docker-compose-db.yml up -d
docker compose -f docker-compose-db.yml ps
```

Nesse caso, altere:

```properties
DB_URL=jdbc:postgresql://localhost:5433/biblioteca
```

### Opção B — PostgreSQL já instalado

Crie usuário e banco com uma conta administrativa:

```sql
CREATE ROLE biblioteca_user LOGIN PASSWORD 'troque-esta-senha';
CREATE DATABASE biblioteca OWNER biblioteca_user;
```

O Flyway cria e valida o schema ao iniciar. Não use
`FLYWAY_BASELINE_ON_MIGRATE=true` em banco novo.

## 4. Preparar o frontend

```powershell
npm ci
npm run build:css
npm run check:css
```

Os bundles CSS são gerados localmente e não são versionados.

## 5. Executar a aplicação

```powershell
mvn.cmd spring-boot:run
```

O wrapper atual funciona no runner Linux do CI, mas o bootstrap de
`mvnw.cmd` falha no Windows deste projeto. Use o Maven instalado localmente até
que o wrapper seja corrigido em lote próprio.

Acesse:

- portal: `http://localhost:8080/`;
- login central: `http://localhost:8080/login`;
- cadastro central: `http://localhost:8080/cadastro`.

## 6. Verificação rápida

```powershell
npm run test:js
mvn.cmd test
```

Confirme no terminal que o Flyway concluiu sem erro e que a aplicação iniciou
na porta 8080.

## Parar e limpar somente o ambiente local

Interrompa o Spring com `Ctrl+C`. Para parar o banco Docker:

```powershell
docker compose -f docker-compose-db.yml down
```

Não acrescente `-v` se quiser preservar o banco local.

## Problemas comuns

- **Porta 8080 ocupada:** defina `SERVER_PORT` em `Auth.env`.
- **Banco recusou conexão:** confirme porta, usuário, senha e container saudável.
- **CSS ausente:** execute `npm ci` e `npm run build:css`.
- **OAuth indisponível:** configure as credenciais ou use login local.
- **PowerShell bloqueou `.ps1`:** use `-ExecutionPolicy Bypass` somente no
  processo indicado pelo guia de testes; não altere a política global.
