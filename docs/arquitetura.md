# Arquitetura da Biblioteca Municipal

> Mapa direto dos domínios, camadas e dependências internas do código Java.

## Propósito

Mostrar como o sistema está dividido e quais áreas dependem umas das outras.
As descrições vêm dos JavaDocs e dos arquivos `package-info.java`.

## Pilha técnica

| Base | Versão | Função |
| --- | --- | --- |
| Java | 26 | Linguagem e plataforma |
| Spring Boot | 4.1.1 | Framework principal |
| Maven Wrapper | 3.9.16 | Build e dependências |
| library-demo | 0.0.1-SNAPSHOT | Versão atual da aplicação |

| Tecnologia | Artefato | Versão | Escopo | Uso |
| --- | --- | --- | --- | --- |
| Spring Boot Actuator | `org.springframework.boot:spring-boot-starter-actuator` | gerenciada pelo Spring Boot | compile | Saúde e informações operacionais |
| Thymeleaf | `org.springframework.boot:spring-boot-starter-thymeleaf` | gerenciada pelo Spring Boot | compile | Renderização dos templates HTML |
| Thymeleaf Security | `org.thymeleaf.extras:thymeleaf-extras-springsecurity6` | gerenciada pelo Spring Boot | compile | Integração entre templates e segurança |
| Spring Web | `org.springframework.boot:spring-boot-starter-web` | gerenciada pelo Spring Boot | compile | Aplicação web e APIs HTTP |
| H2 Database | `com.h2database:h2` | gerenciada pelo Spring Boot | test | Banco isolado dos testes de contexto |
| Spring MVC Test | `org.springframework.boot:spring-boot-starter-webmvc-test` | gerenciada pelo Spring Boot | test | Testes da camada MVC |
| Spring Boot Test | `org.springframework.boot:spring-boot-starter-test` | gerenciada pelo Spring Boot | test | Base dos testes automatizados |
| Spring Boot DevTools | `org.springframework.boot:spring-boot-devtools` | gerenciada pelo Spring Boot | runtime · opcional | Recarga e apoio ao desenvolvimento |
| Spring Data JPA | `org.springframework.boot:spring-boot-starter-data-jpa` | gerenciada pelo Spring Boot | compile | Persistência de entidades com JPA |
| PostgreSQL Driver | `org.postgresql:postgresql` | gerenciada pelo Spring Boot | runtime | Conexão com PostgreSQL |
| Spring Security | `org.springframework.boot:spring-boot-starter-security` | gerenciada pelo Spring Boot | compile | Autenticação e autorização |
| Jakarta Validation | `org.springframework.boot:spring-boot-starter-validation` | gerenciada pelo Spring Boot | compile | Validação dos dados de entrada |
| OAuth2 Client | `org.springframework.boot:spring-boot-starter-security-oauth2-client` | gerenciada pelo Spring Boot | compile | Login com provedores OAuth2 |
| Cropper.js | `org.webjars.npm:cropperjs` | 2.1.0 | compile | Recorte e enquadramento de imagens |
| JaCoCo | `org.jacoco:jacoco-maven-plugin` | 0.8.15 | build | Relatório de cobertura dos testes Java |

## Organização em camadas

O fluxo principal segue a separação abaixo:

```text
Interface HTML/JavaScript
          ↓
Controllers MVC e REST
          ↓
Serviços e regras da aplicação
          ↓
Repositórios JPA
          ↓
H2 ou PostgreSQL
```

| Camada | Responsabilidade |
| --- | --- |
| `controller` | Receber requisições HTTP, validar contratos e devolver páginas ou respostas REST |
| `dto` | Transportar dados sem expor diretamente as entidades persistentes |
| `service` | Coordenar casos de uso, transações e regras da aplicação |
| `repository` | Executar consultas e persistir dados com Spring Data JPA |
| `model` | Representar entidades, estados e regras centrais dos domínios |
| `seguranca` | Resolver autenticação, autorização e identidade do usuário |
| `configuracao` | Configurar Spring, recursos web, agendamentos e integrações técnicas |
| `agendamento` | Executar tarefas automáticas de lembrete e expiração |
| `mapper` | Converter entidades e contratos de entrada ou saída |
| `compartilhado` | Reunir tratamento de erros e componentes transversais |

## Módulos da interface JavaScript

A interface usa módulos ES nativos, sem empacotador. Cada script de página
declara suas dependências com `import`; utilitários internos não são publicados
em `window`. A única fronteira global intencional é `window.Cropper`, fornecida
pelo WebJar externo.

```text
template Thymeleaf (`type="module"`)
              ↓
contexto de domínio / ponto de entrada
              ↓
api + regras + componentes
              ↓
componentes compartilhados (HTTP, CSRF, toast e utilitários)
```

- `js/acervo`, `js/emprestimo`, `js/reserva`, `js/notificacao` e
  `js/preferencia`: contextos já migrados para a organização orientada a
  domínio;
- `api`: adapta o domínio aos endpoints HTTP do backend;
- `regras`: mantém transformações e decisões puras, sem dependência do DOM;
- `componentes`: controla uma parte visual coesa, como painel, formulário ou
  modal;
- o arquivo de entrada do contexto apenas compõe módulos e coordena casos de
  uso da página;
- `js/compartilhado`: reúne capacidades transversais divididas entre `api`,
  `componentes` e `utilitarios`, sem conhecimento de um domínio específico;
- as antigas pastas técnicas `js/components` e `js/funcionalidades` foram
  esvaziadas e não existem mais pontos de entrada soltos na raiz de `js`;
- `js/usuario` reúne autenticação, cadastro e perfil, enquanto
  `js/configuracao/inicializacao.js` inicia os comportamentos gerais da página
  pública;
- comunicação entre componentes ocorre por imports ou eventos semânticos;
- handlers inline e APIs internas em `window` são bloqueados por teste;
- imports relativos são validados para impedir referências a módulos ausentes.

Essa aplicação de DDD no frontend delimita capacidades do negócio, em vez de
reproduzir classes ou entidades do backend. Cada contexto reúne tudo que precisa
para entregar seu comportamento e expõe somente imports ES explícitos. Acesso
HTTP e regras puras permanecem fora dos scripts de página, permitindo testar
decisões sem DOM e trocar detalhes de transporte sem reescrever a apresentação.

No contexto `acervo`, `repositorio.js` apenas coordena API e resultados. O
formulário encapsula campos, categorias, capa e zoom; o modal de exclusão mantém
seu próprio estado de processamento e foco. A sidebar móvel é controlada somente
por `compartilhado/componentes/sidebar.js`, evitando dois listeners para o mesmo
comportamento.

No contexto `emprestimo`, `painel-emprestimos.js` concentra filtros, abas,
indicadores e
renderização da tabela. O orquestrador fornece a coleção e recebe ações
semânticas de visualizar, devolver ou excluir, sem conhecer a estrutura das
linhas da tabela.

O contexto `reserva` atende os fluxos pessoal e administrativo. Suas APIs de
consulta e decisão ficam no próprio domínio; o perfil usa um painel de cartões e
um modal de cancelamento independentes, enquanto a área administrativa usa uma
fila que unifica reservas e renovações pendentes. Os arquivos de entrada
coordenam carregamento e decisões, sem montar a interface.

Em `notificacao`, o ponto de entrada apenas inicializa o painel. Consulta,
contagem e atualização ficam na API, enquanto decisões puras como contagem local
e validação de destinos ficam em `regras`. Em `preferencia`, persistência,
identidade visual e edição de recorte também permanecem dentro da fronteira do
próprio contexto.

O contexto `compartilhado` não funciona como uma pasta genérica para qualquer
código. `api/http.js` interpreta respostas HTTP, `api/csrf.js` protege comandos,
`utilitarios` contém funções puras de datas, textos e recursos, e `componentes`
mantém comportamentos visuais reutilizados por mais de um domínio. O antigo
agregador `biblioteca.js` foi removido para que cada consumidor importe somente
a capacidade necessária.

As entradas públicas `acervo.js` e `estante.js` pertencem agora ao contexto
`acervo`. Login, cadastro, dados do perfil, avatar e navegação por abas ficam em
`usuario`. Essa localização define propriedade explícita sem afirmar que todos
os arquivos já estão internamente decompostos; `perfil-dados.js`, por exemplo,
continua como candidato prioritário para separar API, regras e componentes.

## Pacotes e domínios

**98 tipos Java** distribuídos em **9 áreas**.

| Área | Tipos | Camadas | Responsabilidade |
| --- | --- | --- | --- |
| acervo | 14 | controller, dto, model, repository, service | Gerencia o acervo bibliográfico, incluindo obras, autores, categorias, disponibilidade, consultas públicas e upload de capas. |
| configuracao | 6 | raiz | Reúne configurações técnicas do Spring, segurança, agendamento, relógio da aplicação, recursos web e armazenamento local de arquivos. |
| emprestimo | 14 | controller, dto, model, repository, service | Implementa o ciclo de empréstimos e solicitações de renovação, com regras de prazo, devolução, autorização e integração com reservas e notificações. |
| notificacao | 9 | configuracao, controlador, dto, modelo, repositorio, agendamento, servico | Produz, consulta e agenda notificações relacionadas a empréstimos, renovações e reservas dos usuários. |
| preferencia | 17 | controller, dto, model, repository, service | Mantém o tema, a galeria persistida e as imagens aplicadas pela interface whitelabel. |
| raiz | 1 | raiz | Ponto de entrada da aplicação Biblioteca Municipal e raiz dos módulos de domínio, infraestrutura e recursos compartilhados. |
| reserva | 13 | configuracao, controller, dto, mapper, model, repository, agendamento, service | Controla criação, análise, atendimento, cancelamento e expiração de reservas, preservando as transições válidas do domínio. |
| compartilhado | 6 | excecao, web | Contém componentes compartilhados entre domínios, como tratamento de erros, dados comuns das páginas e integração transversal com a camada web. |
| usuario | 18 | controller, dto, model, repository, seguranca, service | Gerencia usuários, perfis, cadastro, autenticação por senha, OpenID Connect com Google e resolução da identidade autenticada. |

## Fluxos entre domínios

- `usuario` fornece identidade e autorização para os fluxos protegidos
- `acervo` fornece as obras usadas por empréstimos e reservas
- `reserva` controla a fila e a disponibilidade futura das obras
- `emprestimo` registra retirada, devolução e renovação
- `notificacao` acompanha prazos e mudanças desses processos
- `preferencia` fornece a identidade visual utilizada pela camada web
- `compartilhado` concentra comportamentos transversais entre os domínios

## Dependências internas

A tabela conta imports entre áreas. Ela indica acoplamento estático, não chamadas em execução.

| Origem | Destino | Imports |
| --- | --- | --- |
| acervo | configuracao | 1 |
| acervo | emprestimo | 1 |
| acervo | reserva | 1 |
| acervo | compartilhado | 3 |
| configuracao | usuario | 4 |
| emprestimo | acervo | 4 |
| emprestimo | notificacao | 2 |
| emprestimo | reserva | 2 |
| emprestimo | compartilhado | 3 |
| emprestimo | usuario | 5 |
| notificacao | emprestimo | 5 |
| notificacao | reserva | 5 |
| notificacao | usuario | 4 |
| preferencia | configuracao | 1 |
| preferencia | usuario | 3 |
| reserva | acervo | 5 |
| reserva | notificacao | 1 |
| reserva | usuario | 6 |
| compartilhado | acervo | 1 |
| compartilhado | preferencia | 4 |
| compartilhado | usuario | 2 |
| usuario | configuracao | 1 |
| usuario | compartilhado | 3 |

## Manutenção

- Atualize a responsabilidade de cada domínio no respectivo `package-info.java`
- Atualize a pilha técnica quando o `pom.xml` mudar
- Revise camadas e dependências quando pacotes ou integrações forem alterados

Consulte também o [catálogo de classes](catalogo-de-classes.md).
