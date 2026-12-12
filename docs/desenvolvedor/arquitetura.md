# Arquitetura

## Modelo da aplicação

O backend é um monólito Spring organizado por funcionalidade, com referências
de DDD. O portal concentra a conta e a administração global; cada biblioteca
possui contexto institucional, acervo, circulação, vínculos e identidade visual.
As tecnologias e dependências estão em [pom.xml](../../pom.xml).

## Pilha técnica

| Tecnologia | Papel |
| --- | --- |
| Java e Spring Boot | Inicialização, configuração e execução dos casos de uso |
| Spring MVC e Thymeleaf | Controllers HTTP e páginas renderizadas no servidor |
| Spring Security / OAuth2 | Login local, OIDC, sessão, CSRF e autorização |
| Jakarta Validation | Validação dos contratos de entrada |
| Spring Data JPA / Hibernate e JDBC | Persistência e consultas |
| PostgreSQL / Flyway | Banco operacional e evolução versionada do schema |
| Actuator / Micrometer | Saúde e instrumentação técnica |
| Spring Mail | Adaptador SMTP |
| Maven Wrapper / Docker / GitHub Actions | Build, empacotamento e entrega |

O frontend usa HTML, CSS e JavaScript modular; sua pilha está no
[guia de frontend](frontend.md). Versões exatas são mantidas nos manifests.

## Fontes e artefatos

`src/main` contém o código e os recursos entregues pela aplicação. `src/test`
valida esse comportamento e fica fora da imagem de produção. Os scripts apoiam
build, testes ou operação; um script só entra no runtime quando o Dockerfile o
copia explicitamente. `target` e `node_modules` são saídas locais, não fontes.

A camada `acervo/compatibilidade` ainda atende rotas e dados existentes. Para
remover uma classe ou método, confira também os templates, a configuração do
Spring e seus consumidores; ausência de chamada Java direta não basta.

## Classes principais para começar

| Classe | Responsabilidade |
| --- | --- |
| [ConfiguracaoSeguranca](../../src/main/java/com/library/demo/configuracao/ConfiguracaoSeguranca.java) | Políticas de autenticação e segurança HTTP |
| [UsuarioService](../../src/main/java/com/library/demo/usuario/aplicacao/UsuarioService.java) | Casos de uso da conta |
| [ServicoVinculoBiblioteca](../../src/main/java/com/library/demo/biblioteca/aplicacao/ServicoVinculoBiblioteca.java) | Entrada e vínculo institucional |
| [ReservaService](../../src/main/java/com/library/demo/reserva/aplicacao/ReservaService.java) | Regras e operações de reserva |
| [EmprestimoService](../../src/main/java/com/library/demo/emprestimo/aplicacao/EmprestimoService.java) | Circulação, renovação e devolução |
| [PainelEngajamentoService](../../src/main/java/com/library/demo/engajamento/aplicacao/PainelEngajamentoService.java) | Composição dos indicadores de uso |

Uma requisição normalmente percorre controller → serviço de aplicação →
regra/entidade e repositório → resposta/view. Nem toda consulta precisa
passar por todas as camadas; cada uma deve ter responsabilidade real.

O catálogo pagina no banco, com busca, filtros e ordenação antes do recorte.
Cada resposta contém até 36 obras e o total dos resultados. Autores e categorias
continuam sob demanda, em lotes de até 50 coleções. Contagens dos filtros são
agregadas no banco; as categorias também são paginadas.

O cadastro e a edição administrativos recebem
[DadosObraRequest](../../src/main/java/com/library/demo/acervo/aplicacao/dto/item/DadosObraRequest.java),
com os metadados permitidos do formulário, em vez de receber a entidade JPA.
A biblioteca vem da sessão; o ID de edição vem da rota; a capa recebe nome gerado
pelo armazenamento. Campos internos ou repetidos são recusados antes da gravação.

Na integração Open Library, OpenLibraryClient cuida do transporte HTTP;
RespostasOpenLibrary descreve o JSON do provedor e MapeadorRespostaOpenLibrary
converte os metadados para os DTOs internos. Esses dois colaboradores ficam
restritos ao adaptador; os casos de uso dependem de CatalogoExternoGateway.

Nas notificações, ServicoNotificacao controla a persistência e a caixa pessoal.
CompositorNotificacao prepara os textos e valida seus prazos, sem gravar dados.
As mensagens são confirmadas na mesma transação do evento que as originou.

## Organização dos pacotes

Raiz: [com.library.demo](../../src/main/java/com/library/demo).

| Área | Responsabilidade |
| --- | --- |
| biblioteca | Instituições, vínculos e seleção do contexto |
| usuario | Conta global, autenticação e gestão de usuários |
| catalogo e acervo | Obras, edições, registros e exemplares |
| reserva e emprestimo | Reserva, atendimento, empréstimo, renovação e devolução |
| notificacao | Mensagens e lembretes |
| preferencia e integracao | Personalização e referências externas |
| suporte | Contato com a equipe por e-mail |
| observabilidade | Diário técnico e indicadores HTTP |
| engajamento | Coleta, agregação e consulta de uso |
| compartilhado e configuracao | Contratos transversais e configuração |

Dentro de cada funcionalidade, a organização segue a responsabilidade:

| Camada | Função |
| --- | --- |
| web | Receber HTTP, validar o contrato de entrada e produzir a resposta |
| aplicacao | Coordenar casos de uso, transações e autorização |
| dominio | Expressar entidades e regras de negócio |
| persistencia | Consultar e gravar dados |
| configuracao / infraestrutura | Adaptar recursos técnicos quando necessário |

Não crie camadas vazias. Controllers não concentram regras de negócio;
repositórios não decidem permissões. Compartilhe código quando houver
consumidores reais, evitando dependências de negócio em `compartilhado`.

## Identidade e isolamento

A conta pertence ao portal. O vínculo determina o perfil e o estado de acesso
na biblioteca. Uma conta pode ter permissões diferentes em instituições distintas.
O servidor resolve a biblioteca da sessão e aplica esse contexto às consultas
e aos comandos. Administração global exige autorização própria.

Login não cria vínculo automaticamente. A entrada na biblioteca cria ou recupera
o vínculo; voltar ao portal mantém o login. Suspender um vínculo bloqueia a
circulação local e preserva a conta global.

## Persistência e consistência

Casos de uso que alteram disponibilidade, reservas ou empréstimos usam
transações e os controles de concorrência necessários. Aprovar uma reserva
não equivale a registrar o empréstimo. Consultas grandes devem aplicar
filtros e paginação no banco, sem carregar tudo para depois recortar em Java.

A solicitação de criação é separada de Biblioteca. SolicitacaoCriacaoBiblioteca
representa a fila pendente; DadosBibliotecaSolicitada e HorarioBibliotecaSolicitada
validam a apresentação e os horários. O repositório não publica a biblioteca
nem concede permissões; essas ações pertencem a casos de uso específicos.

PostgreSQL atende o ambiente operacional; H2 é usado em testes.
Migrations Flyway mantêm a evolução do schema. Detalhes em
[banco e deploy](banco-e-deploy.md).

Para mudar uma regra, comece pelo serviço da funcionalidade, confira seus
consumidores e acrescente um teste do comportamento esperado.
