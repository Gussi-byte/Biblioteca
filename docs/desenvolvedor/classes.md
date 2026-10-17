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
| `FachadaUsuarioAutenticado` | Localiza a conta da sessão atual |
| `ServicoDetalhesUsuario` | Adapta login local ao Spring Security |
| `ServicoUsuarioOidcGoogle` | Adapta a identidade Google ao usuário local |

## Acervo

| Classe | Papel |
| --- | --- |
| `Obra` | Registro atual do catálogo e vínculo com a biblioteca |
| `Autor` e `Categoria` | Classificação bibliográfica atual |
| `AcervoService` | Consultas públicas do catálogo |
| `ObraService` | Cadastro, alteração, exclusão e upload de capa |
| `ObraRepository` | Consultas de obra, incluindo filtros por biblioteca |
| `AcervoRestController` | API pública de consulta |
| `ObraRestController` | Operações administrativas de obra |

`Obra` ainda reúne informações que futuramente pertencerão a edição e exemplar.
Essa separação deve acontecer em migrations próprias, sem quebrar o registro
legado de uma vez.

## Circulação

| Classe | Papel |
| --- | --- |
| `EmprestimoService` | Cria empréstimos e consulta disponibilidade |
| `RenovacaoService` | Solicita e decide renovações |
| `ReservaService` | Cria, aprova, cancela e expira reservas |
| `TarefaExpiracaoReserva` | Executa a expiração automática |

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

- Entrada ou resposta da API: `dto` do domínio.
- Regra de um caso de uso: `service` ou `servico` do domínio.
- Regra própria de uma entidade: classe de `model` ou `modelo`.
- Consulta ao banco: `repository` ou `repositorio`.
- Tratamento comum a vários domínios: `compartilhado`, somente quando houver uso
  real em mais de um lugar.

Não crie uma classe genérica de utilidades para esconder regras de negócio.
