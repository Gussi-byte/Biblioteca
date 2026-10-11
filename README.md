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
| `JPA_DDL_AUTO` | Não | Estratégia do schema; padrão local `update` |
| `JPA_SHOW_SQL` | Não | Exibe SQL para diagnóstico; padrão `false` |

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

- substituir `spring.jpa.hibernate.ddl-auto=update` por migrações versionadas
  antes da primeira implantação de produção;
- substituir entidades JPA expostas às views por DTOs específicos e então
  desabilitar `spring.jpa.open-in-view` sem provocar carregamentos tardios;
- adicionar confirmação de e-mail caso o cadastro local passe a depender da
  existência real da caixa postal;
- mover capas para armazenamento dedicado quando houver mais de uma instância
  da aplicação.

Esses itens ficam documentados, mas não são implementados antecipadamente para
evitar complexidade sem requisito atual.
