# Arquitetura

## Visão geral

A aplicação é um monólito modular Spring Boot organizado por funcionalidade.
Cada pacote diretamente abaixo de `com.library.demo` representa um módulo ou
uma responsabilidade transversal. Subpacotes só são criados quando separam
responsabilidades existentes.

O fluxo mais comum é:

```text
requisição → web/controller → aplicação → domínio
                         ↘ persistência → PostgreSQL
```

- **Web/controller:** recebe HTTP e encaminha a operação.
- **Aplicação:** executa o caso de uso, controla a transação e possui seus
  contratos `Request` e `Response`.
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

## Convenções de organização

A estrutura segue **package by feature**: os módulos de negócio aparecem
diretamente abaixo do pacote raiz e cada módulo possui apenas as camadas de que
realmente precisa.

```text
com.library.demo
├── acervo
├── biblioteca
├── catalogo
├── emprestimo
├── notificacao
├── preferencia
├── reserva
├── usuario
├── compartilhado
├── configuracao
└── AplicacaoBiblioteca.java
```

Não usamos um agrupador intermediário como `com.library.demo.modulo`. Embora
seja válido em Java, ele acrescentaria um nível apenas visual, aumentaria os
nomes dos imports e esconderia as funcionalidades principais. Manter os módulos
logo abaixo do pacote raiz também segue a descoberta padrão usada pelo Spring
Modulith caso essa validação seja adotada no futuro.

Dentro de um módulo, a estrutura disponível é:

```text
modulo/
├── aplicacao
│   └── dto
├── dominio
├── persistencia
└── web
    └── controller
```

Pacotes específicos, como `seguranca`, `agendamento`, `capa`, `configuracao` e
`compatibilidade`, só existem quando representam uma responsabilidade concreta.
Não criamos antecipadamente `servico`, `casodeuso`, `util` ou
`infraestrutura` vazios.

As convenções Java adotadas são:

- nomes de pacote totalmente em letras minúsculas;
- no máximo um tipo público principal por arquivo, com o mesmo nome do arquivo;
- contratos nomeados por intenção, como `CriacaoRequest`,
  `AtualizacaoRequest` e `Response`, em vez do sufixo genérico `DTO`;
- cada pacote documentado por `package-info.java`;
- `aplicacao` não depende da camada `web` do próprio módulo;
- domínio e persistência não dependem das camadas superiores;
- nenhum subpacote é criado apenas para reduzir visualmente a quantidade de
  itens exibidos no editor.

`PackageArchitectureTest` protege essas decisões e impede o retorno silencioso
dos pacotes legados.

## Multibiblioteca

`Usuario` é a conta global. `VinculoUsuarioBiblioteca` informa em quais
bibliotecas essa pessoa participa e qual é seu perfil em cada uma.

`Biblioteca` é dona dos dados institucionais e possui visibilidade `PUBLICA` ou
`PRIVADA`. Novas instituições são privadas por padrão. O portal global consulta
somente bibliotecas públicas e ativas; um slug privado ou inativo recebe 404 e
não é revelado na listagem.

Cada card público pode expandir uma ficha com descrição, localização, cidade e
país mantidos pela própria instituição. A quantidade do acervo não é um número
manual: o portal calcula os registros ativos vinculados à biblioteca. Esses
metadados são somente informativos e não substituem a resolução segura da
biblioteca atual nos casos de uso protegidos.

`ServicoBibliotecaAtual` ainda resolve a instituição pelo slug configurado e
`ServicoVinculoBiblioteca` exige um vínculo ativo nos fluxos protegidos. O
parâmetro `biblioteca` enviado pelo portal prepara o fluxo de acesso, mas ainda
não substitui a resolução institucional por sessão, domínio ou requisição.

Ainda falta selecionar a instituição por domínio, subdomínio ou sessão. Até o
contexto existir por requisição, não apresente o sistema como pronto para várias
instituições simultâneas.

## Acervo

Catálogo e acervo são módulos diferentes. O catálogo não depende do acervo
institucional. O acervo pode usar uma obra e uma edição do catálogo para criar
o vínculo e os exemplares pertencentes à biblioteca ativa.

Contratos recebidos terminam em `Request`; contratos devolvidos terminam em
`Response`. No acervo, eles pertencem à aplicação para que os casos de uso não
dependam da camada HTTP. Objetos externos da Open Library ou Google Books
permanecem isolados em integração e não substituem contratos da aplicação.

O modelo separa metadados compartilhados do acervo local:

```text
ObraBibliografica
└── Edicao
    └── RegistroAcervo
        └── Exemplar
```

- `ObraBibliografica` guarda identidade, descrição e autoria.
- `Edicao` guarda ISBN e metadados da publicação.
- `RegistroAcervo` vincula a edição à biblioteca e guarda dados locais.
- `Exemplar` guarda tombo, condição, disponibilidade e localização.

ISBN identifica edição, não obra. Empréstimos apontam para o exemplar entregue;
reservas apontam para o registro do acervo. Constraints compostas e
`CirculacaoAcervoService` preservam a cadeia institucional. `Obra` e o
sincronizador legado permanecem somente enquanto existirem consumidores do
modelo anterior.

## Segurança

Spring Security protege rotas por `LEITOR`, `BIBLIOTECARIO` e `ADMINISTRADOR`.
Login local e Google carregam o perfil do vínculo com a biblioteca ativa.
O login local pode criar um token persistente e revogável quando `Lembrar-me`
for selecionado; senha nunca é armazenada no navegador.

O login local limita tentativas repetidas por conta/origem e por origem enquanto
a aplicação opera em uma única instância. Eventos de sucesso, falha e limitação
são pseudonimizados. Uploads de capa PNG/JPEG são decodificados, limitados e
reencodados; extensão e MIME enviados pelo cliente não são aceitos isoladamente
como prova do conteúdo.

Uma operação institucional nunca deve aceitar um `bibliotecaId` enviado pelo
cliente como autorização. O servidor resolve a biblioteca e verifica o vínculo.

## Banco e arquivos

Flyway controla o schema e Hibernate usa `ddl-auto=validate`. Uploads ficam fora
do classpath, no diretório configurado por `UPLOAD_DIR`.

## Frontend

Thymeleaf compõe páginas e fragments, JavaScript usa módulos por domínio e o
Lightning CSS produz os bundles de página. Componentes compartilhados e o tema
whitelabel mantêm carregamento independente. Consulte a
[arquitetura CSS](arquitetura-css.md).
