# Contexto atual do projeto

> Checkpoint de 23 de outubro de 2026. Antes de agir, confirme branch,
> worktree, migrations, PRs e ambiente remoto. Este documento registra o ponto
> de parada e não substitui essas verificações.

## Visão rápida

- A branch ativa é `feature/evolucao-acervo`. As mudanças funcionais e de CI
  estavam commitadas até `821b071` antes da atualização deste documento.
- A branch foi criada a partir do incremento da Open Library e descende
  diretamente de `develop`. Com a preparação da versão, fica onze commits à frente de
  `develop` e está preparada para publicação e PR.
- `develop` e `origin/develop` permanecem no commit `4be64a6`, com as migrations
  V1–V9. A V10 está commitada somente na linha de evolução do acervo.
- Os PRs #28, #29 e #30 introduziram o novo catálogo, a circulação vinculada ao
  acervo e o cadastro manual adaptado.
- O PR #31 reorganizou o backend por módulos e responsabilidades sem alterar o
  schema.
- `origin/main` permanece com as migrations V1–V6. A branch `main` local está
  atrás de `origin/main` e não deve ser usada sem sincronização.
- O estado de produção não foi consultado neste checkpoint. Não presumir que um
  merge em `main` ou um deploy já ocorreu.
- A antiga `feature/integracao-open-library` permanece no commit `7fab245` e é
  ancestral da branch ativa. Não há mudanças exclusivas nela que faltem na
  `feature/evolucao-acervo`.
- Os commits mais recentes são `6ea4c53`, com correções de circulação, e
  `6d0fe92`, com disponibilidade física, compartilhamento, descrições e
  paginação do acervo. O commit `821b071` preparou o CI para executar os testes
  JavaScript e validar a V10 como versão esperada do Flyway.

## Estado dos planos principais

### Whitelabel e multibiblioteca

#### Já concluído

- Biblioteca possui identidade própria, slug, tema, imagens e preferências.
- Usuário é global; perfil, estado e acesso institucional pertencem a
  `VinculoUsuarioBiblioteca`.
- Login local e Google exigem vínculo ativo com a biblioteca configurada.
- Acervo, exemplares, empréstimos, reservas e preferências carregam a
  biblioteca correta.
- Repositórios, serviços e constraints compostas impedem relações entre dados
  de bibliotecas diferentes.
- O tema whitelabel usa variáveis semânticas e continua aplicado ao repositório,
  inclusive no modal expansível.

#### Ainda falta

- A biblioteca ativa continua resolvida pelo slug padrão
  `BIBLIOTECA_SLUG_PADRAO`.
- Falta selecionar e validar a instituição por sessão, domínio ou requisição.
- Falta a experiência para usuários vinculados a mais de uma biblioteca.
- Perfis e autoridades do Spring Security precisarão acompanhar a biblioteca
  selecionada, e não somente a instituição padrão usada durante o login.

#### Limite atual

Uma segunda biblioteca real não deve ser ativada enquanto o contexto ainda for
global. A estrutura de dados está isolada, mas duas instituições simultâneas
dependem da resolução institucional por requisição.

### Obras, edições, registros e exemplares

#### Já concluído

- A V7 introduziu a hierarquia:
  `ObraBibliografica` → `Edicao` → `RegistroAcervo` → `Exemplar`.
- Obra bibliográfica e edição podem ser compartilhadas entre bibliotecas.
- Registro de acervo, CDU, tombo, condição, localização e disponibilidade são
  institucionais.
- ISBN é opcional, normalizado e pertence à edição. CDU também é opcional e
  pertence ao registro da biblioteca.
- A V8 vinculou empréstimos ao exemplar e reservas ao registro de acervo,
  preservando `obra_id` como compatibilidade temporária.
- A V9 levou as categorias para o catálogo compartilhado e preservou os dados
  anteriores por backfill.
- O cadastro manual do repositório cria ou reutiliza obra e edição e gera o
  registro institucional e o primeiro exemplar de forma transacional.
- Conflitos de tombo, vínculos incompatíveis e reutilização da mesma edição na
  mesma biblioteca são recusados.
- Edição e exclusão do item institucional não removem indevidamente o catálogo
  compartilhado.
- O backend foi organizado nos módulos `catalogo`, `acervo`, `biblioteca`,
  `emprestimo`, `reserva`, `usuario`, `preferencia` e `notificacao`.

#### Compatibilidade ainda existente

- `Obra`, `ObraService` e `SincronizadorAcervoLegado` mantêm as telas atuais
  funcionando enquanto o novo modelo assume o fluxo principal.
- O cadastro manual ainda parte do contrato legado e sincroniza o catálogo e o
  acervo novos na mesma transação.
- O primeiro exemplar ainda é usado implicitamente em alguns fluxos visuais.

#### Ainda falta

- Evoluir o agrupamento visual para reunir uma obra e suas diferentes edições;
  a tela atual já diferencia edição e volume, mas ainda apresenta registros
  como itens independentes.
- Adaptar `emprestimos.html` para seleção explícita de `exemplarId`.
- Revisar reservas, perfil e limites quando múltiplas cópias estiverem visíveis.
- Criar a ação administrativa que transforma uma reserva aprovada em
  atendimento ou empréstimo. O domínio possui o estado `ATENDIDA`, mas o fluxo
  ainda não está exposto pela aplicação.
- Inverter gradualmente o fluxo para o modelo novo ser a fonte principal e
  remover a compatibilidade somente depois de todas as telas migrarem.
- Tratar volume como entidade própria apenas quando houver necessidade real de
  representar tomos; `volumeLegado` continua transitório.

### Catálogo externo — Open Library

#### Implementado na branch ativa

- Foi criada uma porta de aplicação independente do provedor externo.
- O adaptador Open Library usa Search API, Works API e Editions API. A prévia
  usa URLs construídas com identificadores controlados e a importação baixa a
  capa por um cliente dedicado antes de armazená-la localmente.
- Existem endpoints administrativos para pesquisar obras, consultar detalhes e
  listar edições.
- O backend aceita somente termos, paginação e identificadores dentro de
  limites definidos; o usuário não controla host ou URL de destino.
- Timeouts, limitação conservadora de frequência, falhas 404, 429 e
  indisponibilidade externa possuem tratamento controlado.
- O JSON externo é convertido para DTOs locais. Entidades JPA e assuntos livres
  da Open Library não são expostos como contrato da interface.
- Edições em português são priorizadas dentro dos resultados recebidos, mas
  obras e edições estrangeiras não são excluídas.
- Assuntos reconhecidos são sugeridos somente para as categorias locais
  `Romance`, `Histórico`, `Clássico` e `Acadêmico`.
- A consulta é restrita a bibliotecário e administrador e responde com
  `Cache-Control: no-store`.
- A API pública não exige chave. O ambiente de produção deverá informar um
  contato real em `OPEN_LIBRARY_CONTACT_EMAIL` antes do uso regular.
- A V10 cria o cadastro geral `integracoes_externas` e registra a Open Library
  como integração de catálogo ativa.
- A consulta à Open Library respeita dois controles independentes: o cadastro
  ativo no banco e a configuração operacional do ambiente.
- A V10 também cria `referencias_catalogo_externo`, capaz de vincular um
  identificador remoto exatamente a uma obra ou a uma edição local.
- A combinação de provedor, tipo de recurso e identificador externo é única,
  formando a base de idempotência da importação.
- O modal pesquisa uma obra por vez, carrega seus detalhes, apresenta as
  edições e exige a escolha explícita de uma edição.
- A edição escolhida é confirmada novamente no backend e precisa pertencer à
  Work selecionada antes de qualquer gravação.
- O formulário é preenchido para revisão do bibliotecário; a seleção ainda não
  grava dados. A persistência acontece somente no botão final do cadastro.
- A gravação cria ou reutiliza obra e edição, cria registro e exemplar para a
  biblioteca ativa e salva as referências externas na mesma transação.
- Obra e edição já conhecidas pelos identificadores externos são reutilizadas.
  Um segundo vínculo da mesma edição com a mesma biblioteca continua recusado.
- CDU permanece opcional, tombo vazio é gerado automaticamente e o feedback
  informa quando a classificação poderá ser complementada posteriormente.
- Capas importadas aceitam somente Cover ID numérico, resposta JPEG de até 5
  MB e dimensões limitadas. O cliente não segue redirecionamentos e o arquivo é
  removido se a transação local sofrer rollback.
- As edições priorizam número da edição, editora, ano, idioma, formato, páginas
  e ISBN ou Open Library ID. Volume só é inferido quando há marcação explícita.
- Descrições longas podem ser expandidas e recolhidas. A lista de edições
  permite carregar páginas adicionais sem trocar a obra selecionada.

#### Fundação geral para integrações

- `IntegracaoExterna` representa somente identidade, finalidade e ativação do
  provedor. Credenciais, tokens e segredos permanecem fora do banco, em
  variáveis ou mecanismos próprios de secrets.
- Referências específicas continuam no domínio consumidor. O catálogo usa
  `ReferenciaCatalogoExterno`; OAuth não será misturado nessa tabela.
- O código `GOOGLE_OAUTH` foi reservado no domínio para a evolução futura, mas
  a autenticação atual não foi migrada e nenhuma linha Google foi criada pela
  V10.
- Se a gestão de autenticações externas for necessária, deverá ser criada uma
  entidade própria, como `IdentidadeExternaUsuario`, ligada ao cadastro geral
  do provedor. Essa mudança fica postergada para não ampliar o risco da V10.
- Estado dinâmico de saúde, falhas e latência não será gravado a cada chamada
  nessa entidade. Observabilidade, circuit breaker e métricas deverão ser
  tratados por mecanismos operacionais próprios.

#### Validação manual e pendências

- O fluxo foi exercitado manualmente contra a Open Library real no ambiente
  local. Pesquisa, seleção de obra e edição, importação e exibição da capa no
  repositório funcionaram.
- A falha de persistência da capa importada foi corrigida e o salvamento local
  foi confirmado manualmente.
- Depois de uma importação real, conferir diretamente no PostgreSQL a obra, a
  edição, o registro, o exemplar e as duas referências externas.
- Ainda é necessário confirmar que a capa permanece disponível após reiniciar
  a aplicação e validar os cenários de indisponibilidade da API.
- A pesquisa de obras continua paginada em blocos de oito. As edições são
  carregadas em blocos de vinte pelo botão de continuidade.

## Modal do repositório

- As seções expansíveis, rolagem interna, cabeçalho ativo e rodapé fixo continuam
  funcionais.
- No incremento atual, o desktop ganhou largura maior e seções mais compactas.
- A importação usa duas visualizações dentro do mesmo modal, sem sobrepor
  diálogos. No desktop, resultados e seleção ficam lado a lado; no mobile,
  permanecem empilhados.
- Estados de carregamento, vazio, erro, seleção de obra e seleção exclusiva de
  edição foram implementados. Ao carregar a obra, o aviso é ocultado e o foco
  segue para a primeira edição disponível.
- A mudança visual faz parte do incremento da Open Library.

## Acervo público e circulação

- `estante.html` apresenta capa com maior destaque, dados principais, detalhes
  opcionais da edição, quantidade disponível e localização física sem expor o
  tombo dos exemplares.
- A reserva pode ser solicitada pela estante. O usuário que fez a reserva vê
  `Obra reservada`; os demais veem a obra como indisponível.
- `acervo.html` diferencia da mesma forma a reserva pertencente à sessão e
  mantém os demais usuários sem acesso à ação indisponível.
- O compartilhamento usa a API nativa do navegador quando disponível e recorre
  à área de transferência como fallback.
- Descrições do acervo são limitadas a três linhas. Os controles `Mostrar mais`
  e `Mostrar menos` aparecem somente quando existe conteúdo realmente oculto.
- A paginação do acervo agora respeita o limite selecionado, calcula o total de
  páginas, mantém numeração global e reage a busca, filtros e reservas.
- O cancelamento de reserva voltou a selecionar o exemplar reservado correto,
  em vez de procurar somente cópias disponíveis.
- A expiração de reservas está limitada à biblioteca ativa.
- Empréstimos com histórico de renovação continuam protegidos contra exclusão.
  A interface agora apresenta essa restrição antes de abrir uma ação inválida.

## Arquitetura e qualidade

- Pacotes seguem módulos de negócio com `aplicacao`, `dominio`, `persistencia`,
  `web` e infraestrutura somente quando necessária.
- DTOs são separados por contexto e não reutilizam o JSON do provedor.
- Testes arquiteturais controlam dependências e pacotes permitidos.
- Não foi encontrada classe legada abandonada que possa ser removida agora; a
  camada de compatibilidade ainda é usada pelo cadastro e pelas telas atuais.

## Verificações do incremento atual

- Compilação Java concluída.
- Suíte Java: 220 testes, nenhuma falha ou erro e 1 teste PostgreSQL ignorado por
  depender do ambiente de integração.
- Suíte JavaScript: 51 testes aprovados.
- O workflow de PR para `develop` configura Node.js 24, executa a suíte
  JavaScript e depois valida a aplicação com PostgreSQL 16.
- O deploy espera agora o Flyway V10, preservando o gatilho de backup quando o
  banco remoto ainda estiver em uma versão anterior.
- A versão `0.2.0` está preparada no Maven, no changelog da aplicação e na
  identificação padrão enviada à Open Library. A tag e a GitHub Release ainda
  não foram criadas.
- Migrations V1–V10 validadas nos testes H2.
- Testes de arquitetura e de segurança passaram.
- Busca, detalhes, confirmação da edição, mapeamento de categorias,
  indisponibilidade, persistência e reutilização de referências da Open Library
  possuem cobertura automatizada.
- Os warnings de nulidade, APIs depreciadas do Jackson e caminho comum do
  controller externo foram corrigidos.
- O teste `ApiAcervoFluxoCompletoTest` comprova `201 Created`, persistência real
  no H2 e consulta posterior com `200 OK` usando controller, serviços e JPA.
- A auditoria restringiu os endpoints externos a HTTPS, desativou
  redirecionamentos automáticos no cliente JSON e fixou o Tomcat em 11.0.27.
- O botão principal do formulário agora possui identidade exclusiva; a edição
  volta a exibir `Salvar alterações` e não confunde o botão da importação.

O CI com PostgreSQL 16 continua obrigatório antes de integrar ou promover este
incremento. O teste local ignorado não substitui essa validação.

## Bloqueios e dificuldades atuais

Não existe bloqueio técnico imediato para continuar o desenvolvimento local.
Existem quatro gates de arquitetura:

1. **Segunda biblioteca real:** depende do contexto institucional por sessão,
   domínio ou requisição.
2. **Importação externa:** a implementação e o teste manual local estão
   aprovados, mas os registros ainda precisam ser inspecionados no PostgreSQL
   antes de qualquer publicação.
3. **Múltiplos exemplares na circulação:** depende da seleção explícita do
   exemplar no frontend.
4. **Atendimento de reserva:** uma reserva aprovada ainda não possui comando
   administrativo para virar empréstimo ou ser marcada como atendida.

Também permanecem riscos operacionais:

- `origin/main` está em V6, `develop` em V9 e a branch ativa contém a V10; uma
  release futura precisa testar V7–V10 sobre uma cópia representativa do banco
  remoto.
- Backup pré-Flyway, expiração e recuperação continuam obrigatórios antes do
  deploy das migrations pendentes.
- A limitação da Open Library é local a uma instância da aplicação. Se houver
  múltiplas instâncias ou alto volume, será necessário coordenar limite e cache.
- Metadados do catálogo são compartilhados. Permissão para editar obra ou
  edição não deve ser confundida com permissão para gerir exemplares locais.

## Ponto exato de parada

O backend de consulta e importação da Open Library, a V10, o modal, os ajustes
de circulação e a evolução das telas públicas estão consolidados em
`feature/evolucao-acervo`. A worktree estava limpa no commit `6d0fe92` antes
deste checkpoint, e a preparação do CI foi registrada em `821b071`.

O fluxo manual e os testes automatizados estão aprovados. O próximo ponto é
validar novamente as telas no ambiente local, auditar os registros produzidos
no PostgreSQL e acompanhar o CI e a revisão da PR antes de qualquer merge.

Não fazer push, PR, merge, release ou deploy sem nova autorização explícita.

## Próximos passos priorizados

1. Validar localmente paginação, expansão de descrições, compartilhamento,
   disponibilidade e estados de reserva nas telas `acervo.html` e
   `estante.html`.
2. Auditar no banco a organização de obra, edição, registro, exemplar e
   referências externas; repetir a importação para confirmar a idempotência.
3. Confirmar a permanência da capa depois de reiniciar a aplicação.
4. Observar quantidade, ordem, latência e falhas das chamadas reais à Open
   Library, sem remover os limites atuais.
5. Concluir a revisão da V10 em PostgreSQL 16 e no diff completo.
6. Implementar o atendimento da reserva aprovada e adaptar empréstimos para
   escolha explícita do exemplar.
7. Evoluir o agrupamento visual de obras e edições no acervo.
8. Implementar o contexto institucional dinâmico antes da segunda biblioteca.
9. Executar CI PostgreSQL 16 e revisão manual antes de qualquer promoção para
   `main`.

## Limites de operação

- Não criar ou trocar branch sem autorização antecipada.
- Não fazer commit, push, PR, merge, release ou deploy sem autorização explícita.
- Não editar migrations já aplicadas em ambiente compartilhado.
- Não liberar uma segunda biblioteca enquanto o contexto depender do slug
  padrão.
- Não remover campos ou classes de compatibilidade antes de todos os fluxos
  consumidores migrarem.
- Não promover migrations sem backup, plano de recuperação e validação em
  PostgreSQL.
