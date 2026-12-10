# Instalar e executar

Este é o único passo a passo de preparação local. Execute os comandos na raiz
do clone. Não é necessário instalar Maven ou TypeScript globalmente.

## 1. Requisitos e download

Instale Git, **Temurin JDK 27.0.1.1+4**, **Node.js 24 com npm** e **PostgreSQL 16**.
O Maven mantém o bytecode em Java 26; isso não permite usar uma JVM vulnerável.
Docker é uma alternativa para o banco. Container Tools é uma extensão;
o mecanismo Docker precisa estar instalado e em execução.

```powershell
git clone https://github.com/Gussi-byte/Biblioteca.git
Set-Location Biblioteca
java --version
node --version
npm.cmd --version
.\mvnw.cmd --version
Copy-Item Auth.env.example Auth.env
```

O repositório é público. O Maven Wrapper baixa a versão definida pelo projeto;
a primeira preparação precisa de internet.

## 2. Configurar o ambiente

Edite `Auth.env` na raiz. O Spring o carrega automaticamente na inicialização;
não execute seu conteúdo nem exporte cada linha no PowerShell.
Use formato `CHAVE=valor`, sem `export` e sem aspas de shell.

Exemplo das opções de autenticação do modelo, com valores fictícios:

```properties
DB_PASSWORD=troque-esta-senha-local
DB_USERNAME=biblioteca_user
DB_NAME=biblioteca
DB_URL=jdbc:postgresql://localhost:5433/biblioteca
FLYWAY_BASELINE_ON_MIGRATE=false
GOOGLE_CLIENT_ID=
GOOGLE_CLIENT_SECRET=
REMEMBER_ME_KEY=
REMEMBER_ME_DAYS=14
REMEMBER_ME_SECURE_COOKIE=false
REMEMBER_ME_CLEANUP_MS=86400000
SESSION_COOKIE_SECURE=false
SESSION_TIMEOUT=30m
AUTH_MAX_SESSIONS=3
AUTH_LOGIN_MAX_FAILURES=5
AUTH_LOGIN_MAX_FAILURES_PER_ORIGIN=20
AUTH_LOGIN_WINDOW=15m
AUTH_LOGIN_BLOCK_DURATION=1m
AUTH_LOGIN_MAX_ENTRIES=10000
PORTAL_ADMIN_IDS=
```

Gere uma chave estável e cole o resultado em `REMEMBER_ME_KEY`:

```powershell
$chaveLocal = New-Object byte[] 48
$geradorLocal = [Security.Cryptography.RandomNumberGenerator]::Create()
try { $geradorLocal.GetBytes($chaveLocal) } finally { $geradorLocal.Dispose() }
[Convert]::ToBase64String($chaveLocal)
```

Não versione `Auth.env`. `Secure=false` é para HTTP local; produção HTTPS
exige `true`. Google é opcional localmente: use cadastro/login por senha
sem essas credenciais. Para OAuth, registre o callback
`http://localhost:8080/login/oauth2/code/google` no cliente Google apropriado.

## 3. Iniciar um banco

**Com Docker**, confirme `docker info`. Crie a rede abaixo somente se
`docker network inspect biblioteca-network` informar que ela não existe:

```powershell
docker network create biblioteca-network
docker compose --env-file Auth.env -f docker-compose-db.yml up -d
docker compose --env-file Auth.env -f docker-compose-db.yml ps
```

`--env-file Auth.env` é necessário: Compose não carrega esse arquivo
automaticamente como o Spring. O banco atende no host em **5433**.

**Com PostgreSQL instalado**, crie usuário e banco usando uma conta
administrativa; utilize a mesma senha do arquivo:

```sql
CREATE ROLE biblioteca_user LOGIN PASSWORD 'troque-esta-senha-local';
CREATE DATABASE biblioteca OWNER biblioteca_user;
```

Ajuste `DB_URL` para a porta instalada, normalmente
`jdbc:postgresql://localhost:5432/biblioteca`. Use banco vazio na primeira
instalação. Flyway cria o schema; não habilite baseline para contornar erros.

## 4. Compilar e executar

```powershell
npm.cmd ci --ignore-scripts --no-audit --no-fund
npm.cmd run build:css
npm.cmd run check:css
.\mvnw.cmd spring-boot:run
```

Acesse `http://localhost:8080/`. Cadastro e login ficam em `/cadastro` e
`/login`; a galeria fica em `/portal/bibliotecas`.
Cadastre a conta, entre no portal e selecione uma biblioteca. Login sozinho
não cria vínculo institucional.

Para testar a administração do portal, um responsável confere o ID da conta
global na tabela `usuarios`, preenche `PORTAL_ADMIN_IDS` com IDs separados por
vírgula e reinicia. Lista vazia nega acesso. Cargo administrativo de uma
biblioteca não concede administração do portal.

## 5. Validar e parar

Em outro terminal, na mesma raiz:

```powershell
npm.cmd run test:js
.\mvnw.cmd test
```

A suíte geral usa banco de teste isolado. A integração PostgreSQL exige
configuração própria; veja [testes](testes-e-contribuicao.md).
Interrompa o Spring com `Ctrl+C`. Para parar o banco Docker:

```powershell
docker compose --env-file Auth.env -f docker-compose-db.yml down
```

Não use `down -v`: ele remove o volume com os dados.

## Outros ambientes e problemas comuns

Linux/macOS usam `npm` e `./mvnw`; se necessário, execute `chmod +x mvnw`.
Mantenha `Auth.env` na raiz e use Temurin JDK 27.0.1.1+4 para reproduzir o CI.

| Sintoma | Conferir |
| --- | --- |
| Banco recusou conexão | Porta 5432/5433, senha, banco e saúde do serviço |
| Senha mudou, mas banco não | Variáveis de criação não alteram volume PostgreSQL já inicializado |
| Estilos ausentes | Executar `build:css`; Maven sozinho não compila CSS |
| PowerShell bloqueou npm.ps1 | Usar `npm.cmd`; não mudar política global |
| Porta 8080 ocupada | Definir `SERVER_PORT` em `Auth.env` e reiniciar |
| Administração retornou 403 | ID no banco correto, conta ativa e processo reiniciado |
| Variável parece ignorada | Ambiente do processo pode prevalecer sobre o arquivo |
| Wrapper não iniciou | Conferir JDK, rede e `.\mvnw.cmd --version` |

Logs privados ficam em `logs/`; uploads em `uploads/`. `LOG_DIR` e
`UPLOAD_DIR` alteram esses destinos. Não envie essas pastas ao Git.

## Suporte por e-mail (opcional)

O sistema inicia com o canal desligado. Para testar envios reais, configure
somente no seu `Auth.env`:

```properties
SUPORTE_EMAIL_HABILITADO=true
SUPORTE_EMAIL_REMETENTE=suporte@exemplo.com
SUPORTE_EMAIL_DESTINATARIO=suporteportalbd@gmail.com
SUPORTE_SMTP_HOST=smtp.gmail.com
SUPORTE_SMTP_PORT=587
SUPORTE_SMTP_USERNAME=suporte@exemplo.com
SUPORTE_SMTP_PASSWORD=troque-pela-senha-de-aplicativo
SUPORTE_SMTP_AUTH=true
SUPORTE_SMTP_STARTTLS=true
SUPORTE_SMTP_SSL=false
```

Para Gmail, use senha de aplicativo da conta habilitada para isso, não a senha
normal. Use os dados do seu provedor; o exemplo não é uma credencial.
Reinicie a aplicação e abra `/portal/suporte`. Envie uma mensagem identificada
como teste, confira o protocolo e o recebimento no destino/spam.
Um protocolo confirma aceitação pelo SMTP; não prova entrega final.
Nunca copie credenciais para issue, PR, captura de tela ou documentação.
