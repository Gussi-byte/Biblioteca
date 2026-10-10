# Catálogo de classes da Biblioteca Municipal

> Consulta direta das responsabilidades e localizações dos tipos Java.

## Propósito

Permitir que uma classe, interface, record ou enum seja encontrada rapidamente,
com sua responsabilidade, camada e arquivo de origem. A visão estrutural do
sistema permanece na [documentação de arquitetura](arquitetura.md).

## Como consultar

Use a busca do editor pelo nome do tipo. As tabelas estão agrupadas pelo pacote
principal e apresentam:

| Coluna | Conteúdo |
| --- | --- |
| Tipo | Nome da classe, interface, record ou enum |
| Subpacote | Camada em que o tipo está organizado |
| Categoria | Construção Java usada pelo tipo |
| Responsabilidade | Resumo extraído do JavaDoc |
| Fonte | Link direto para o arquivo Java |

O catálogo atual contém **98 tipos Java**. O JavaDoc de cada tipo é a fonte
oficial de sua descrição.

## Classes por pacote

A leitura segue a hierarquia **pacote principal → subpacotes → classes**.

### `com.library.demo.acervo`

Gerencia o acervo bibliográfico, incluindo obras, autores, categorias, disponibilidade, consultas públicas e upload de capas.

#### Classes

| Tipo | Subpacote | Categoria | Responsabilidade | Fonte |
| --- | --- | --- | --- | --- |
| AcervoRestController | controller | class | Expõe a consulta pública do acervo em um formato estável para as telas. A montagem dos DTOs permanece no serviço para que o controller cuide apenas do contrato HTTP. | [abrir](../src/main/java/com/library/demo/acervo/controller/AcervoRestController.java) |
| ObraRestController | controller | class | Controller REST para exposição dos dados das obras. Fornece endpoints para consumo externo, com mapeamento manual para controle do JSON. | [abrir](../src/main/java/com/library/demo/acervo/controller/ObraRestController.java) |
| RepositorioController | controller | class | Controller responsável pela interface web do repositório. Gerencia a exibição da lista de obras e o processamento dos formulários de cadastro. | [abrir](../src/main/java/com/library/demo/acervo/controller/RepositorioController.java) |
| ObraAcervoDTO | dto | class | Representação de leitura de uma obra enviada pela API do acervo. Autores e categorias são reduzidos a nomes para não expor o grafo JPA. | [abrir](../src/main/java/com/library/demo/acervo/dto/ObraAcervoDTO.java) |
| Autor | model | class | Autor reutilizável entre obras. O relacionamento inverso permite navegar pelo catálogo sem duplicar o cadastro do mesmo nome. | [abrir](../src/main/java/com/library/demo/acervo/model/Autor.java) |
| Categoria | model | class | Categoria de classificação compartilhada por várias obras do acervo. | [abrir](../src/main/java/com/library/demo/acervo/model/Categoria.java) |
| Obra | model | class | Entidade central do acervo. Reúne os metadados bibliográficos, a capa e os relacionamentos com autores e categorias; seu status controla se pode ser reservada ou emprestada. | [abrir](../src/main/java/com/library/demo/acervo/model/Obra.java) |
| StatusObra | model | enum | Estados de disponibilidade usados pelas regras de reserva e empréstimo. | [abrir](../src/main/java/com/library/demo/acervo/model/StatusObra.java) |
| TipoObra | model | enum | Tipos de material aceitos no catálogo da biblioteca. | [abrir](../src/main/java/com/library/demo/acervo/model/TipoObra.java) |
| AutorRepository | repository | interface | Acesso a autores, incluindo a busca usada para evitar nomes duplicados. | [abrir](../src/main/java/com/library/demo/acervo/repository/AutorRepository.java) |
| CategoriaRepository | repository | interface | Acesso a categorias e resolução por nome sem diferenciar caixa. | [abrir](../src/main/java/com/library/demo/acervo/repository/CategoriaRepository.java) |
| ObraRepository | repository | interface | Persistência das obras. Além do CRUD, oferece leitura com lock para serializar operações concorrentes que alteram a disponibilidade. | [abrir](../src/main/java/com/library/demo/acervo/repository/ObraRepository.java) |
| AcervoService | service | class | Serviço de consulta do catálogo. Carrega entidades e as converte para o DTO enxuto consumido pelas páginas públicas. | [abrir](../src/main/java/com/library/demo/acervo/service/AcervoService.java) |
| ObraService | service | class | Coordena o cadastro administrativo de obras, seus relacionamentos e capas. Também sincroniza arquivos com o resultado da transação: capas novas são removidas em rollback e capas substituídas somente depois do commit. | [abrir](../src/main/java/com/library/demo/acervo/service/ObraService.java) |

### `com.library.demo.configuracao`

Reúne configurações técnicas do Spring, segurança, agendamento, relógio da aplicação, recursos web e armazenamento local de arquivos.

#### Classes

| Tipo | Subpacote | Categoria | Responsabilidade | Fonte |
| --- | --- | --- | --- | --- |
| ConfiguracaoAgendamento | raiz | class | Habilita a execução das tarefas periódicas de reservas e notificações. | [abrir](../src/main/java/com/library/demo/configuracao/ConfiguracaoAgendamento.java) |
| ConfiguracaoSeguranca | raiz | class | Define autenticação local e Google, autorização por perfil, login/logout e os endpoints públicos. Esta é a política de segurança HTTP da aplicação. | [abrir](../src/main/java/com/library/demo/configuracao/ConfiguracaoSeguranca.java) |
| ConfiguracaoSenha | raiz | class | Centraliza o codificador de senhas usado no cadastro e na autenticação. | [abrir](../src/main/java/com/library/demo/configuracao/ConfiguracaoSenha.java) |
| ConfiguracaoTempo | raiz | class | Fornece um relógio único, permitindo testar regras dependentes de data. | [abrir](../src/main/java/com/library/demo/configuracao/ConfiguracaoTempo.java) |
| ConfiguracaoWeb | raiz | class | Publica capas e imagens da marca em {@code /uploads/**} e mantém os arquivos empacotados como fallback. | [abrir](../src/main/java/com/library/demo/configuracao/ConfiguracaoWeb.java) |
| PropriedadesUpload | raiz | class | Configuração tipada do diretório externo de capas e imagens da marca. | [abrir](../src/main/java/com/library/demo/configuracao/PropriedadesUpload.java) |

### `com.library.demo.emprestimo`

Implementa o ciclo de empréstimos e solicitações de renovação, com regras de prazo, devolução, autorização e integração com reservas e notificações.

#### Classes

| Tipo | Subpacote | Categoria | Responsabilidade | Fonte |
| --- | --- | --- | --- | --- |
| EmprestimoRestController | controller | class | API de empréstimos. Separa as operações do leitor autenticado das ações de gestão protegidas por perfil no caminho administrativo. | [abrir](../src/main/java/com/library/demo/emprestimo/controller/EmprestimoRestController.java) |
| RenovacaoRestController | controller | class | API do fluxo de renovação: o leitor solicita e acompanha seus pedidos, enquanto a equipe da biblioteca aprova ou rejeita os pendentes. | [abrir](../src/main/java/com/library/demo/emprestimo/controller/RenovacaoRestController.java) |
| DecisaoRenovacaoDTO | dto | record | Dados informados pela equipe ao aprovar ou rejeitar uma renovação. | [abrir](../src/main/java/com/library/demo/emprestimo/dto/DecisaoRenovacaoDTO.java) |
| EmprestimoPerfilDTO | dto | record | Dados necessários para a área pessoal do leitor, incluindo o prazo calculado para orientar a interface sem expor a entidade completa. | [abrir](../src/main/java/com/library/demo/emprestimo/dto/EmprestimoPerfilDTO.java) |
| NovoEmprestimoDTO | dto | class | Entrada usada pela equipe para registrar um empréstimo e seu prazo. | [abrir](../src/main/java/com/library/demo/emprestimo/dto/NovoEmprestimoDTO.java) |
| SolicitacaoRenovacaoDTO | dto | record | Visão completa de um pedido de renovação para leitor e administração. | [abrir](../src/main/java/com/library/demo/emprestimo/dto/SolicitacaoRenovacaoDTO.java) |
| Emprestimo | model | class | Registra a circulação de uma obra entre a retirada e a devolução. Mantém as datas operacionais e o controle de envio do lembrete de prazo. | [abrir](../src/main/java/com/library/demo/emprestimo/model/Emprestimo.java) |
| SolicitacaoRenovacao | model | class | Pedido auditável de extensão do prazo de um empréstimo. Os métodos de domínio restringem a decisão ao estado pendente e registram quando ocorreu. | [abrir](../src/main/java/com/library/demo/emprestimo/model/SolicitacaoRenovacao.java) |
| StatusEmprestimo | model | enum | Ciclo de vida básico de um empréstimo. | [abrir](../src/main/java/com/library/demo/emprestimo/model/StatusEmprestimo.java) |
| StatusSolicitacaoRenovacao | model | enum | Estados possíveis durante a análise de uma renovação. | [abrir](../src/main/java/com/library/demo/emprestimo/model/StatusSolicitacaoRenovacao.java) |
| EmprestimoRepository | repository | interface | Consultas de empréstimos para gestão, perfil e lembretes. As operações de mudança de estado usam lock pessimista para evitar decisões concorrentes. | [abrir](../src/main/java/com/library/demo/emprestimo/repository/EmprestimoRepository.java) |
| SolicitacaoRenovacaoRepository | repository | interface | Persistência e filas de análise dos pedidos de renovação. | [abrir](../src/main/java/com/library/demo/emprestimo/repository/SolicitacaoRenovacaoRepository.java) |
| EmprestimoService | service | class | Orquestra retirada, devolução, exclusão e consultas de empréstimos. Mantém o status da obra consistente e dispara as notificações relacionadas ao fluxo. | [abrir](../src/main/java/com/library/demo/emprestimo/service/EmprestimoService.java) |
| RenovacaoService | service | class | Aplica as regras de solicitação e decisão de renovação. Locks e validações impedem pedido duplicado, prazo vencido ou renovação quando há reserva ativa. | [abrir](../src/main/java/com/library/demo/emprestimo/service/RenovacaoService.java) |

### `com.library.demo.notificacao`

Produz, consulta e agenda notificações relacionadas a empréstimos, renovações e reservas dos usuários.

#### Classes

| Tipo | Subpacote | Categoria | Responsabilidade | Fonte |
| --- | --- | --- | --- | --- |
| PropriedadesNotificacao | configuracao | class | Define com quanta antecedência os lembretes automáticos são enviados. | [abrir](../src/main/java/com/library/demo/notificacao/configuracao/PropriedadesNotificacao.java) |
| ControladorRestNotificacao | controlador | class | API da central de notificações do usuário autenticado. Todas as alterações são filtradas pelo dono para impedir leitura ou exclusão de registros alheios. | [abrir](../src/main/java/com/library/demo/notificacao/controlador/ControladorRestNotificacao.java) |
| NotificacaoRespostaDTO | dto | record | Contrato de saída exibido pelo sino e pelo painel de notificações. | [abrir](../src/main/java/com/library/demo/notificacao/dto/NotificacaoRespostaDTO.java) |
| Notificacao | modelo | class | Mensagem persistida para um usuário. O construtor por etapas garante os campos obrigatórios e `marcarComoLida` torna a leitura idempotente. | [abrir](../src/main/java/com/library/demo/notificacao/modelo/Notificacao.java) |
| TipoNotificacao | modelo | enum | Eventos de negócio apresentados na central de notificações. | [abrir](../src/main/java/com/library/demo/notificacao/modelo/TipoNotificacao.java) |
| RepositorioNotificacao | repositorio | interface | Consultas da caixa de notificações sempre segmentadas por usuário. | [abrir](../src/main/java/com/library/demo/notificacao/repositorio/RepositorioNotificacao.java) |
| TarefaLembreteNotificacao | agendamento | class | Dispara periodicamente a busca de reservas e empréstimos próximos do prazo. | [abrir](../src/main/java/com/library/demo/notificacao/agendamento/TarefaLembreteNotificacao.java) |
| ServicoLembreteNotificacao | servico | class | Seleciona itens dentro das janelas configuradas e envia cada lembrete uma única vez, registrando o instante do aviso na própria entidade. | [abrir](../src/main/java/com/library/demo/notificacao/servico/ServicoLembreteNotificacao.java) |
| ServicoNotificacao | servico | class | Constrói as mensagens originadas pelos eventos de reserva, empréstimo e renovação e oferece as operações da caixa pessoal de notificações. | [abrir](../src/main/java/com/library/demo/notificacao/servico/ServicoNotificacao.java) |

### `com.library.demo.preferencia`

Mantém o tema, a galeria persistida e as imagens aplicadas pela interface whitelabel.

#### Classes

| Tipo | Subpacote | Categoria | Responsabilidade | Fonte |
| --- | --- | --- | --- | --- |
| ConfiguracaoVisualRestController | controller | class | Expõe a consulta pública do tema ativo e a atualização administrativa da configuração visual global da biblioteca. | [abrir](../src/main/java/com/library/demo/preferencia/controller/ConfiguracaoVisualRestController.java) |
| IdentidadeVisualRestController | controller | class | Consulta a galeria e salva tema e imagens em uma única transação administrativa. | [abrir](../src/main/java/com/library/demo/preferencia/controller/IdentidadeVisualRestController.java) |
| AtualizacaoIdentidadeVisualDTO | dto | record | Transporta o tema, a galeria e as atribuições enviadas pelo editor visual. | [abrir](../src/main/java/com/library/demo/preferencia/dto/AtualizacaoIdentidadeVisualDTO.java) |
| AtualizacaoImagemMarcaDTO | dto | record | Transporta os dados editáveis de uma imagem da galeria. | [abrir](../src/main/java/com/library/demo/preferencia/dto/AtualizacaoImagemMarcaDTO.java) |
| AtualizacaoTemaDTO | dto | record | Recebe o código do tema escolhido pelo administrador. | [abrir](../src/main/java/com/library/demo/preferencia/dto/AtualizacaoTemaDTO.java) |
| ConfiguracaoVisualRespostaDTO | dto | record | Representa o tema visual ativo e os dados da última alteração realizada. | [abrir](../src/main/java/com/library/demo/preferencia/dto/ConfiguracaoVisualRespostaDTO.java) |
| IdentidadeVisualRespostaDTO | dto | record | Reúne a galeria persistida e as imagens resolvidas por área. | [abrir](../src/main/java/com/library/demo/preferencia/dto/IdentidadeVisualRespostaDTO.java) |
| ImagemAplicadaRespostaDTO | dto | record | Representa a imagem já resolvida para uma área específica. | [abrir](../src/main/java/com/library/demo/preferencia/dto/ImagemAplicadaRespostaDTO.java) |
| ImagemMarcaRespostaDTO | dto | record | Expõe uma imagem da galeria com seus metadados e tamanhos. | [abrir](../src/main/java/com/library/demo/preferencia/dto/ImagemMarcaRespostaDTO.java) |
| ConfiguracaoVisual | model | class | Configuração visual única compartilhada por toda a biblioteca. | [abrir](../src/main/java/com/library/demo/preferencia/model/ConfiguracaoVisual.java) |
| DestinoImagemMarca | model | enum | Define as áreas que aceitam uma imagem da identidade visual. | [abrir](../src/main/java/com/library/demo/preferencia/model/DestinoImagemMarca.java) |
| ImagemMarca | model | class | Mantém uma imagem da galeria e seus destinos ativos. | [abrir](../src/main/java/com/library/demo/preferencia/model/ImagemMarca.java) |
| TemaBiblioteca | model | enum | Paletas visuais suportadas pela interface da biblioteca. | [abrir](../src/main/java/com/library/demo/preferencia/model/TemaBiblioteca.java) |
| ConfiguracaoVisualRepository | repository | interface | Persiste a configuração visual global usada pelas páginas do sistema. | [abrir](../src/main/java/com/library/demo/preferencia/repository/ConfiguracaoVisualRepository.java) |
| ImagemMarcaRepository | repository | interface | Persiste as imagens disponíveis na identidade visual. | [abrir](../src/main/java/com/library/demo/preferencia/repository/ImagemMarcaRepository.java) |
| ConfiguracaoVisualService | service | class | Consulta e atualiza o tema global, validando o código informado e registrando o administrador responsável pela mudança. | [abrir](../src/main/java/com/library/demo/preferencia/service/ConfiguracaoVisualService.java) |
| IdentidadeVisualService | service | class | Persiste a galeria e resolve a imagem aplicada em cada área. | [abrir](../src/main/java/com/library/demo/preferencia/service/IdentidadeVisualService.java) |

### `com.library.demo`

Ponto de entrada da aplicação Biblioteca Municipal e raiz dos módulos de domínio, infraestrutura e recursos compartilhados.

#### Classes

| Tipo | Subpacote | Categoria | Responsabilidade | Fonte |
| --- | --- | --- | --- | --- |
| AplicacaoBiblioteca | raiz | class | Ponto de entrada da aplicação e raiz da configuração automática do Spring. | [abrir](../src/main/java/com/library/demo/AplicacaoBiblioteca.java) |

### `com.library.demo.reserva`

Controla criação, análise, atendimento, cancelamento e expiração de reservas, preservando as transições válidas do domínio.

#### Classes

| Tipo | Subpacote | Categoria | Responsabilidade | Fonte |
| --- | --- | --- | --- | --- |
| PropriedadesReserva | configuracao | class | Configuração do prazo concedido após a aprovação de uma reserva. | [abrir](../src/main/java/com/library/demo/reserva/configuracao/PropriedadesReserva.java) |
| ReservaAdminRestController | controller | class | Endpoints administrativos para consultar, criar e decidir reservas em nome dos leitores. | [abrir](../src/main/java/com/library/demo/reserva/controller/ReservaAdminRestController.java) |
| ReservaRestController | controller | class | Endpoints da área do leitor para criar, listar e cancelar as próprias reservas, sempre usando a identidade da sessão autenticada. | [abrir](../src/main/java/com/library/demo/reserva/controller/ReservaRestController.java) |
| NovaReservaAdminDTO | dto | record | Entrada administrativa que identifica explicitamente obra e leitor. | [abrir](../src/main/java/com/library/demo/reserva/dto/NovaReservaAdminDTO.java) |
| NovaReservaDTO | dto | record | Entrada do leitor; o usuário é obtido da sessão e apenas a obra é enviada. | [abrir](../src/main/java/com/library/demo/reserva/dto/NovaReservaDTO.java) |
| ReservaRespostaDTO | dto | record | Projeção de uma reserva para as interfaces, com resumos da obra e do leitor e permissões já derivadas do estado atual. | [abrir](../src/main/java/com/library/demo/reserva/dto/ReservaRespostaDTO.java) |
| ReservaMapper | mapper | class | Converte a entidade de reserva em resposta da API e calcula informações temporais dependentes do relógio da aplicação. | [abrir](../src/main/java/com/library/demo/reserva/mapper/ReservaMapper.java) |
| Reserva | model | class | Agregado que controla o ciclo de vida de uma reserva. As transições ficam concentradas aqui para impedir estados ou datas incompatíveis. | [abrir](../src/main/java/com/library/demo/reserva/model/Reserva.java) |
| StatusReserva | model | enum | Estados da reserva e regras de transição consultadas pelo domínio. | [abrir](../src/main/java/com/library/demo/reserva/model/StatusReserva.java) |
| ReservaObraRepository | repository | interface | Repositório de apoio exclusivo ao fluxo de reserva. O lock pessimista evita que duas requisições concorrentes reservem a mesma obra antes que a alteração de status seja persistida. | [abrir](../src/main/java/com/library/demo/reserva/repository/ReservaObraRepository.java) |
| ReservaRepository | repository | interface | Consultas das filas de reserva, histórico do leitor e reservas que precisam expirar ou receber lembrete. | [abrir](../src/main/java/com/library/demo/reserva/repository/ReservaRepository.java) |
| TarefaExpiracaoReserva | agendamento | class | Mantém o estado das reservas consistente mesmo quando ninguém acessa a tela de perfil ou o painel administrativo. | [abrir](../src/main/java/com/library/demo/reserva/agendamento/TarefaExpiracaoReserva.java) |
| ReservaService | service | class | Coordena o ciclo completo de reservas e sincroniza o status da obra. Os locks do repositório evitam que reserva e empréstimo consumam a mesma obra. | [abrir](../src/main/java/com/library/demo/reserva/service/ReservaService.java) |

### `com.library.demo.compartilhado`

Contém componentes compartilhados entre domínios, como tratamento de erros, dados comuns das páginas e integração transversal com a camada web.

#### Classes

| Tipo | Subpacote | Categoria | Responsabilidade | Fonte |
| --- | --- | --- | --- | --- |
| ManipuladorExcecoesApi | excecao | class | Padroniza exceções de validação, conflito e recurso ausente em respostas JSON com status HTTP coerente para todos os endpoints. | [abrir](../src/main/java/com/library/demo/compartilhado/excecao/ManipuladorExcecoesApi.java) |
| ExcecaoConflitoNegocio | excecao | class | Conflito com o estado atual do recurso; traduzido para HTTP 409. | [abrir](../src/main/java/com/library/demo/compartilhado/excecao/ExcecaoConflitoNegocio.java) |
| ExcecaoRecursoNaoEncontrado | excecao | class | Recurso solicitado não existe; traduzido para HTTP 404. | [abrir](../src/main/java/com/library/demo/compartilhado/excecao/ExcecaoRecursoNaoEncontrado.java) |
| AtributosVisuaisGlobais | web | class | Disponibiliza o tema somente aos controladores que renderizam páginas. | [abrir](../src/main/java/com/library/demo/compartilhado/web/AtributosVisuaisGlobais.java) |
| AtributosGlobaisUsuario | web | class | Disponibiliza o usuário logado para todos os templates renderizados. | [abrir](../src/main/java/com/library/demo/compartilhado/web/AtributosGlobaisUsuario.java) |
| ControladorWeb | web | class | Mapeia as rotas de navegação para seus templates Thymeleaf. | [abrir](../src/main/java/com/library/demo/compartilhado/web/ControladorWeb.java) |

### `com.library.demo.usuario`

Gerencia usuários, perfis, cadastro, autenticação por senha, OpenID Connect com Google e resolução da identidade autenticada.

#### Classes

| Tipo | Subpacote | Categoria | Responsabilidade | Fonte |
| --- | --- | --- | --- | --- |
| GoogleAccountController | controller | class | Inicia os três contextos do OAuth Google — login, cadastro e vínculo — antes de redirecionar para o provedor. | [abrir](../src/main/java/com/library/demo/usuario/controller/GoogleAccountController.java) |
| UsuarioRestController | controller | class | API de cadastro local, consulta e atualização do perfil do usuário autenticado. | [abrir](../src/main/java/com/library/demo/usuario/controller/UsuarioRestController.java) |
| AtualizacaoPerfilDTO | dto | class | Campos editáveis e validações da atualização dos dados pessoais do usuário autenticado. | [abrir](../src/main/java/com/library/demo/usuario/dto/AtualizacaoPerfilDTO.java) |
| CadastroUsuarioDTO | dto | class | Entrada do cadastro local. As anotações rejeitam dados básicos inválidos na borda; as regras complementares continuam no serviço. | [abrir](../src/main/java/com/library/demo/usuario/dto/CadastroUsuarioDTO.java) |
| UsuarioRespostaDTO | dto | class | Dados seguros do perfil, sem senha nem identificadores internos do OAuth. | [abrir](../src/main/java/com/library/demo/usuario/dto/UsuarioRespostaDTO.java) |
| PerfilUsuario | model | enum | Perfis usados pela autorização de rotas e ações administrativas. | [abrir](../src/main/java/com/library/demo/usuario/model/PerfilUsuario.java) |
| RegrasUsuario | model | class | Centraliza limites, validações simples e normalizações dos dados de usuário. Manter essas regras em um único lugar evita divergências entre cadastro local, cadastro pelo Google, validação HTTP e persistência. | [abrir](../src/main/java/com/library/demo/usuario/model/RegrasUsuario.java) |
| Usuario | model | class | Conta local da biblioteca. Pode autenticar por senha, por identidade Google vinculada, ou por ambas, mantendo perfil e estado ativo em um único registro. | [abrir](../src/main/java/com/library/demo/usuario/model/Usuario.java) |
| UsuarioRepository | repository | interface | Busca contas pelas identidades local e Google e verifica unicidade. | [abrir](../src/main/java/com/library/demo/usuario/repository/UsuarioRepository.java) |
| ServicoDetalhesUsuario | seguranca | class | Adapta a conta local ao Spring Security para o login com e-mail e senha. | [abrir](../src/main/java/com/library/demo/usuario/seguranca/ServicoDetalhesUsuario.java) |
| ManipuladorFalhaOAuthGoogle | seguranca | class | Traduz falhas internas do OAuth em parâmetros de tela adequados ao contexto que iniciou a autenticação. | [abrir](../src/main/java/com/library/demo/usuario/seguranca/ManipuladorFalhaOAuthGoogle.java) |
| SessaoOAuthGoogle | seguranca | class | Guarda temporariamente na sessão qual operação iniciou o OAuth. O contexto é consumido no sucesso ou na falha para evitar seu reaproveitamento acidental. | [abrir](../src/main/java/com/library/demo/usuario/seguranca/SessaoOAuthGoogle.java) |
| ManipuladorSucessoOAuthGoogle | seguranca | class | Escolhe o destino final após login/cadastro ou vínculo Google bem-sucedido. | [abrir](../src/main/java/com/library/demo/usuario/seguranca/ManipuladorSucessoOAuthGoogle.java) |
| ServicoUsuarioOidcGoogle | seguranca | class | Converte a identidade OIDC do Google em uma conta local conforme o contexto salvo na sessão e devolve ao Spring as permissões dessa conta. | [abrir](../src/main/java/com/library/demo/usuario/seguranca/ServicoUsuarioOidcGoogle.java) |
| FachadaUsuarioAutenticado | seguranca | class | Ponto único para resolver a identidade do Spring Security em uma entidade local, evitando repetir essa lógica nos controladores. | [abrir](../src/main/java/com/library/demo/usuario/seguranca/FachadaUsuarioAutenticado.java) |
| FotoPerfilService | service | class | Valida, normaliza e armazena a foto personalizada de cada usuário, preservando a imagem do Google como fallback. | [abrir](../src/main/java/com/library/demo/usuario/service/FotoPerfilService.java) |
| GoogleAccountService | service | class | Implementa login, cadastro e vínculo por Google. Valida a identidade OIDC, preserva a unicidade de e-mail/subject e nunca vincula contas implicitamente. | [abrir](../src/main/java/com/library/demo/usuario/service/GoogleAccountService.java) |
| UsuarioService | service | class | Cadastra e atualiza contas locais, validando, normalizando e preservando a unicidade dos dados pessoais. | [abrir](../src/main/java/com/library/demo/usuario/service/UsuarioService.java) |

## Manutenção

- Atualize a responsabilidade no JavaDoc da própria classe
- Adicione novos tipos à seção do pacote correspondente
- Remova entradas quando classes forem excluídas ou renomeadas
- Confirme que o link da coluna `Fonte` continua válido

Consulte também a [visão da arquitetura](arquitetura.md).
