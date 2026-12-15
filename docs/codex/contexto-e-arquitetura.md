# Arquitetura e regras de negócio

## Princípio de manutenção

Registre aqui somente limites arquiteturais e contratos de negócio. Consulte Git, PRs e CI para saber o estado da entrega; use Issues para tarefas futuras.

## Organização do backend

Raiz: [com.library.demo](../../src/main/java/com/library/demo).
Monólito por funcionalidade com aplicação, domínio, persistência e web;
configuração e adaptadores ficam próximos do recurso que atendem.
Não impor DDD puro nem uma interface para cada classe.

| Área | Responsabilidade |
| --- | --- |
| biblioteca | Instituições, contexto e vínculos |
| usuario | Conta central, autenticação e gestão |
| catalogo / acervo | Obras e edições; registros e exemplares institucionais |
| reserva / emprestimo | Solicitação, atendimento e circulação |
| notificacao | Mensagens e lembretes da conta |
| suporte | Caso de uso de contato e adaptador SMTP |
| observabilidade | Diário técnico, consulta e indicadores HTTP |
| engajamento | Coleta limitada, agregação, retenção e painel |
| preferencia / integracao | Personalização e referências externas |
| compartilhado / configuracao | Contratos transversais e infraestrutura comum |

Controllers traduzem HTTP; serviços coordenam autorização, transação e caso de uso;
domínio expressa regras; repositórios consultam/gravam.
compartilhado não importa funcionalidades de negócio.
Fachadas de compatibilidade e o modelo legado de Obra têm consumidores:
não tratá-los como código morto apenas pelo nome ou tamanho.

## Critérios de modelagem por requisito

Use termos do domínio nos nomes e mantenha cada funcionalidade responsável
pelos dados e regras que conhece. Não atravessar limites apenas para reaproveitar
um detalhe de implementação.
Uma abstração compartilhada exige contrato estável e consumidores identificados.

O serviço de aplicação delimita transação e coordena o caso de uso.
Invariantes devem permanecer válidas mesmo sem interface, em duas requisições
simultâneas ou após falha de um colaborador.
DTO valida formato; domínio/aplicação validam negócio; o banco garante
constraints e concorrência necessárias. Um nível não substitui os demais.

Para refatorar, separe mudança estrutural de mudança de comportamento.
Evite transação longa durante SMTP, rede externa ou geração de arquivo;
quando houver integração, defina o resultado de falha antes de mudar a fronteira.
Não introduza fila ou cache sem tamanho, validade, descarte e consistência definidos.

Avalie queries pelo volume: filtros, projeções, paginação, índices compatíveis
e ausência de N+1. Reutilização só conta como otimização com evidência;
testes sintéticos não certificam capacidade de produção.

## Revisão estrutural e otimização

- Tamanho de classe, duplicação textual e número de dependências sinalizam investigação; não justificam divisão, abstração ou exclusão por si sós.
- Antes de remover código, confira consumidores Java, templates, configuração, reflexão, callbacks JPA, binding e descoberta do Spring. Preserve compatibilidade comprovadamente necessária.
- Compartilhe regra ou infraestrutura apenas com contratos e consumidores claros; mantenha validações específicas em suas fronteiras.
- Meça SQL, entidades materializadas e volume. Evite N+1, paginação em memória e produto cartesiano; não faça join fetch simultâneo de duas coleções List sem verificar Hibernate e cardinalidade.
- Preserve projeções e autorizações públicas/administrativas separadas. Teste antes/depois com dados sintéticos representativos; otimização local não certifica produção.

## Adaptadores de catálogo externo

- Casos de uso dependem de `CatalogoExternoGateway`. `OpenLibraryClient` controla HTTP, frequência, HTTPS, timeouts e falhas; `RespostasOpenLibrary` descreve JSON privado e `MapeadorRespostaOpenLibrary` converte deterministicamente para DTOs internos. Não levar transporte, configuração mutável ou persistência ao mapeador.
- Preserve aliases, campos obrigatórios, limites, categorias, paginação, prioridade de idioma/ano, escape de pesquisa e política de capas. Confirme identidade e vínculo da edição antes da persistência. Teste JSON representativo com transporte simulado.
- Descarte itens inválidos somente quando houver itens válidos na mesma página. Preserve total externo, recorte e ordem; não procure páginas extras. Corpo nulo, página não vazia inteiramente inválida ou lista ausente/nula com total positivo retornam 503/CATALOGO_INDISPONIVEL. Lista vazia é válida, inclusive com total positivo; lista ausente/nula com total zero é válida. Detalhe nulo é falha externa; 404 real e identidade/vínculo incompatíveis mantêm suas recusas.

## Conta, vínculo e instituição

- A conta é global. VinculoUsuarioBiblioteca contém perfil e estado institucional.
  Os perfis existentes são LEITOR, BIBLIOTECARIO e ADMINISTRADOR.
- Administração global exige conta ativa autorizada em PORTAL_ADMIN_IDS;
  cargo administrativo de uma biblioteca não concede essa permissão.
  Lista vazia nega o acesso.
- Login não cria vínculo. A entrada institucional por POST com CSRF
  cria ou recupera o vínculo. Novos vínculos são de leitor; a biblioteca padrão
  preserva o tratamento de cargos legados enquanto houver consumidores.
- A biblioteca é resolvida no servidor. Não aceitar biblioteca ou usuário do
  corpo/URL como autoridade sem conferir sessão, vínculo e escopo.
- POST /bibliotecas/sair volta ao portal mantendo login; POST /logout encerra
  a autenticação. Abas compartilham sessão; dispositivos podem ter sessões distintas.
- Conta local não comprova posse de e-mail/telefone. A identidade OIDC segue
  validação própria. Não ampliar privilégios por semelhança de endereço.

## Gestão institucional

Suspensão preserva login, conta e histórico, mas bloqueia novas reservas,
empréstimos e renovações na instituição.
Remoção de vínculo preserva outras bibliotecas e a conta;
pendências de circulação impedem a remoção.

Comandos conferem operador, destinatário, perfil, vínculo e estado atuais.
Proteja o último administrador e as restrições de autoalteração.
A regra que indica uma ação/reversão na resposta deve ser a mesma que a executa;
não confiar apenas no botão oculto.

Consultas de gestão paginam e filtram no banco. Resumos representam todos os
vínculos autorizados da instituição, não apenas a página.
Notificações pertencem à conta global; não presumir isolamento por biblioteca
em uma tabela que ainda não o representa.

## Catálogo e circulação

GET /api/acervo retorna itens, pagina, tamanho, totalItens e totalPaginas;
pagina começa em zero e tamanho aceita de 1 a 36. Busca, tipos, períodos,
categorias e ordem são validados e aplicados antes de LIMIT/OFFSET. O total
pertence ao filtro inteiro, e o ID desempata a ordem. Página que deixou de
existir é reajustada para a última válida. Valores negativos e overflow são erros.

Autores e categorias de compatibilidade.Obra permanecem LAZY com lotes de 50;
não juntar duas coleções nem paginar em memória. Consultas de categorias
normalizam acentos comuns do português; termos são parâmetros, com %, _ e !
literais. Não aceitar nomes de propriedades/SQL como ordenação da API.

GET /repositorio usa ConsultaRepositorioService e a mesma consulta parametrizada
por biblioteca: pagina 0, tamanho 12 (máximo 36), termo e campo fechado
(titulo, autores, data/ano, tag/assunto). Filtrar e ordenar antes do recorte;
inicializar autores e categorias apenas dessa página dentro da leitura transacional.
Não restaurar listagem integral nem consulta de todas as categorias para essa view.

GET /api/reservas/minhas retorna itens, pagina, tamanho, totalItens e totalPaginas,
com Cache-Control: no-store. Padrões: pagina 0, tamanho 20 (máximo 50), situacao
TODAS; ATIVAS reúne estados bloqueantes e ENCERRADAS os estados finais do domínio.
Conta e biblioteca são resolvidas pelo servidor. A consulta e o count repetem os
mesmos filtros; ordem criadoEm desc, id desc. EntityGraph no recorte admite apenas
relações to-one; autores da obra são carregados em lote. Página vazia acima da
última é reajustada. Não expirar reservas durante GET: agendamento e comandos
mantêm essa responsabilidade. LimitesPaginacao, no pacote compartilhado existente,
valida limites e overflow antes de construir consultas.

GET /api/acervo/filtros retorna contagens globais da instituição. Categorias
têm recorte próprio (30 por padrão, máximo 100), sem truncamento silencioso.
GET /api/reservas/minhas/no-acervo recebe até 36 obras e retorna somente
reservas ativas da conta autenticada na instituição atual, sem dados da conta.
Não carregar histórico nem disparar expiração global nessa leitura; o agendamento
e os comandos continuam revalidando vencimento, titularidade e estado.

PUT /api/obras/{id} mantém o contrato bibliográfico do formulário. No complemento
físico, null representa omissão: preservar tombo, condição, localização e observações
existentes; qualquer um desses campos pode ser informado independentemente. Texto
vazio limpa apenas localização/observações. Não gerar novo tombo em edição vazia
nem substituir condição omitida por BOM. Exemplar valida o estado completo antes
de atribuir campos, com limites após trim de 80/120/500 para tombo/localização/
observações. Falha de entrada retorna 400; duplicidade de tombo sem distinguir
maiúsculas na biblioteca ativa retorna 409. O ID atual não conflita consigo;
o mesmo código em outra biblioteca não bloqueia a edição. Preservar a transação
conjunta de metadados, registro, exemplar e compensação da nova capa.

Obra/edição reutilizável não equivale ao registro da biblioteca ou ao exemplar.
Disponibilidade, reserva e empréstimo precisam concordar dentro da transação.
Use os bloqueios e controle de versão dos serviços envolvidos; um lock de sessão
não protege contra outra sessão ou instância.

O acervo associa as reservas retornadas por /api/reservas/minhas/no-acervo à conta e à
biblioteca atuais. Uma reserva ativa própria tem prioridade sobre a disponibilidade
agregada da obra: outros exemplares livres não autorizam um segundo pedido.
Cancelar usa o ID da reserva e a permissão podeCancelar da resposta; o servidor
revalida titularidade, instituição e estado. A UI nunca infere disponibilidade
após cancelar: consulta novamente acervo e reservas, preservando filtros e página.
Falha nessa consulta bloqueia ações sem confirmação, mantendo acesso aos detalhes.

Aprovar reserva não registra automaticamente empréstimo.
Atendimento não pode gerar confirmação duplicada. Se uma resposta de comando
se perder, não repita o POST automaticamente.
Devoluções mensais usam a data real de devolução; histórico não é apagado por mês.

Rotinas de lembretes processam lotes limitados.
Expiração de reservas percorre instituições por cursor e trabalha em transações
independentes por biblioteca, com até 100 reservas por lote.
Falha de uma instituição não desfaz todas as demais;
evite offset em conjuntos que diminuem durante o processamento.

## Notificações

ServicoNotificacao é a fachada transacional usada por circulação, gestão e API.
CompositorNotificacao é interno ao pacote: prepara a entidade não persistida,
valida o conteúdo e usa o Clock recebido, sem repositório, HTTP ou transação própria.
A fachada salva a entidade e mantém as operações da caixa pessoal.

Preserve conteúdo/tipo/link, limite de 240 caracteres do aviso administrativo,
título de até 120 caracteres e os instantes do Clock. Texto recebido continua
texto; a apresentação precisa escapá-lo, sem interpretar marcação arbitrária.
Notificação, evento de circulação e marcador de lembrete precisam confirmar ou
reverter juntos. Não criar transação independente ou envio assíncrono sem regra.

A caixa é da conta; filtros de titularidade usam o ID resolvido no servidor.
A autorização para a equipe enviar mensagens continua no caso de uso de gestão.
A primeira leitura é idempotente. O limite de vinte vale para a listagem, não
para contagem ou ações coletivas. Ao mudar essas ações, preservar titularidade,
primeiro instante de leitura e quantidade retornada; não aplicar retenção dos
logs técnicos às mensagens pessoais por dedução.

Leitura coletiva e exclusão coletiva interna usam JPQL em massa filtrada por
usuarioId, sem carregar a caixa. A leitura atualiza apenas lida=false e retorna
as linhas alteradas; o Clock fornece um único instante. Leitura individual usa
a mesma condição para preservar a primeira data sob concorrência com o comando
coletivo. Listagem de vinte e resposta individual usam ResumoNotificacao, projeção
fechada do repositório, convertida para DTO no serviço; não importar DTO de aplicação
no repositório. Isso evita reler estado obsoleto de uma entidade já gerenciada.

Comandos fazem flush de pendências e participam da transação externa; não usar
REQUIRES_NEW ou clear global. Bulk não atualiza instâncias de Notificacao já
carregadas: observar o estado confirmado pelas projeções e não reutilizar uma
entidade removida em massa. Entidades de outros domínios continuam gerenciadas.
Notificacao não possui callbacks de remoção nem dependentes; reavaliar bulk se isso
mudar. Índices existentes usuario/lida e usuario/criadoEm atendem os predicados.
A exclusão coletiva continua interna, sem consumidor produtivo ativo nem endpoint
novo; não ativar retenção temporal por causa dessa otimização.

## Engajamento

- Sessões autenticadas são medidas mesmo sem vínculo institucional.
  Visitas públicas geram apenas visualizações agregadas.
- Nova visita começa após 30 minutos de inatividade.
  Tempo considera atividade elegível da aba visível/em foco, com deduplicação;
  não é cronômetro de todo o tempo entre login e logout.
- Retorno considera contas medidas que fizeram nova visita no intervalo,
  independentemente da data de cadastro. Não chamar esse indicador de
  “contas novas” sem mudar a definição e os testes.
- Contas criadas usam semana civil de domingo a sábado.
  Indicadores de sete dias e semana civil têm janelas distintas.
- Funil exige etapas em ordem na mesma visita: acesso autenticado,
  galeria, entrada institucional e solicitação de reserva.
- Mapa apresenta pico amostrado de sessões com atividade recente.
  Domingo a sábado devem pertencer à mesma semana, sem misturar semanas
  para completar linhas. Valores futuros não simulam atividade.
- Ausência de medição, zero medido, coleta desativada e erro são estados distintos.
  Células podem mostrar zero por legibilidade, preservando a distinção acessível
  e no contrato. Falhas não devem parecer uma coleta saudável.

Retenção e recuperação ficam no [guia de segurança](seguranca-e-recuperacao.md);
apresentação e transporte no [guia de frontend](frontend-e-pipeline.md).

## Fórmulas e contratos dos indicadores

| Indicador | Cálculo e população |
| --- | --- |
| Retorno de contas | 100 × contas com mais de uma visita medida / contas com visita medida no intervalo |
| Conclusão do fluxo | 100 × visitas que chegaram à solicitação / visitas da etapa inicial |
| Tempo médio | Soma dos segundos válidos / quantidade de sessões medidas / 60, em minutos |
| Média por dia ou janela | Somar segundos e sessões do recorte antes de dividir; não tirar média simples das médias |
| Visualizações | Soma dos contadores de página no recorte; contagem inteira |
| Pico da faixa do mapa | Máximo das amostras elegíveis da faixa, sem somar picos como se fossem pessoas distintas |

Fórmulas percentuais exigem total positivo, valores finitos e parte entre zero
e total. Entrada inválida ou denominador zero retorna ausência de percentual;
não fabricar 0% para esconder falta de base.
Arredonde somente na apresentação e identifique unidade e período.

Fontes: [indicadores.js](../../src/main/resources/static/js/portal/administracao/engajamento/indicadores.js),
[frequencia.js](../../src/main/resources/static/js/portal/administracao/engajamento/frequencia.js)
e [PainelEngajamentoService](../../src/main/java/com/library/demo/engajamento/aplicacao/PainelEngajamentoService.java).
Faixas visuais de status do funil são convenções provisórias da interface,
não metas validadas de desempenho ou de usabilidade.

## Gestão de bibliotecas e funcionalidades não entregues

- Consulta administrativa exige autorização global. Busca por nome/cidade, filtros e ordem permitida no banco; resumo da rede independe do recorte. Detalhes não consultam contas. Impressão identifica o recorte.
- A solicitação de criação é separada de Biblioteca. `SolicitacaoCriacaoBiblioteca` recebe conta resolvida no servidor, dados validados e instante do servidor; não cria instituição, vínculo ou cargo. Cada linha representa pedido pendente, não histórico. `solicitante_id` único impede pedidos simultâneos por conta. Horários têm FK e dia único (domingo=0 a sábado=6), intervalo no mesmo dia. Exclusão da conta remove pedido e horários.
- Não tratar formulário/prévia como envio implementado. Antes de habilitar a submissão, exigir conta ativa, CSRF, contexto, limites de corpo/taxa, cotas configuráveis (escopo documentado: um pedido pendente e uma biblioteca aprovada por conta), disputa/idempotência, decisão administrativa pelo portal, rastreabilidade, expiração e orçamento de armazenamento. Imagem opcional precisa de validação, armazenamento privado e limpeza/compensação. Não conceder perfil Dono sem caso de uso e autorização próprios.
- A classificação da biblioteca, se implementada na revisão, é decisão administrativa; não inferir pelo nome nem exigir do solicitante sem requisito. Termos de Uso em minuta/protótipo e checkbox sem persistência não comprovam aceite ou consentimento. Publicação oficial e registro no servidor exigem revisão própria.
- Recursos futuros não simulam navegação ou sucesso. UI não substitui autorização. Atalhos pessoais apontam ao perfil; gestão de empréstimos fica restrita à equipe. Sequência de entregas e funcionalidades futuras pertencem ao backlog, não a este guia.
