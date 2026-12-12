# Arquitetura e regras de negócio

## Checkpoint

Consulte git status, git log, PRs e CI para determinar o estado da entrega.
Este guia registra contratos duradouros; não fixa branch, SHA, versão publicada,
autorização de uma sessão anterior ou resultado de testes.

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

## Revisão estrutural e reaproveitamento

- Use tamanho e número de dependências para localizar riscos, não como motivo
  isolado para dividir ou excluir classes. Confirme razões distintas de mudança.
- Antes de declarar código morto, procure chamadas, referências de método,
  templates, configuração, callbacks JPA, binding e descoberta do Spring.
  Código planejado ainda sem endpoint deve ter seu alcance registrado.
- Diferencie repetição textual de regra compartilhada. Validações curtas por
  fronteira podem ser mais simples que uma dependência transversal. Extrair
  infraestrutura exige políticas explícitas por consumidor e testes de falha.
- Alteração de fetch exige medir quantidade de SQL e volume retornado. Duas
  coleções JPA do tipo List não devem receber join fetch conjunto sem verificar
  a compatibilidade do Hibernate e o produto cartesiano. Lote não é paginação.
- Não misture projeções públicas e administrativas para reduzir mapeamento;
  preserve campos permitidos e autorização de cada contrato.
- Comprove remoções em checkout isolado quando necessário. Preserve migrations,
  compatibilidade e transações; separar arquivos sem reduzir responsabilidades
  ou dependências não demonstra melhoria de desempenho.

## Adaptadores de catálogo externo

CatalogoExternoGateway é a porta dos casos de uso. No adaptador Open Library,
OpenLibraryClient mantém requisições, frequência e tradução de falhas HTTP;
RespostasOpenLibrary limita os tipos JSON ao pacote e MapeadorRespostaOpenLibrary
faz a conversão determinística, recebendo os endereços atuais como valores.
Não expor esses contratos do provedor no domínio ou nos controllers nem mover
HTTP, configuração mutável ou persistência para o mapeador.

Preserve aliases JSON, campos obrigatórios, limites de texto/autoria, categorias
controladas, paginação e prioridade de idioma/ano dentro da página recebida.
Confirme identidade e vínculo da edição antes de importar. Escape da pesquisa,
HTTPS, timeouts, intervalo entre consultas e política própria de capas continuam
no transporte e em sua configuração. Refatoração estrutural exige comparar os
contratos antes/depois com JSON real e transporte simulado, sem rede operacional.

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

GET /api/acervo/filtros retorna contagens globais da instituição. Categorias
têm recorte próprio (30 por padrão, máximo 100), sem truncamento silencioso.
GET /api/reservas/minhas/no-acervo recebe até 36 obras e retorna somente
reservas ativas da conta autenticada na instituição atual, sem dados da conta.
Não carregar histórico nem disparar expiração global nessa leitura; o agendamento
e os comandos continuam revalidando vencimento, titularidade e estado.

Obra/edição reutilizável não equivale ao registro da biblioteca ou ao exemplar.
Disponibilidade, reserva e empréstimo precisam concordar dentro da transação.
Use os bloqueios e controle de versão dos serviços envolvidos; um lock de sessão
não protege contra outra sessão ou instância.

O acervo associa as reservas retornadas por /api/reservas/minhas à conta e à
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

## Limites de implementação

A consulta administrativa de bibliotecas exige autorização global,
usa busca por nome/cidade, filtros e ordenação permitida no banco.
Resumo da rede é independente da página e dos filtros; detalhes usam os dados
institucionais da página autorizada, sem consultar contas.
Impressão identifica o recorte exibido; não implica exportar todo o banco.

O formulário de criação continua como preenchimento e prévia, sem endpoint de envio.
A base JPA possui uma fila de solicitações pendentes, separada de Biblioteca.
SolicitacaoCriacaoBiblioteca recebe a conta já resolvida pelo servidor, os dados
validados e o instante do servidor. Não cria instituição, vínculo ou cargo.
DadosBibliotecaSolicitada valida os campos; HorarioBibliotecaSolicitada limita
o intervalo ao mesmo dia e usa domingo=0 até sábado=6, sem dias repetidos.

Cada linha em solicitacoes_criacao_biblioteca representa um pedido ainda não decidido.
A constraint única de solicitante_id garante um pedido pendente por conta,
inclusive entre instâncias concorrentes; não usar essa tabela como histórico
de pedidos concluídos. A alteração desse teto exige revisar a constraint.
Horários são limitados por dia único e FK; excluir a conta remove pedido e horários.

Antes de ativar o envio, implementar o caso de uso com conta ativa, CSRF, contexto,
limite de corpo/taxa, cota de biblioteca aprovada e tratamento de disputa/idempotência.
Definir expiração e orçamento de armazenamento da fila, inclusive falha de limpeza.
A imagem opcional não pode ser ignorada na submissão: exige validação real,
armazenamento privado limitado e limpeza de substituição, rollback e órfãos.
Decisão administrativa, rastreabilidade do resultado e perfil Dono permanecem pendentes.
Ao evoluí-lo, não confundir texto final de interface com capacidade do servidor.
O escopo definido para essa evolução é um pedido pendente e uma biblioteca
aprovada por conta, com limites configuráveis e aprovação pelo portal.
Listagem, pedidos e contato precedem exclusão programada.
Na revisão do pedido, o administrador poderá classificar a biblioteca;
universitária, escolar, comunitária e pessoal são exemplos a validar.
Essa classificação não é exigida do solicitante nem inferida pelo nome.
Integração WhatsApp e anexos do suporte permanecem fora desse lote.

Termos de Uso são minuta e protótipo visual.
Checkbox não registra aceite nem comprova consentimento;
persistência, validação no servidor e publicação oficial exigem implementação
e revisão próprias.

Recursos em preparação usam indicador “Em breve” sem navegação simulada.
Atalhos pessoais para empréstimos apontam ao perfil; gestão de empréstimos
permanece restrita à equipe. UI não substitui autorização do endpoint.
