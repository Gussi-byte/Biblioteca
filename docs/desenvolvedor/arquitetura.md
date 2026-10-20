# Arquitetura

## Visão geral

A aplicação é um monólito Spring Boot organizado por domínio. Cada domínio
mantém junto o código HTTP, as regras de negócio e a persistência relacionada.

O fluxo mais comum é:

```text
requisição → web → aplicação → domínio
                         ↘ persistência → PostgreSQL
```

- **Web:** recebe HTTP, valida a entrada e devolve a resposta.
- **Aplicação:** executa o caso de uso e controla a transação.
- **Domínio:** representa os conceitos e protege regras do próprio objeto.
- **Persistência:** consulta ou grava dados.
- **Request/Response:** define os dados aceitos ou devolvidos pela API.

Controllers não devem conter consultas ao banco ou regras extensas. Repositories
não decidem permissões. Services coordenam essas partes sem assumir detalhes de
HTML ou HTTP.

## Domínios

| Pacote | Responsabilidade |
| --- | --- |
| `catalogo` | Obra bibliográfica, edição, autoria e metadados compartilháveis |
| `acervo` | Registros e exemplares pertencentes a cada biblioteca |
| `biblioteca` | Instituição, vínculo do usuário e biblioteca ativa |
| `usuario` | Conta, cadastro, login local e Google |
| `emprestimo` | Empréstimos e renovações |
| `reserva` | Solicitação e ciclo de vida de reservas |
| `notificacao` | Avisos e tarefas de lembrete |
| `preferencia` | Tema, marca e identidade visual |
| `compartilhado` | Erros e componentes usados por mais de um domínio |
| `configuracao` | Segurança, web, senha e agendamento |

## Multibiblioteca

`Usuario` é a conta global. `VinculoUsuarioBiblioteca` informa em quais
bibliotecas essa pessoa participa e qual é seu perfil em cada uma.

`Biblioteca` é a dona dos dados institucionais. A V4 já associa `Obra` a uma
biblioteca. Durante a transição, `ServicoBibliotecaAtual` resolve a Biblioteca
Municipal pelo slug configurado.

`ServicoVinculoBiblioteca` cria vínculos ausentes nos novos cadastros e exige um
vínculo ativo nos fluxos de autenticação. A V5 reconcilia os usuários criados
depois da V2 sem alterar vínculos que já existam.

Ainda falta permitir seleção por domínio, subdomínio ou sessão. A V8 em
desenvolvimento prepara o isolamento da circulação, mas, até existir contexto
por requisição e validação no PostgreSQL, o projeto não deve ser apresentado
como pronto para múltiplas instituições simultâneas.

## Acervo

Catálogo e acervo são módulos diferentes. O catálogo não depende do acervo
institucional. O acervo pode usar uma obra e uma edição do catálogo para criar
o vínculo e os exemplares pertencentes à biblioteca ativa.

```text
catalogo/
├── web/dto/{obra,edicao}
├── aplicacao
├── dominio
└── persistencia

acervo/
├── web/dto/{item,edicao,registro,exemplar}
├── aplicacao
├── dominio
├── persistencia
├── capa
└── compatibilidade
```

Contratos recebidos terminam em `Request`; contratos devolvidos terminam em
`Response`. Objetos externos da Open Library ou Google Books deverão permanecer
em `catalogo.infraestrutura.catalogoexterno` e não podem substituir os contratos
da aplicação.

O cadastro atual de `Obra` continua sendo a entrada principal durante a
transição. A estrutura nova separa metadados compartilhados do acervo local:

```text
ObraBibliografica
└── Edicao
    └── RegistroAcervo
        └── Exemplar
```

- `ObraBibliografica` guarda identidade, descrição, tipo e autoria sem pertencer
  a uma biblioteca.
- `Edicao` guarda ISBN e metadados da publicação, também compartilháveis.
- `RegistroAcervo` vincula a edição à biblioteca e guarda dados locais, como CDU.
- `Exemplar` guarda tombo, condição, disponibilidade e localização da cópia física.

Registros migrados começam `ATIVO`. Cadastros novos começam `RASCUNHO` e só
podem ser publicados depois de receber um exemplar. `INATIVO` retira o item da
futura consulta pública sem apagar identidade, exemplares ou histórico.

A V7 mantém temporariamente `Obra` como registro institucional legado. O
backfill cria uma identidade bibliográfica, uma edição, um registro de acervo e
um exemplar para cada entrada existente. Enquanto as telas e a circulação ainda
apontam para `Obra`, `SincronizadorAcervoLegado` mantém as duas estruturas alinhadas.

Essa estrutura está integrada em `develop` e foi validada pelo CI com
PostgreSQL 16. Produção permanece na V6 até uma futura release autorizada.

Títulos iguais não identificam necessariamente a mesma obra. Uma futura
importação externa poderá sugerir o agrupamento usando título e autoria, mas a
decisão será confirmada pelo responsável pelo cadastro. ISBN identifica a
edição, não a obra.

Na importação e no cadastro manual, ano, ISBN, idioma e número da edição
normalmente criam outra `Edicao` da mesma `Obra`. Autoria diferente, adaptação
com conteúdo próprio ou volume independente devem criar outra `Obra`. Quando
esses sinais não forem conclusivos, o sistema apenas sugere o vínculo e mantém
a decisão com o responsável pelo acervo.

A busca externa deve permitir escolher as edições que realmente existem na
biblioteca. Uma opção recente ou mais completa pode aparecer em destaque, mas
não deve ser importada automaticamente nem substituir outras edições.

Empréstimos deverão apontar para o exemplar entregue. Reservas deverão apontar
para o registro de acervo da biblioteca; o exemplar será escolhido quando a
reserva for atendida. Volume continua como campo legado até que casos reais de
obras em vários tomos justifiquem uma entidade própria.

Na V8 em desenvolvimento, empréstimos recebem o exemplar e reservas recebem o
registro de acervo, sempre acompanhados pela biblioteca. As relações antigas
com `Obra` permanecem durante a compatibilidade. Consultas administrativas,
operações e renovações usam a biblioteca ativa como parte da identificação do
registro.

O empréstimo também guarda o registro de acervo. Constraints compostas validam
a cadeia completa `Obra` â†’ `RegistroAcervo` â†’ `Exemplar`, além da biblioteca.
Isso impede misturar registros diferentes da mesma instituição por erro de
código ou alteração direta no banco.

`CirculacaoAcervoService` concentra a resolução e os locks de registro e
exemplar. As mudanças de disponibilidade pertencem a `Exemplar`; a atualização
de `Obra` continua apenas para preservar o frontend atual. A criação de várias
cópias permanece bloqueada até a API e as telas escolherem explicitamente o
exemplar usado em cada empréstimo.

Essa estrutura evita estado institucional global na circulação. Entretanto, o
resolvedor atual ainda usa o slug padrão. Bibliotecas diferentes só devem ser
atendidas simultaneamente depois que o contexto for resolvido por requisição,
como domínio ou sessão.

## Segurança

Spring Security protege rotas por perfil. O login pode usar senha local ou
Google. Ambos carregam o perfil do vínculo com a biblioteca ativa. O perfil
global de `Usuario` continua no modelo somente durante a migração gradual.

Uma operação institucional nunca deve aceitar um `bibliotecaId` enviado pelo
cliente como autorização. O servidor resolve a biblioteca e verifica o vínculo.

## Banco e arquivos

Flyway controla o schema e Hibernate usa `ddl-auto=validate`. Uploads ficam fora
do classpath, no diretório configurado por `UPLOAD_DIR`.
