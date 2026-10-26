# Contexto atual do projeto

> Checkpoint de 24 de outubro de 2026. Antes de agir, confirme branch,
> worktree, migrations, PRs e ambiente remoto. Este arquivo registra o ponto de
> parada para continuidade por pessoas e assistentes de IA.

## Visão rápida

- A versão `0.2.0 Experimental` foi integrada em `main` no commit `f4ed90a`.
- `develop` e `origin/develop` estão no commit `e992362`. Antes do novo
  incremento, o conteúdo de `main` e `develop` era equivalente; `main` possui o
  commit adicional de merge da release.
- A branch ativa é `feature/refinamentos-experiencia`, criada diretamente de
  `develop` e publicada em `origin/feature/refinamentos-experiencia`.
- As alterações funcionais da branch terminam no commit local `960c708`. Os
  commits relevantes do ciclo são:
  - `8ed4453`: adiciona acesso às configurações da conta na navegação;
  - `52c513e`: adiciona visualização em lista ou grade no acervo;
  - `c77e506`: registra o primeiro checkpoint dos refinamentos;
  - `960c708`: refina o acervo, fragmenta seus componentes e adiciona o
    carregamento global das páginas.
- Este documento registra o checkpoint posterior a `960c708`.
- Ainda não existe PR da branch de refinamentos para `develop`.
- Os commits novos ainda não foram enviados ao remoto neste checkpoint.
- A branch atual não altera banco, migrations nem contratos do backend.
- A tag Git da versão `0.2.0` ainda não existe no repositório local; o changelog
  e o Maven já identificam a versão como `0.2.0`.

## Estado da worktree

- Após os commits deste checkpoint, deve permanecer somente uma alteração
  local e não commitada em `ApplicationContextTest.java`.
- Essa alteração é o teste temporário
  `leitorNaoDeveRejeitarReservaAdministrativa`, usado como evidência de que um
  leitor recebe `403 Forbidden` ao tentar acessar a rejeição administrativa de
  reservas.
- O teste foi executado isoladamente com resultado:
  `1 teste, 0 falhas, 0 erros, 0 ignorados`.
- O teste temporário não entrou nos commits nem no push da branch atual. Antes
  do próximo PR, decidir explicitamente entre preservá-lo como regressão
  permanente ou removê-lo.

## Separação dos focos

O planejamento passa a usar duas filas. Melhorias secundárias não devem
ocultar nem substituir as dependências das ideias primárias.

### Ideias primárias — arquitetura e domínio

1. Terminar a fundação whitelabel.
2. Concluir o contexto dinâmico da multibiblioteca.
3. Consolidar a organização de obra, edição, registro de acervo e exemplar.
4. Fazer o novo modelo assumir os fluxos de circulação antes de remover a
   compatibilidade legada.
5. Preservar a integração segura e idempotente com catálogos externos.

Esses itens podem exigir backend, banco, regras transacionais e revisão de
segurança. Devem ter escopo, testes e PR próprios quando ultrapassarem a
finalidade da branch de refinamentos.

### Ideias secundárias — experiência e acabamento

1. Melhorias de fluxo e redução de tarefas manuais.
2. Usabilidade, acessibilidade e feedback de interface.
3. Responsividade progressiva para diferentes telas e proporções.
4. Segurança de interação e autenticação, sem armazenar dados sensíveis no
   navegador.
5. Personalização do usuário, modo escuro e preferências locais.
6. Recomendações e descoberta de obras dentro do acervo da biblioteca.

A branch `feature/refinamentos-experiencia` pertence a esta segunda fila. Uma
melhoria secundária que introduza regra crítica de domínio deve ser tratada
como incremento primário antes da implementação.

## Estado das ideias primárias

### Whitelabel e multibiblioteca

#### Concluído

- Biblioteca possui identidade, slug, tema, imagens e preferências próprias.
- Usuário é global; perfil, estado e acesso institucional pertencem a
  `VinculoUsuarioBiblioteca`.
- Login local e Google exigem vínculo institucional ativo.
- Acervo, exemplares, empréstimos, reservas e preferências possuem vínculo com
  a biblioteca correta.
- Repositórios, serviços e constraints impedem relações conhecidas entre dados
  de bibliotecas diferentes.
- O frontend utiliza variáveis semânticas para aplicar a identidade visual.

#### Pendente

- A biblioteca ativa ainda é resolvida pelo slug padrão configurado em
  `BIBLIOTECA_SLUG_PADRAO`.
- Falta resolver e validar a instituição por sessão, domínio ou requisição.
- Falta a experiência de seleção para usuários vinculados a mais de uma
  biblioteca.
- As autoridades do Spring Security ainda precisam acompanhar a biblioteca
  selecionada dinamicamente.

#### Gate

Não ativar uma segunda biblioteca real enquanto o contexto institucional for
global. O isolamento de dados existe, mas o atendimento simultâneo de duas
instituições depende da resolução da biblioteca em cada requisição.

### Obras, edições, registros e exemplares

#### Concluído

- A V7 introduziu a hierarquia
  `ObraBibliografica -> Edicao -> RegistroAcervo -> Exemplar`.
- Obra e edição podem ser compartilhadas; registro, CDU, tombo, condição,
  localização e disponibilidade são institucionais.
- ISBN e CDU são opcionais e pertencem às camadas corretas do modelo.
- A V8 vinculou empréstimos ao exemplar e reservas ao registro de acervo.
- A V9 levou categorias ao catálogo compartilhado.
- Cadastro manual e importação externa criam ou reutilizam catálogo e edição,
  gerando registro e primeiro exemplar de forma transacional.
- Edição e exclusão do item institucional preservam o catálogo compartilhado.
- O backend está separado por módulos de negócio e responsabilidades.

#### Compatibilidade ainda necessária

- `Obra`, `ObraService` e `SincronizadorAcervoLegado` continuam atendendo telas
  e contratos ainda não migrados.
- O primeiro exemplar ainda é escolhido implicitamente em parte dos fluxos.
- Registros de edições diferentes aparecem como itens independentes no acervo,
  embora edição e volume já sejam identificados visualmente.

#### Pendente

- Tornar o novo modelo a fonte principal de todos os fluxos.
- Adaptar empréstimos para selecionar `exemplarId` explicitamente.
- Agrupar visualmente uma obra e suas edições sem confundir volume com edição.
- Revisar limites e regras quando múltiplos exemplares estiverem expostos.
- Implementar a ação administrativa que transforma uma reserva aprovada em
  empréstimo e marca a reserva como `ATENDIDA` na mesma transação.
- Remover a compatibilidade somente depois de todos os consumidores migrarem.

### Catálogo externo — Open Library

#### Concluído

- Search API, Works API e Editions API são acessadas por um adaptador isolado.
- Endpoints externos são administrativos e recebem somente termos,
  paginação e identificadores limitados.
- JSON externo é convertido para DTOs locais.
- Obras e edições em português são priorizadas sem excluir materiais externos.
- Assuntos reconhecidos podem sugerir as categorias locais.
- A V10 registra integrações externas e referências de obra ou edição.
- A importação é idempotente por provedor, tipo e identificador externo.
- O modal permite escolher uma obra e uma edição por vez.
- A confirmação final persiste catálogo, acervo, exemplar, referências e capa
  na mesma operação controlada.
- Capas possuem validação de identificador, HTTPS, tipo, tamanho e dimensões.

#### Pendente de acompanhamento

- Inspecionar periodicamente no PostgreSQL a obra, edição, registro, exemplar e
  referências gerados por importações reais.
- Confirmar permanência das capas depois de reinicializações e deploys.
- Observar latência, limites e indisponibilidade da Open Library.
- Importação de múltiplas obras permanece ideia futura, não requisito atual.

## Estado das ideias secundárias

### Implementado na branch atual

- O cabeçalho desktop possui uma engrenagem autenticada para acessar as
  configurações da conta.
- O menu móvel possui a ação equivalente.
- O atalho atual direciona para `perfil#dados-pessoais`.
- O atalho de configurações dentro do perfil deixou de ser um link vazio.
- `acervo.html` permite alternar entre lista detalhada, cards compactos e
  grade com destaque para as capas.
- A escolha do modo visual é preservada no navegador pela chave
  `acervo:visualizacao` e valores desconhecidos voltam com segurança para
  `lista`.
- Os três modos mantêm título, autor, edição, status e ações essenciais para
  não depender exclusivamente da imagem.
- Os controles de visualização expõem estado por `aria-pressed`, foco visível
  e permanecem disponíveis em telas menores.
- A busca principal separa pesquisa por título, autor e assunto; o painel de
  refinamento responde por tipo, gêneros/assuntos e período; a barra de
  resultados responde por ordenação, paginação e modo de exibição.
- Os gêneros são derivados das categorias realmente presentes no acervo,
  exibem contagens e aceitam seleção múltipla no desktop e no mobile.
- O painel de filtros é uma barra lateral no tablet e um diálogo centralizado,
  alto e com rolagem interna no celular.
- A paginação oferece 8, 12, 24 ou 36 resultados e acompanha os filtros e a
  ordenação efetivamente aplicados.
- `acervo.js` e `estante.js` foram reduzidos a orquestradores; apresentação,
  painel de filtros, modos visuais, lista de obras e acesso à API pública foram
  separados em módulos próprios.
- Todas as páginas principais possuem um loader compartilhado, com estado de
  carregamento, latência de resposta e informação de rede quando suportada.
- O loader é um módulo ES importado explicitamente pelos consumidores, sem
  publicar APIs internas em `window` ou `globalThis`.

### Ideias registradas para a sequência

1. Criar um modal de configurações do usuário aberto pela engrenagem, evitando
   o redirecionamento para o perfil.
2. Substituir os dropdowns extensos de obra e usuário no empréstimo por
   seletores pesquisáveis e acessíveis.
3. Tornar o `Lembrar-me` do login funcional com mecanismo seguro do Spring
   Security; não armazenar senha no navegador.
4. Criar a experiência administrativa de atendimento de uma reserva aprovada.
5. Implementar modo escuro sobre os tokens semânticos do whitelabel.
6. Tornar funcionais as recomendações da home e da estante usando somente o
   acervo da biblioteca ativa.
7. Continuar a revisão responsiva por componente usando `rem`, `clamp()`, Grid
   e breakpoints orientados pelo conteúdo, sem introduzir um framework CSS
   apenas para substituir o estilo atual.
8. Revisar continuamente contraste, teclado, foco, movimento reduzido, estados
   de carregamento, mensagens de erro e prevenção de envio duplicado.

## Decisões de implementação dos refinamentos

- A visualização em grade não deve apresentar somente a capa: título e estado
  precisam continuar disponíveis para acessibilidade e para capas ausentes.
- Preferências locais não sensíveis podem usar armazenamento do navegador.
- Preferências ligadas à conta ou que devam acompanhar dispositivos diferentes
  deverão possuir contrato de backend próprio.
- O futuro modal de configurações deve reutilizar um único componente no
  cabeçalho e no perfil, com foco controlado, fechamento por `Escape` e retorno
  do foco ao botão que o abriu.
- O fluxo de reserva para empréstimo não será apenas um preenchimento visual:
  deverá validar biblioteca, usuário, reserva e exemplar na mesma transação.
- Um framework visual não será adicionado sem ganho concreto que justifique
  custo, conflitos de estilo e aumento do bundle.

## Validações do checkpoint

- A validação visual dos três modos, filtros e comportamento responsivo do
  acervo foi concluída pelo desenvolvedor.
- 58 arquivos JavaScript passaram na verificação de sintaxe.
- 58 testes JavaScript, distribuídos em 13 arquivos, foram aprovados.
- A suíte Java executou 222 testes, com 0 falhas, 0 erros e 1 ignorado.
- O único teste ignorado foi `FlywayPostgresIntegrationTest`, condicionado à
  variável externa `TEST_POSTGRES_URL` e executado no CI com PostgreSQL real.
- Testes de arquitetura frontend, integridade dos recursos e renderização
  Thymeleaf foram aprovados.
- `git diff --check` foi aprovado.
- Durante a revisão, a API inicialmente global do loader foi substituída por
  exports e imports de módulo, preservando a regra arquitetural existente.

## Riscos e gates atuais

1. **Segunda biblioteca real:** bloqueada pelo contexto institucional ainda
   global.
2. **Circulação com múltiplas cópias:** depende da seleção explícita do
   exemplar e da migração dos consumidores legados.
3. **Atendimento de reserva:** exige transação de domínio; não deve ser tratado
   apenas como preenchimento automático do formulário.
4. **Modo escuro:** precisa manter contraste e combinar cores institucionais
   com superfícies claras ou escuras.
5. **Lembrar-me:** precisa de cookie e configuração seguros, validade limitada
   e testes de invalidação; nunca salvar senha em `localStorage`.
6. **Recomendações:** todas as consultas devem respeitar a biblioteca ativa e
   possuir limites para não carregar o catálogo inteiro.
7. **Loader e métricas:** a velocidade exibida é uma estimativa baseada nas
   APIs de desempenho e conexão do navegador, sem chamadas externas de teste.
8. **Branch de refinamentos:** evitar misturar migrations ou uma refatoração
   ampla do backend nesta linha de trabalho.

## Ponto exato de parada

A base `0.2.0 Experimental`, incluindo V1–V10, catálogo externo e circulação
atual, está integrada em `main`. O desenvolvimento voltou a partir de
`develop` na branch `feature/refinamentos-experiencia`.

Os refinamentos de navegação, os três modos do acervo, os filtros responsivos,
a fragmentação dos módulos e o loader compartilhado estão commitados
localmente. A revisão visual do acervo foi concluída. A única alteração que
deve permanecer fora dos commits é o teste temporário de bloqueio do leitor na
rejeição administrativa de reservas.

O próximo incremento planejado é substituir os seletores extensos do cadastro
de empréstimo por busca de obra e usuário. Depois vêm a experiência
transacional de atendimento de reserva, o `Lembrar-me` seguro, o modal de
configurações e o modo escuro, respeitando a separação entre interface e regra
de domínio.

## Próximos passos

1. Enviar os commits locais e preparar PR para `develop` somente quando houver
   autorização explícita.
2. Decidir se o teste temporário de autorização será preservado definitivamente.
3. Implementar seletores pesquisáveis para obra e usuário no empréstimo.
4. Projetar e implementar o atendimento transacional de reservas aprovadas,
   incluindo a seleção explícita do exemplar.
5. Implementar e testar o `Lembrar-me` com configuração segura.
6. Criar o modal reutilizável de configurações do usuário.
7. Implementar modo escuro sobre os tokens semânticos do whitelabel.
8. Tornar funcionais as recomendações da home e da estante.
9. Executar novamente as suítes completas antes do próximo PR.
10. Retomar as ideias primárias em incremento separado depois do ciclo de
   refinamentos aprovado.

## Limites de operação

- Não criar ou trocar branch sem autorização antecipada.
- Não fazer PR, merge, release ou deploy sem autorização explícita.
- Não editar migrations já aplicadas em ambiente compartilhado.
- Não ativar uma segunda biblioteca enquanto o contexto depender do slug
  padrão.
- Não remover classes de compatibilidade antes da migração de todos os fluxos.
- Não misturar segredos, tokens ou senhas em preferências do navegador.
- Não promover migrations sem backup, recuperação e validação em PostgreSQL.
