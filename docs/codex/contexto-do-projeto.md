# Contexto atual do projeto

> Checkpoint de 20 de outubro de 2026. Antes de agir, confirme branch,
> worktree, migrations, PRs e ambiente remoto. Este documento registra o ponto
> de parada, mas não substitui essas verificações.

## Resumo executivo

- Produção e `main` permanecem no Flyway V6.
- `develop` permanece no Flyway V8, integrado pelo PR #29 no commit `b720159`.
- A branch ativa é `feature/multibiblioteca`. O incremento partiu do commit
  `6cf3aab`, sincronizado com `develop` antes das mudanças atuais.
- O incremento ainda não foi integrado em `develop`, `main` ou produção.
- O incremento local introduz a V9, completa o catálogo bibliográfico básico e
  adapta o cadastro manual de `repositorio.html` para obras, edições, registros
  de acervo e exemplares.
- A integração com catálogo externo ainda não começou. O modelo local foi
  preparado para recebê-la sem expor o JSON do provedor ao restante do sistema.
- A Biblioteca Municipal continua sendo o contexto institucional padrão. Uma
  segunda biblioteca real ainda não deve ser ativada.

## O que já está estável

### Multibiblioteca e identidade visual

- A V4 associa o acervo legado à Biblioteca Municipal.
- A V5 reconcilia vínculos de usuários com a instituição.
- A V6 separa tema, identidade visual e galeria por biblioteca.
- Conta de usuário é global; perfil e estado institucional pertencem a
  `VinculoUsuarioBiblioteca`.
- O cliente não escolhe livremente um `bibliotecaId` para ganhar acesso.
- O tema whitelabel continua aplicado à tela do repositório por variáveis
  semânticas, inclusive nas novas seções expansíveis.

### Estrutura bibliográfica e circulação

- A V7 introduz a hierarquia
  `ObraBibliografica` → `Edicao` → `RegistroAcervo` → `Exemplar`.
- Obra bibliográfica e edição podem ser compartilhadas entre instituições.
- Registro, exemplar, empréstimo, reserva e permissões operacionais pertencem
  à biblioteca correta.
- ISBN é opcional e pertence à edição. CDU permanece opcional no registro.
- A V8 vincula empréstimos ao exemplar e reservas ao registro de acervo no
  backend, mantendo `obra_id` como compatibilidade temporária.
- Constraints e serviços impedem combinações entre obra, registro, exemplar e
  biblioteca incompatíveis.
- Títulos iguais não são agrupados automaticamente. A escolha da obra e da
  edição deve ser explícita nos casos ambíguos.

## Incremento atual na worktree

### Flyway V9

- `V9__vincula_categorias_ao_catalogo.sql` cria a relação compartilhada entre
  obras bibliográficas e categorias.
- A migration reaproveita as categorias do cadastro legado por backfill.
- A V9 ainda não foi aplicada em `develop`, `main` ou produção.
- A migration possui teste próprio em H2, mas ainda precisa passar pelo CI com
  PostgreSQL 16 antes de qualquer integração.

### Catálogo bibliográfico administrativo

- Foi criada uma API administrativa para cadastrar, pesquisar e detalhar obras
  bibliográficas e listar suas edições.
- A busca aceita título, autoria ou categoria, possui paginação limitada e
  ordenação estável.
- DTOs próprios impedem que entidades JPA ou o futuro JSON externo sejam
  usados diretamente como contrato da interface.
- O catálogo compartilhado foi mantido separado do acervo institucional.
- A seleção de uma obra ou edição existente é explícita; não há deduplicação
  automática por título.

### Cadastro manual no repositório

- O formulário pode criar uma nova obra e edição ou reutilizar uma obra e uma
  edição existentes no catálogo.
- O cadastro gera obra legada, registro institucional e primeiro exemplar de
  forma transacional, preservando a compatibilidade com as telas atuais.
- Código de tombo pode ser informado ou gerado automaticamente.
- Conflitos de tombo provocam rollback do cadastro ou da edição.
- Edição e exclusão do item institucional foram revisadas para não remover o
  catálogo compartilhado indevidamente.
- O card da obra exibe a edição quando ela está informada.

### Usabilidade do modal

- O formulário está dividido em seções expansíveis: pesquisa no catálogo,
  dados gerais, edição e publicação, capa e categorias e dados físicos.
- Dados gerais abrem por padrão e apenas uma seção permanece aberta.
- A seção ativa usa a cor primária do tema whitelabel.
- A obra escolhida aparece como “Obra-base do cadastro atual” e a seleção pode
  ser removida a qualquer momento.
- Dados físicos são opcionais. O campo visual de observações foi removido, mas
  valores legados continuam preservados em edições.
- O modal tem altura limitada pelo viewport. Cabeçalho e ações ficam fora da
  área rolável, sem cobrir os cards.
- As seções usam sua altura real e a área central rola suavemente até revelar o
  final da seção aberta, respeitando preferência por movimento reduzido.
- Campos obrigatórios dentro de uma seção fechada fazem a seção correta abrir
  antes da validação.

## Verificações realizadas

- Depois da revisão e dos patches finais do modal, `mvnw.cmd clean verify`
  passou com 171 testes, nenhuma falha ou erro e uma integração PostgreSQL
  ignorada por depender de `TEST_POSTGRES_URL`.
- O JAR executável foi gerado com sucesso durante essa verificação.
- A suíte JavaScript passou com 34 testes após o ajuste de rolagem.
- `git diff --check` e a validação de sintaxe dos módulos JavaScript passaram.
- O cadastro, reutilização de catálogo, conflito de tombo, rollback, edição e
  exclusão possuem cobertura de integração.
- A revisão manual da V9 foi aprovada pelo responsável e orientou os últimos
  patches de usabilidade.

## Ponto exato de parada

O trabalho parou depois da correção do modal expansível. O último problema
observado era o grid encolher a seção aberta e ocultar parte dos campos. O patch
passou a usar linhas com altura real e rolagem suave dentro do conteúdo.

O incremento está pronto para o gate de PR contra `develop`. O CI com
PostgreSQL 16 deve validar a V9 antes de qualquer merge. `main`, release e
produção continuam fora deste checkpoint.

## Pendências conhecidas

### Para concluir o incremento atual

1. Abrir o PR do incremento contra `develop`.
2. Validar V9 e a suíte completa no PostgreSQL 16 pelo CI.
3. Corrigir qualquer falha reproduzível encontrada na revisão do PR.
4. Integrar somente depois da aprovação dos checks e de nova autorização.

### Evolução funcional posterior

- Adaptar `acervo.html` para agrupar obra, edições e disponibilidade de
  exemplares sem confundir títulos iguais.
- Adaptar `emprestimos.html` e os contratos visuais para escolher
  `exemplarId`, eliminando a dependência operacional do primeiro exemplar.
- Revisar reservas, perfil e limites de circulação quando múltiplas cópias
  estiverem visíveis na interface.
- Resolver a biblioteca por requisição, domínio ou sessão antes de ativar uma
  segunda instituição real.
- Implementar a integração externa por uma porta própria, começando por busca
  e escolha de obra e edição. Open Library continua sendo a referência de
  modelagem, não um contrato interno.
- Manter cadastro manual como alternativa quando não houver correspondência
  externa adequada ou quando o item não possuir ISBN.

## Problemas e avisos atuais

Não há bug crítico conhecido depois do último patch. Permanecem estes pontos:

- H2 2.4 é mais novo que a versão oficialmente verificada pelo Flyway usado no
  projeto. O aviso não quebrou os testes, mas PostgreSQL 16 continua sendo a
  validação obrigatória das migrations.
- O Spring Security informa que existe um `AuthenticationProvider` explícito.
  A configuração é intencional no fluxo atual; o aviso deve ser tratado em
  revisão própria, sem ocultá-lo antes de confirmar a configuração.
- O frontend público e a circulação ainda preservam partes do contrato legado.
  Isso impede considerar concluída a experiência de múltiplas edições e cópias.
- A integração PostgreSQL local continua condicionada a `TEST_POSTGRES_URL`.

## Riscos atuais

- A worktree reúne migration, backend, frontend, testes e mudanças anteriores
  de documentação e workflow. A revisão deve separar alterações relacionadas
  das mudanças preexistentes antes de qualquer commit.
- Produção está na V6, enquanto o incremento local chega à V9. Uma futura
  release exigirá validar a sequência V7–V9 sobre uma cópia representativa do
  banco remoto e criar backup pré-Flyway com expiração configurada.
- Uma alteração futura de metadados compartilhados pode afetar mais de uma
  biblioteca. Autorizações para editar o catálogo precisam continuar separadas
  das permissões sobre exemplares locais.
- Ativar uma segunda biblioteca usando apenas o slug padrão poderia misturar o
  contexto de requisições simultâneas.
- Liberar múltiplos exemplares na interface antes de selecionar `exemplarId`
  pode produzir disponibilidade, empréstimo ou devolução incorretos.
- Acoplar o frontend diretamente ao JSON da Open Library dificultaria troca de
  provedor e tratamento de registros incompletos.

## Próximos passos priorizados

1. Confirmar a migration V9 no PostgreSQL 16 pelo CI do PR para `develop`.
2. Após aprovação e autorização, integrar o incremento em `develop`.
3. Executar a reorganização arquitetural em um incremento separado, sem mudar
   comportamento ou schema.
4. Adaptar a leitura de `acervo.html` para a nova hierarquia bibliográfica.
5. Adaptar circulação para seleção explícita do exemplar.
6. Concluir a resolução institucional antes da segunda biblioteca real.
7. Implementar o adaptador de catálogo externo sobre os contratos locais já
   estabilizados.

## Limites de operação

- Não criar ou trocar branch, nem fazer commit, push, PR, merge, release ou
  deploy sem autorização explícita.
- Não editar migrations já aplicadas em ambiente compartilhado.
- Não liberar uma segunda biblioteca enquanto o contexto institucional ainda
  depender do slug padrão.
- Não remover campos legados antes de todas as telas e contratos migrarem.
- Não promover migrations sem backup, plano de recuperação e validação em
  PostgreSQL.
