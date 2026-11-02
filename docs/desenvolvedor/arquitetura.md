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

### Decisão: identidade central do portal

O login e o cadastro serão centralizados no Portal de Bibliotecas. As páginas
`login.html` e `cadastro.html` serão reaproveitadas com identidade visual neutra,
sem pertencer a uma biblioteca específica. Páginas institucionais poderão
encaminhar o usuário ao login central preservando o `slug` de origem, mas não
terão credenciais ou contas próprias.

As responsabilidades permanecem separadas:

```text
Usuario                         = identidade global do portal
VinculoUsuarioBiblioteca        = perfil e estado em uma biblioteca
papel futuro do portal          = administração da plataforma
```

Regras aprovadas:

- cadastro no portal cria somente a identidade global;
- primeiro acesso a uma biblioteca pública cria, de forma idempotente, um
  vínculo ativo com perfil `LEITOR`;
- biblioteca privada exige convite ou aprovação;
- ao aprovar a criação de uma biblioteca, o solicitante recebe
  `ADMINISTRADOR` somente nela;
- o mesmo usuário pode ser leitor, bibliotecário ou administrador em
  bibliotecas diferentes;
- suspensão institucional não bloqueia a conta global nem outros vínculos;
- a restrição única `(usuario_id, biblioteca_id)` deve ser preservada;
- empréstimo, reserva, renovação e gestão validam a biblioteca resolvida e o
  vínculo correspondente no servidor.

O ícone vetorial neutro de livro aberto será a marca oficial do portal. Marcas
white label só aparecem após a entrada no contexto de uma biblioteca.

### Evolução planejada

1. consolidar, validar, publicar e preservar o estado estável anterior;
2. adaptar portal, login e cadastro sem alterar inicialmente as regras de
   autenticação;
3. prototipar `Minha conta`, `Minhas bibliotecas`, solicitação de biblioteca e
   administração do portal;
4. definir os contratos HTTP dessas telas;
5. autenticar `Usuario` sem exigir vínculo com a biblioteca padrão;
6. introduzir papéis próprios do portal e o fluxo de solicitação/aprovação;
7. resolver a biblioteca por contexto confiável da requisição;
8. criar vínculos públicos sob demanda e vínculos administrativos na aprovação;
9. migrar usos de `Usuario.perfil` para `VinculoUsuarioBiblioteca.perfil`;
10. integrar frontend/backend e testar isolamento entre bibliotecas.

Durante a transição, rotas antigas de login/cadastro devem redirecionar para o
portal sem quebrar favoritos. O parâmetro de retorno só pode apontar para rotas
internas previamente validadas.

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
