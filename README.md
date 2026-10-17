# Biblioteca Municipal

Aplicação web para gestão de acervo, usuários, empréstimos, reservas,
renovações e notificações. O projeto usa Spring Boot, Spring Security,
Thymeleaf, PostgreSQL e autenticação OpenID Connect com Google.

## Requisitos

- Java 26
- PostgreSQL
- Maven Wrapper incluído no repositório
- Cliente OAuth 2.0 do Google para usar login social

## Configuração local

As credenciais são lidas exclusivamente de variáveis de ambiente. Nunca
adicione o arquivo `Auth.env` ou segredos ao Git.

Variáveis utilizadas:

| Variável | Obrigatória | Finalidade |
| --- | --- | --- |
| `DB_PASSWORD` | Sim | Senha do PostgreSQL |
| `DB_URL` | Não | URL JDBC; o padrão aponta para `biblioteca` local |
| `DB_USERNAME` | Não | Usuário do banco; padrão `postgres` |
| `GOOGLE_CLIENT_ID` | Sim para OAuth | Identificador do cliente Google |
| `GOOGLE_CLIENT_SECRET` | Sim para OAuth | Segredo do cliente Google |
| `UPLOAD_DIR` | Não | Diretório externo para capas e imagens da marca; padrão `uploads` |
| `JPA_SHOW_SQL` | Não | Exibe SQL para diagnóstico; padrão `false` |
| `FLYWAY_BASELINE_ON_MIGRATE` | Não | Use `true` somente na primeira execução sobre um banco legado |
| `BIBLIOTECA_SLUG_PADRAO` | Não | Biblioteca ativa durante a transição multibiblioteca; padrão `biblioteca-municipal` |
| `BIBLIOTECA_RESERVA_PRAZO_DIAS` | Não | Prazo de retirada após aprovação; padrão `3` |
| `BIBLIOTECA_RENOVACAO_PRAZO_DIAS` | Não | Dias acrescentados em uma renovação; padrão `7` |
| `BIBLIOTECA_NOTIFICACAO_RESERVA_AVISO_HORAS` | Não | Antecedência do aviso de expiração; padrão `24` |
| `BIBLIOTECA_NOTIFICACAO_EMPRESTIMO_AVISO_DIAS` | Não | Antecedência do aviso de devolução; padrão `2` |
| `BIBLIOTECA_RESERVA_VERIFICACAO_EXPIRACAO_MS` | Não | Intervalo da tarefa de expiração; padrão `60000` |
| `BIBLIOTECA_NOTIFICACAO_VERIFICACAO_LEMBRETES_MS` | Não | Intervalo da tarefa de lembretes; padrão `60000` |

No PowerShell, carregue o arquivo local antes de iniciar:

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

Para testar por HTTPS com ngrok, ative o perfil que configura cookies seguros
e cabeçalhos do proxy:

```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=ngrok"
```

Cadastre no Google Cloud a URI de retorno correspondente ao ambiente, por
exemplo `http://localhost:8080/login/oauth2/code/google` no ambiente local.

## Migrações do banco de dados

O Flyway executa automaticamente os scripts de `src/main/resources/db/migration`
antes de o Hibernate validar o schema. Os arquivos seguem o padrão
`V<versão>__<descrição>.sql`, por exemplo `V2__cria_exemplares.sql`.

Uma migração versionada que já tenha sido aplicada não deve ser editada.
Correções e evoluções devem ser feitas em uma nova versão.

Em um banco vazio, `V1__schema_inicial.sql` cria o schema completo. Para adotar
o Flyway em um banco existente criado anteriormente pelo Hibernate, faça um
backup, confirme que a aplicação aponta para o banco correto e execute uma única
vez com:

```powershell
$env:FLYWAY_BASELINE_ON_MIGRATE = "true"
.\mvnw.cmd spring-boot:run
Remove-Item Env:FLYWAY_BASELINE_ON_MIGRATE
```

O Flyway registrará a versão `1` sem reaplicar o schema inicial. Nas execuções
seguintes, mantenha `FLYWAY_BASELINE_ON_MIGRATE=false`. O Hibernate usa
`ddl-auto=validate`: divergências interrompem a inicialização em vez de alterar
silenciosamente o banco.

Cada banco possui seu próprio histórico do Flyway. Assim, o banco local e o
banco usado no deploy devem ser preparados e verificados separadamente:

- banco legado com tabelas e sem `flyway_schema_history`: faça backup e use
  `FLYWAY_BASELINE_ON_MIGRATE=true` somente na primeira inicialização;
- banco vazio: mantenha `FLYWAY_BASELINE_ON_MIGRATE=false` para que a migration
  `V1` crie o schema;
- banco já controlado pelo Flyway: mantenha a opção em `false` e deixe as novas
  migrations serem executadas em ordem.

No deploy, configure `DB_URL`, `DB_USERNAME` e `DB_PASSWORD` como segredos do
ambiente ou da plataforma. Não copie o `Auth.env` local para o servidor e não
grave credenciais em migrations. Antes do primeiro baseline do banco remoto,
confirme a URL de destino. Um backup independente, fora do servidor, continua
recomendado para recuperação de desastre.

O workflow de deploy interrompe a execução antes de desligar a aplicação atual
quando encontra um banco legado sem histórico do Flyway. Ao receber a autorização
`baseline_remoto`, ele cria primeiro um `pg_dump` privado no diretório
`biblioteca-infra/backups` do servidor e cancela o baseline se o backup falhar ou
ficar vazio. Depois, confirma que a V1 foi registrada como `BASELINE` e que todas
as migrations esperadas foram aplicadas. Execute manualmente o workflow **Deploy
Automático Biblioteca** e habilite essa opção somente na primeira adoção do
Flyway; os deploys automáticos seguintes voltam a usar o baseline desativado.

Quando o banco já possui histórico e há uma nova migration pendente, o mesmo
workflow cria um `pg_dump` antes de interromper a aplicação atual. O nome do
arquivo registra as versões de origem e destino. Se o dump falhar ou ficar
vazio, a migration e o deploy são cancelados.

Os backups `biblioteca_pre_flyway_*.dump` armazenados no servidor possuem
retenção padrão de 30 dias. O workflow **Retenção dos Backups da Biblioteca**
executa diariamente e remove somente arquivos desse padrão que já expiraram.
Em uma execução manual, o campo `retention_days` permite usar temporariamente
outro prazo inteiro positivo. Backups externos ao servidor devem seguir uma
política própria de retenção.

## Arquitetura

O código de produção é organizado por domínio:

- `acervo`: obras, autores, categorias e upload de capas;
- `usuario`: cadastro, autenticação local e vínculo Google;
- `emprestimo`: empréstimos e solicitações de renovação;
- `reserva`: ciclo de vida das reservas;
- `notificacao`: notificações e lembretes;
- `compartilhado`: contratos e tratamento de erros compartilhados;
- `config`: configuração técnica da aplicação.

Controllers cuidam do protocolo HTTP, services concentram casos de uso,
models preservam estado e invariantes, e repositories isolam persistência.
Regras reutilizadas por mais de um fluxo devem ter uma única implementação.

`RegrasUsuario` centraliza limites e normalização usados pelos cadastros local
e Google. `FachadaUsuarioAutenticado` é o ponto único para resolver a conta da
sessão, independentemente de a autenticação ter ocorrido por senha ou Google.

## Documentação técnica

Os documentos em [`docs`](docs) separam a visão macro da aplicação do catálogo
detalhado dos tipos Java. A arquitetura apresenta pilha técnica, camadas,
pacotes e dependências; o catálogo registra a responsabilidade e a localização
de cada classe, interface, record e enum.

As descrições dos domínios ficam nos arquivos `package-info.java`, enquanto o
papel de cada tipo deve ser registrado no JavaDoc da própria classe. Consulte
o [`guia da documentação`](docs/README.md) para acessar os documentos.
O histórico da reorganização JavaScript está consolidado na arquitetura e no
diagnóstico de qualidade.

## Segurança

- Senhas são armazenadas com `PasswordEncoder`; texto puro não é persistido.
- CSRF permanece habilitado, inclusive nos formulários que iniciam OAuth.
- Contas criadas pelo Google recebem somente o perfil `LEITOR`.
- Uma conta local existente precisa ser autenticada antes do vínculo Google.
- O login usa resposta genérica para não revelar se determinado e-mail existe.
- Endpoints administrativos exigem `BIBLIOTECARIO` ou `ADMINISTRADOR`;
  endpoints do Actuator exigem `ADMINISTRADOR`.
- Uploads recebem nome aleatório, extensão permitida e verificação de caminho.

## Testes

Execute toda a suíte antes de integrar uma alteração:

```powershell
.\mvnw.cmd clean verify
npm run test:js
```

Os testes cobrem serviços de domínio, autenticação Google, uploads, contratos
HTTP, carregamento do contexto e integridade da estrutura de recursos. O
relatório de cobertura Java é gerado em `target/site/jacoco/index.html`; use-o
para localizar riscos sem transformar a porcentagem em objetivo isolado.
Os testes JavaScript usam o executor nativo do Node.js e não exigem instalação
de pacotes adicionais.

## Fluxo de versionamento

As mudanças publicadas são registradas em `CHANGELOG.md`. Ao preparar uma nova
versão, atualize o número no `pom.xml` e as mensagens destinadas ao usuário no
fragmento `fragments/changelog.html`; a versão exibida na interface é fornecida
automaticamente pelo build Maven.

Use branches curtas por mudança e commits pequenos com intenção explícita,
por exemplo:

```text
feat: adiciona vínculo de conta Google
refactor: centraliza regras de cadastro de usuário
test: cobre resolução da identidade autenticada
fix: impede duplicação de categorias por capitalização
```

Antes de abrir ou revisar uma mudança, confira `git diff`, execute os testes e
evite misturar formatação ampla com alteração funcional no mesmo commit.

## Evoluções planejadas

- substituir entidades JPA expostas às views por DTOs específicos e então
  desabilitar `spring.jpa.open-in-view` sem provocar carregamentos tardios;
- adicionar confirmação de e-mail caso o cadastro local passe a depender da
  existência real da caixa postal;
- mover capas para armazenamento dedicado quando houver mais de uma instância
  da aplicação.

Esses itens ficam documentados, mas não são implementados antecipadamente para
evitar complexidade sem requisito atual.
