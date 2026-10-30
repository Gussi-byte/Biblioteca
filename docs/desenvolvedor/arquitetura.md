# Arquitetura

## Visão geral

A aplicação é um monólito modular Spring Boot organizado por funcionalidade
(package by feature):

```text
requisição → web/controller → aplicação → domínio
                         ↘ persistência → PostgreSQL
```

- controller adapta HTTP;
- aplicação coordena casos de uso e transações;
- domínio protege invariantes;
- persistência consulta e grava;
- contratos `Request`/`Response` pertencem à aplicação quando são usados
  pelo caso de uso.

Controllers não consultam banco diretamente, repositories não decidem
permissões e entidades não dependem de web.

## Módulos principais

| Módulo | Responsabilidade |
| --- | --- |
| `biblioteca` | instituição, visibilidade e vínculo institucional |
| `usuario` | conta global, login local/Google e gestão |
| `catalogo` | obra bibliográfica, edição, autoria e metadados |
| `acervo` | registro e exemplar de cada biblioteca |
| `emprestimo` | retirada, devolução e renovação |
| `reserva` | solicitação, aprovação, cancelamento e expiração |
| `notificacao` | avisos e tarefas |
| `preferencia` | tema e identidade visual |
| `compartilhado` | recursos realmente usados por vários módulos |
| `configuracao` | segurança, web, senha e agendamento |

Estrutura interna quando necessária:

```text
modulo/
├── aplicacao/dto
├── dominio
├── persistencia
└── web/controller
```

Não crie pacote intermediário `modulo`, camadas vazias ou utilitários
genéricos. `PackageArchitectureTest` protege as dependências.

## Multibiblioteca

`Usuario` é identidade global. `VinculoUsuarioBiblioteca` define perfil e
estado em cada `Biblioteca`. Suspender um vínculo não deve apagar nem bloquear
a conta global.

O portal lista somente bibliotecas `PUBLICA` e ativas. Novas instituições são
`PRIVADA` por padrão. O servidor, nunca o cliente, resolve a biblioteca ativa
e verifica o vínculo antes de ler ou alterar dados institucionais.

A resolução ainda usa `BIBLIOTECA_SLUG_PADRAO`; o parâmetro do portal prepara
o fluxo, mas ainda não estabelece contexto institucional por sessão/domínio.
Não trate a aplicação como multitenant completa até essa fronteira ser concluída.

## Catálogo, acervo e circulação

```text
ObraBibliografica
└── Edicao
    └── RegistroAcervo
        └── Exemplar
```

- ISBN identifica edição, não obra;
- registro vincula edição e biblioteca;
- exemplar representa a cópia física;
- empréstimo aponta para o exemplar entregue;
- reserva aponta para o registro do acervo.

`Obra`, `ObraService` e `SincronizadorAcervoLegado` ainda sustentam
consumidores antigos. Só remova a compatibilidade após migrar e testar todos.

Classes de referência: `ServicoBibliotecaAtual`,
`ServicoVinculoBiblioteca`, `GestaoUsuarioService`,
`CirculacaoAcervoService`, `EmprestimoService`, `RenovacaoService`,
`ReservaService`, `IdentidadeVisualService` e `ServicoNotificacao`.

## Segurança

- Spring Security controla autenticação, autorização e CSRF;
- papéis institucionais: `LEITOR`, `BIBLIOTECARIO` e `ADMINISTRADOR`;
- senhas locais usam BCrypt;
- Google usa OIDC, `email_verified` e o `sub` como identificador estável;
- Remember-Me usa token persistente revogável, nunca senha no navegador;
- JPA e JDBC parametrizado evitam concatenação de entrada em SQL;
- Thymeleaf escapa texto por padrão;
- upload é limitado, decodificado e reencodado;
- logs de segurança não devem conter senha, token, cookie, e-mail ou telefone
  completos.

Uma operação institucional não aceita `bibliotecaId` do cliente como
autorização.

## Dados e integrações

PostgreSQL é o banco de produção; H2 apoia testes isolados. Flyway é a fonte do
schema e Hibernate usa `ddl-auto=validate`.

Integrações atuais: Google OIDC e Open Library. Objetos externos ficam isolados
em integração e não substituem contratos da aplicação.

Uploads ficam fora do classpath no diretório `UPLOAD_DIR`. Caminhos públicos
já persistidos são contratos e não devem ser movidos sem compatibilidade.

## Frontend

Thymeleaf usa shells de rota, partes exclusivas por feature e fragments
compartilhados. JavaScript usa ES Modules por feature/camada. Lightning CSS
produz bundles reproduzíveis com CSS Modules desabilitado. Consulte
[Frontend](frontend.md).
