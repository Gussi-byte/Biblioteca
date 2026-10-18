# Contexto atual do projeto

> Verificado em 18 de outubro de 2026. Antes de agir, confira Git, migrations,
> PRs e ambiente remoto; este checkpoint pode ficar desatualizado.

## Estado

- `origin/main` e produção estão no Flyway V6, publicado pelo PR #25.
- `origin/develop` está no Flyway V7, integrado pelo PR #28. O CI aprovou a
  suíte com PostgreSQL 16 antes do merge. A V7 ainda não foi promovida para
  `main` nem aplicada em produção.
- Antes da migração foi criado o backup privado
  `biblioteca_pre_flyway_v5_para_v6`. Depois do deploy, a inicialização da
  aplicação e o histórico do Flyway até a V6 foram confirmados.
- A release oficial `v0.1.0` continua apontando para o estado da V5 e inclui o
  JAR executável e um ZIP com o mesmo artefato. A publicação da V6 não criou
  uma nova tag de release da aplicação.
- A V4 associa obras à Biblioteca Municipal e filtra os fluxos principais de
  acervo pela biblioteca ativa.
- A V5 reconcilia usuários sem vínculo com a Biblioteca Municipal e preserva
  vínculos existentes, inclusive os desativados.
- Novos cadastros locais e Google criam o vínculo institucional.
- Login local e Google autorizam pelo perfil do vínculo ativo. O perfil exibido
  ao usuário também vem desse vínculo.
- A V6 vincula tema, configuração visual e galeria de marca à biblioteca. Os
  dados anteriores foram preservados e atribuídos à Biblioteca Municipal.
- Em produção, a V6 conclui a separação da identidade visual, mas não encerra
  o isolamento de todo o acervo. Em `develop`, a V7 já introduz a nova
  estrutura bibliográfica; empréstimos e reservas ainda apontam diretamente
  para `Obra`.
- A biblioteca ativa ainda é resolvida pelo slug padrão configurado. Isso
  atende ao cenário atual com uma única instituição, mas não permite ativar
  com segurança uma segunda biblioteca real.
- O perfil global de `Usuario` permanece apenas como compatibilidade durante a
  transição.
- `feature/multibiblioteca` concentra os próximos checkpoints dessa iniciativa,
  e foi sincronizada com `develop` após o merge da V7.
- Não são usadas subbranches ou branches intermediárias de integração sem uma
  responsabilidade independente que justifique a separação.

## Checkpoint da pausa: V8 de circulação

Este era o ponto de retomada após a pausa de 17 de outubro de 2026. Naquele
momento, todo o trabalho descrito nesta seção estava apenas na worktree de
`feature/multibiblioteca`, sem commit, PR, merge ou deploy da V8.

### Implementado e verificado localmente

- A migration `V8__vincula_circulacao_ao_acervo.sql` faz o backfill dos dados
  legados antes de tornar os novos campos obrigatórios.
- Empréstimos carregam biblioteca, registro de acervo e exemplar. Reservas
  carregam biblioteca e registro de acervo, mantendo `obra_id` por
  compatibilidade.
- Constraints compostas conferem a cadeia exata
  `Obra` â†’ `RegistroAcervo` â†’ `Exemplar`. O banco rejeita tanto relações entre
  bibliotecas diferentes quanto a mistura de duas obras da mesma biblioteca.
- Empréstimos, devoluções, reservas e renovações filtram as operações
  interativas pela biblioteca ativa. O leitor precisa possuir vínculo ativo
  com essa instituição.
- O estado operacional pertence ao exemplar. `Obra.status` continua sendo
  sincronizado apenas para manter o frontend atual funcionando.
- Os fixtures de notificação foram ajustados para respeitar os novos vínculos
  obrigatórios encontrados durante a verificação completa.
- `mvnw.cmd clean verify` passou com 156 testes, sem falhas ou erros. Um teste
  foi ignorado: a integração com PostgreSQL real, habilitada somente quando o
  ambiente fornece `TEST_POSTGRES_URL`.
- O JAR local foi gerado com sucesso. Isso comprova o build, mas não autoriza
  release nem publicação.

### Pendente para a próxima revisão

1. Revisar o diff completo da V8, incluindo ordem dos locks, consultas
   institucionais e compatibilidade dos contratos atuais.
2. Validar migrations, constraints, mapeamento JPA e backfill no PostgreSQL 16
   do CI. O H2 em modo PostgreSQL não substitui essa confirmação.
3. Conferir o comportamento com o volume e as particularidades do banco remoto
   antes de qualquer release. O backup pré-Flyway continua obrigatório no
   deploy que possuir migration pendente.
4. Tratar separadamente os avisos não bloqueantes observados nos testes: versão
   do H2 mais nova que a faixa verificada pelo Flyway e configuração explícita
   do `AuthenticationProvider` no Spring Security.
5. Submeter a entrega por PR contra `develop` e aguardar os checks do CI antes
   de qualquer merge. `main` e produção não participam deste checkpoint.

### Limites preservados na pausa

- O resolvedor ainda usa o slug da Biblioteca Municipal. Não existe seleção
  de biblioteca por requisição, domínio ou sessão.
- Portanto, a estrutura está preparada para isolamento, mas o acesso
  simultâneo a bibliotecas diferentes ainda não deve ser ativado.
- Múltiplos exemplares continuam bloqueados na interface porque ela ainda envia
  apenas `obraId`; o próximo fluxo deverá escolher `exemplarId` explicitamente.
- API externa, alterações visuais e remoção dos campos legados permanecem fora
  desta entrega.

## Direção aprovada

1. Reforçar o backend para que o contexto da biblioteca seja uma dependência
   explícita dos casos de uso, sem aceitar livremente um `bibliotecaId` enviado
   pelo cliente.
2. Compartilhar `ObraBibliografica` e `Edicao` entre instituições. Manter
   `RegistroAcervo`, `Exemplar`, circulação e permissões sob a biblioteca ativa.
3. Tratar o CDU como vocabulário compartilhável, mantendo classificação,
   localização e número de chamada vinculados à biblioteca ou ao exemplar.
4. Criar constraints, índices e testes que impeçam vínculos e consultas entre
   instituições diferentes.
5. Introduzir catálogo, edição, registro de acervo e exemplar de forma aditiva,
   com backfill. O ISBN permanece opcional, normalizado e pertencente à edição.
6. Migrar empréstimos para o exemplar e reservas para o registro de acervo,
   validando novamente o isolamento institucional.
7. Estabilizar o novo modelo antes de integrar Open Library, Google Books ou
   outro catálogo externo.

## Segunda biblioteca real

- A criação ou ativação de uma segunda biblioteca permanece fora do checkpoint
  atual.
- Quando essa etapa chegar, será decidido se o acesso passa por uma tela HTML
  intermediária de seleção ou se a instituição é definida diretamente durante
  cadastro, domínio ou sessão.
- O backend deve ser preparado agora para aceitar uma estratégia de resolução
  confiável no futuro, sem depender previamente de uma dessas interfaces.
- Até essa decisão, a Biblioteca Municipal permanece como contexto padrão e
  único ambiente institucional ativo.

## V7 integrada em develop

- O frontend permaneceu inalterado neste checkpoint. A entrega validou schema,
  entidades, serviços e isolamento pelo backend.
- A V7 adiciona CDU opcional e cria `obras_bibliograficas`, `edicoes`,
  `registros_acervo` e `exemplares` sem remover os campos antigos de `obras`.
- Obra bibliográfica e edição são compartilháveis. Registro de acervo e exemplar
  pertencem obrigatoriamente à biblioteca.
- O backfill cria uma identidade bibliográfica, edição, registro de acervo e
  exemplar inicial para cada obra legada, sem tentar deduplicar por título.
- Novos cadastros pelo formulário atual também criam essa estrutura. Mudanças
  de status em empréstimos e reservas mantêm o exemplar inicial sincronizado
  até que a circulação seja migrada definitivamente.
- Ainda não está permitido cadastrar várias cópias pelo frontend. Esse fluxo só
  será aberto depois que empréstimos usarem `exemplar_id`.
- Na futura integração externa, ISBN localiza uma edição exata. Busca por título
  e autoria pode sugerir uma obra existente, mas títulos iguais nunca são
  agrupados automaticamente.
- A importação não ficará limitada à edição mais recente: o responsável poderá
  escolher uma ou mais edições. A interface poderá destacar a opção mais
  adequada sem cadastrá-la automaticamente.
- Ano, ISBN, idioma e número da edição normalmente diferenciam edições da mesma
  obra. Autoria diferente, adaptação com conteúdo próprio ou volume independente
  devem criar outra obra; casos ambíguos exigem confirmação.
- Empréstimo será vinculado ao exemplar. Reserva será vinculada ao registro de
  acervo e receberá um exemplar apenas quando for atendida.
- Volume permanece como dado legado até a modelagem de obras em vários tomos.
- Registros migrados permanecem `ATIVO`; registros novos começam `RASCUNHO` e
  exigem pelo menos um exemplar antes de serem publicados. `INATIVO` preserva
  dados e histórico sem exposição pública futura.
- A API administrativa permite criar edição, registro e o primeiro exemplar,
  consultar o registro e alterar sua situação dentro da biblioteca ativa.
- O CI do PR #28 executou a migration completa em PostgreSQL 16. Isso torna a
  V7 um checkpoint estável em `develop`, mas não uma release de produção.

## V8 em desenvolvimento na feature

- A V8 adiciona `biblioteca_id`, `registro_acervo_id` e `exemplar_id` aos
  empréstimos e `biblioteca_id` e `registro_acervo_id` às reservas.
- O backfill usa os vínculos criados pela V7. `obra_id` permanece obrigatório
  temporariamente para manter as telas e os contratos atuais funcionando.
- Chaves estrangeiras compostas exigem a cadeia exata de obra, registro,
  exemplar e biblioteca. Elas também impedem misturar duas obras da mesma
  instituição.
- Empréstimos passam a alterar o estado do exemplar. Reservas ficam vinculadas
  ao registro de acervo e mantêm o primeiro exemplar sincronizado durante a
  compatibilidade com o modelo legado.
- Empréstimos, reservas e filas de renovação administrativas são consultados e
  alterados somente dentro da biblioteca ativa. O usuário escolhido também
  precisa possuir vínculo ativo com essa instituição.
- As respostas do backend expõem `exemplarId`, código de tombo e
  `registroAcervoId` sem remover os campos usados pelo frontend atual.
- A migration e o backend passaram em 156 testes locais. O teste PostgreSQL foi
  ignorado porque o Docker local está desligado e ainda precisa passar no CI.
- A V8 ainda não está integrada em `develop`, `main` ou produção. Consulte o
  estado da branch e do PR antes de continuar o fluxo.

Múltiplos exemplares continuam bloqueados. O fluxo atual seleciona apenas o
primeiro exemplar do registro, pois a interface ainda envia `obraId`. A abertura
de várias cópias exige que cadastro e circulação escolham explicitamente o
exemplar correto.

O resolvedor institucional continua retornando a Biblioteca Municipal pelo
slug configurado. As regras e relações já aceitam contextos isolados, mas o uso
simultâneo de bibliotecas diferentes só poderá ser ativado depois que domínio,
sessão ou outro mecanismo confiável resolver a biblioteca por requisição, sem
estado global compartilhado.

## Condições para ativar outra biblioteca

- Resolver a instituição por uma fonte confiável, como domínio, sessão ou
  vínculo autenticado.
- Validar o vínculo e o perfil do usuário dentro da instituição selecionada.
- Garantir filtros institucionais em todos os fluxos de leitura e alteração.
- Impedir relações cruzadas no banco com constraints compatíveis com
  `biblioteca_id`.
- Separar arquivos institucionais e validar sua propriedade antes de servir ou
  remover conteúdo.
- Cobrir os principais casos com testes negativos entre duas bibliotecas.

## Controle de risco da evolução do acervo

Problemas locais do acervo podem ser corrigidos no mesmo incremento: validação
de DTOs, normalização, consultas, cadastro de edição/exemplar, sincronização
legada e respostas da API.

Problemas transversais suspendem a expansão e a publicação até existir correção
e recuperação verificadas: perda ou duplicação no backfill, quebra de histórico
de circulação, acesso entre bibliotecas, alteração indevida de metadados
compartilhados, incompatibilidade entre aplicação e schema durante deploy ou
comportamento diferente no PostgreSQL remoto.

Na V8 em desenvolvimento, empréstimos e reservas mantêm os campos legados, mas
já carregam os vínculos novos e possuem testes próprios. Uma etapa nova não deve
misturar essa transição com alterações de interface ou integração externa.

Enquanto a interface de circulação ainda enviar apenas `obraId`, a API
administrativa permite criar somente o primeiro exemplar de um novo registro.
Liberar várias cópias antes de escolher explicitamente `exemplar_id` produziria
disponibilidade incorreta no fluxo atual.

## Limites importantes

- `Usuario` é uma conta global.
- Perfil e estado dentro da instituição pertencem a
  `VinculoUsuarioBiblioteca`.
- O cliente não escolhe livremente um `bibliotecaId` para obter acesso.
- Uma biblioteca não pode ler ou alterar dados de outra.
- Migrations aplicadas não são editadas.
- Produção, exclusão de dados, merge e deploy exigem autorização explícita.
