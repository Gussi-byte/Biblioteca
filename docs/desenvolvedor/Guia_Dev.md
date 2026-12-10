# Instalar e executar

Passo a passo para rodar o projeto localmente. Os comandos usam PowerShell;
execute-os na raiz do clone. No Linux, use npm e ./mvnw no lugar de npm.cmd
e .\mvnw.cmd.

## 1. Instalar os requisitos

Instale Git, JDK 27 atualizado, Node.js 24 com npm e Docker com Compose.
PostgreSQL 16 instalado diretamente é alternativa ao Docker.
Não basta instalar uma extensão de IDE: os executáveis precisam estar no PATH.

A referência do JDK de build/runtime é o [Dockerfile](../../Dockerfile);
o alvo de compilação fica no [pom.xml](../../pom.xml).
Maven global não é necessário.

```powershell
git --version
java --version
node --version
npm.cmd --version
docker version
docker compose version
```

Se java não for encontrado ou a versão estiver diferente, ajuste JAVA_HOME/PATH
e abra outro terminal. A IDE deve usar o mesmo JDK.

## 2. Baixar e configurar

```powershell
git clone https://github.com/Gussi-byte/Biblioteca.git
Set-Location Biblioteca
Copy-Item Auth.env.example Auth.env
.\mvnw.cmd --version
```

Copie o modelo somente na primeira preparação, preservando configurações existentes.
Edite Auth.env localmente; o Spring o carrega automaticamente.
Não execute esse arquivo como script nem o envie ao Git.
A primeira execução do Wrapper precisa de internet para baixar o Maven.

Preencha conforme [Auth.env.example](../../Auth.env.example):

| Variável | Configuração local |
| --- | --- |
| DB_USERNAME / DB_PASSWORD / DB_NAME | Usuário, senha e nome do banco local |
| DB_URL | URL JDBC do banco escolhido no próximo passo |
| REMEMBER_ME_KEY | Chave aleatória estável, com pelo menos 32 caracteres |
| SESSION_COOKIE_SECURE / REMEMBER_ME_SECURE_COOKIE | false para HTTP localhost; true em HTTPS |
| PORTAL_ADMIN_IDS | IDs das contas locais autorizadas a administrar o portal; vazio nega acesso |

Para gerar a chave local, copie o resultado para REMEMBER_ME_KEY:

```powershell
$chaveLocal = New-Object byte[] 48
$geradorLocal = [Security.Cryptography.RandomNumberGenerator]::Create()
try { $geradorLocal.GetBytes($chaveLocal) } finally { $geradorLocal.Dispose() }
[Convert]::ToBase64String($chaveLocal)
```

OAuth e SMTP são opcionais. Para começar com login local, deixe as credenciais
Google vazias e SUPORTE_EMAIL_HABILITADO=false.
Não é preciso configurar e-mail para conhecer as telas.

## 3. Preparar o banco

Com Docker em execução, crie a rede somente se ainda não existir:

```powershell
docker network create biblioteca-network
docker compose --env-file Auth.env -f docker-compose-db.yml up -d
docker compose --env-file Auth.env -f docker-compose-db.yml ps
```

Aguarde o banco ficar healthy. Mantendo os padrões, configure
DB_URL=jdbc:postgresql://localhost:5433/biblioteca.
O modelo usa porta 5432: ajuste para 5433 se escolher esse Compose.
Variáveis DB_USERNAME, DB_PASSWORD e DB_NAME alimentam também a criação do banco.

Se preferir PostgreSQL instalado, crie usuário e banco conforme
[banco e deploy](banco-e-deploy.md#preparar-postgresql-sem-docker),
usando a porta da instalação na URL.
Não é necessário subir os dois bancos.

## 4. Instalar assets e iniciar

```powershell
npm.cmd ci --ignore-scripts --no-audit --no-fund
npm.cmd run build:css
.\mvnw.cmd spring-boot:run
```

Abra [localhost:8080](http://localhost:8080).
O Spring aplica as migrations antes de atender.
Cadastre uma conta pela interface para testar o login.
Para habilitar administração global, consulte o ID dessa conta no banco local,
adicione-o a PORTAL_ADMIN_IDS e reinicie a aplicação.

Maven sozinho não compila o CSS: repita build:css após alterações nos estilos.
As suítes e o relatório de cobertura estão no [guia de testes](testes-e-contribuicao.md).

## 5. Conferir e encerrar

Verifique abertura do portal, cadastro/login e galeria.
Sem integração Google/SMTP configurada, valide somente os fluxos locais.
Diretórios locais de uploads e logs são criados conforme a configuração.

Para parar a aplicação, use Ctrl+C. Para parar o banco preservando os dados:

```powershell
docker compose --env-file Auth.env -f docker-compose-db.yml down
```

Não acrescente -v: essa opção remove volumes.

## Problemas comuns

| Sintoma | Conferir |
| --- | --- |
| Banco indisponível | Contêiner healthy, URL/porta, usuário e senha locais |
| Falha de Flyway | Mensagem da migration e schema existente; não usar baseline automático como atalho |
| Tela sem estilos | Executar build:css antes de reiniciar |
| Porta HTTP ocupada | Encerrar a instância anterior ou configurar SERVER_PORT local |
| Maven usa outra JVM | Resultado de .\mvnw.cmd --version e JAVA_HOME |
| Acesso administrativo recusado | ID correto em PORTAL_ADMIN_IDS e reinício após a alteração |

## Outros guias

[Arquitetura](arquitetura.md) · [Frontend](frontend.md) ·
[Banco e deploy](banco-e-deploy.md) · [Testes](testes-e-contribuicao.md).
