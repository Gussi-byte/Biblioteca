# Classes e responsabilidades

Este documento não lista todas as classes. Ele aponta os tipos que ajudam a
entender cada fluxo. Para detalhes de implementação, abra a classe e seus testes.

## Biblioteca e usuários

| Classe | Papel |
| --- | --- |
| `Biblioteca` | Identidade e estado de uma instituição |
| `VinculoUsuarioBiblioteca` | Perfil e participação de um usuário na instituição |
| `ServicoBibliotecaAtual` | Resolve o contexto institucional usado pelo caso de uso |
| `ServicoVinculoBiblioteca` | Cria e valida o vínculo com a biblioteca ativa |
| `Usuario` | Conta global usada na autenticação |
| `GestaoUsuarioService` | Coordena status, perfil, histórico e ações administrativas |
| `FachadaUsuarioAutenticado` | Localiza a conta da sessão atual |
| `ServicoDetalhesUsuario` | Adapta login local ao Spring Security |
| `ServicoUsuarioOidcGoogle` | Adapta a identidade Google ao usuário local |

## Acervo

| Classe | Papel |
| --- | --- |
| `Obra` | Registro institucional legado usado pelas telas atuais |
| `ObraBibliografica` | Identidade bibliográfica compartilhável entre bibliotecas |
| `Edicao` | Publicação compartilhável, com ISBN e metadados editoriais |
| `RegistroAcervo` | Vínculo de uma edição com a biblioteca e seus dados locais |
| `Exemplar` | Cópia física identificada por tombo, condição e biblioteca |
| `Autor` e `Categoria` | Classificação bibliográfica atual |
| `CadastroCatalogoService` | Cria obras bibliográficas no catálogo compartilhado |
| `ConsultaCatalogoService` | Pesquisa obras e edições sem expor entidades JPA |
| `ConsultaAcervoService` | Consultas públicas do acervo da biblioteca ativa |
| `CadastroAcervoService` | Cria edições e vínculos institucionais |
| `GestaoExemplarService` | Cadastra e valida cópias físicas |
| `GestaoRegistroService` | Consulta, publica e inativa registros institucionais |
| `ObraService` | Mantém o cadastro legado enquanto as telas são migradas |
| `SincronizadorAcervoLegado` | Sincroniza temporariamente `Obra` com catálogo e acervo |
| `ArmazenamentoCapaService` | Valida, grava e remove capas de forma transacional |
| `CirculacaoAcervoService` | Resolve e bloqueia registro e exemplar da biblioteca durante a circulação |
| `ObraRepository` | Consultas de obra, incluindo filtros por biblioteca |
| `AcervoRestController` | API pública de consulta |
| `ObraRestController` | Operações administrativas de obra |
| `AcervoAdministrativoRestController` | API backend do novo cadastro de acervo |

`Obra` e o sincronizador legado permanecem enquanto telas ou contratos ainda
dependem do modelo anterior. Remova compatibilidade somente depois de localizar
e migrar todos os consumidores.

## Circulação

| Classe | Papel |
| --- | --- |
| `EmprestimoService` | Vincula obra, registro e exemplar e controla retirada e devolução |
| `RenovacaoService` | Solicita e decide renovações |
| `ReservaService` | Cria, aprova, cancela e expira reservas |
| `TarefaExpiracaoReserva` | Executa a expiração automática |

Esses serviços filtram ações interativas pela biblioteca ativa. Processamentos
agendados podem percorrer instituições, mas cada item deve carregar e preservar
seu vínculo institucional.

## Preferências e notificações

| Classe | Papel |
| --- | --- |
| `ConfiguracaoVisualService` | Tema visual da biblioteca ativa |
| `IdentidadeVisualService` | Marca e imagens da biblioteca ativa |
| `ServicoNotificacao` | Cria e consulta notificações |
| `ServicoLembreteNotificacao` | Produz avisos de prazo |
| `TarefaLembreteNotificacao` | Agenda a geração dos lembretes |

Tema e galeria de marca são isolados pela biblioteca resolvida no servidor. A
seleção por domínio, subdomínio ou sessão ainda precisa ser implementada antes
de ativar o whitelabel para mais de uma instituição.

## Onde colocar código novo

- Controller HTTP: `web/controller`.
- Entrada ou saída de um caso de uso: `aplicacao/dto`, usando `Request` ou
  `Response`.
- Regra de um caso de uso: `aplicacao`, sem criar `servico` ou `casodeuso`
  enquanto a quantidade de classes não exigir essa separação.
- Regra própria de uma entidade: `dominio`.
- Consulta ao banco: `persistencia`.
- Integração externa: `integracao` ou `infraestrutura` do módulo, com contratos
  próprios do fornecedor.
- Tratamento comum a vários domínios: `compartilhado`, somente quando houver uso
  real em mais de um lugar.

Não crie uma classe genérica de utilidades para esconder regras de negócio. Os
módulos ficam diretamente em `com.library.demo`; não crie um pacote
intermediário `modulo`. Um novo subpacote exige responsabilidade estável, e uma
classe extensa só deve ser separada quando mistura regras ou colaboradores
distintos.
