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
