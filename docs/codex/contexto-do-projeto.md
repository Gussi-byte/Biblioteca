# Contexto atual do projeto

> Verificado em 17 de outubro de 2026. Antes de agir, confira Git, migrations,
> PRs e ambiente remoto; este checkpoint pode ficar desatualizado.

## Estado

- `origin/main` e produção estão no Flyway V6, publicado pelo PR #25.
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
- A V6 conclui a separação da identidade visual, mas não encerra o isolamento
  de todo o acervo. Autores e categorias ainda são globais; empréstimos e
  reservas ainda apontam diretamente para `Obra`.
- A biblioteca ativa ainda é resolvida pelo slug padrão configurado. Isso
  atende ao cenário atual com uma única instituição, mas não permite ativar
  com segurança uma segunda biblioteca real.
- O perfil global de `Usuario` permanece apenas como compatibilidade durante a
  transição.
- `feature/multibiblioteca` concentra os próximos checkpoints dessa iniciativa,
  sempre sincronizada com `develop` antes de novo trabalho.
- Não são usadas subbranches ou branches intermediárias de integração sem uma
  responsabilidade independente que justifique a separação.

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

## V7 em desenvolvimento

- O frontend permanece inalterado neste checkpoint. A prioridade é validar
  schema, entidades, serviços e isolamento pelo terminal.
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

Empréstimos e reservas permanecem no fluxo legado até suas migrations e regras
serem cobertas por testes próprios. Uma etapa nova não deve misturar essa troca
com alterações de interface ou integração externa.

Enquanto empréstimos ainda apontarem para `Obra`, a API administrativa permite
criar somente o primeiro exemplar de um novo registro. Liberar várias cópias
antes de usar `exemplar_id` produziria disponibilidade incorreta no fluxo atual.

## Limites importantes

- `Usuario` é uma conta global.
- Perfil e estado dentro da instituição pertencem a
  `VinculoUsuarioBiblioteca`.
- O cliente não escolhe livremente um `bibliotecaId` para obter acesso.
- Uma biblioteca não pode ler ou alterar dados de outra.
- Migrations aplicadas não são editadas.
- Produção, exclusão de dados, merge e deploy exigem autorização explícita.
