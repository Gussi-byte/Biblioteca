# Contexto, arquitetura e estado

## Checkpoint

**10/12/2026 — consolidação local da gestão de bibliotecas, navegação e indicadores de recursos pendentes.**

Clone ativo em feature/multibiblioteca; base anterior deste lote: 421204d.
POM permanece 0.5.3; este checkpoint não altera versão, tag ou publicação.
Última evidência remota, de 09/12: PR #71 integrada em develop no SHA 75a6a96,
CI aprovado; main e tag v0.5.4 preservadas no SHA 8146f6f. A branch remota
release/0.5.4 foi excluída com autorização, após comprovar ausência de commits
exclusivos. Revalidar refs antes de operar; a versão local ainda precisa ser
alinhada no próximo ciclo de release. Nenhum deploy foi feito nesse fechamento.
Termos de Uso e formulário de criação continuam como protótipos. A consulta
administrativa de bibliotecas é funcional localmente; não está publicada.

### Consolidação Git e integridade — 10/12/2026

Aplicação/configuração gravadas localmente, sem envio remoto:

- 10078ae — feat(bibliotecas): adicionar consulta administrativa e relatorio.
- a3a3e8e — fix(interface): sinalizar recursos pendentes e corrigir atalhos.
- ba3c3b2 — chore(suporte): atualizar destinatario de exemplo.

A documentação é consolidada no commit que contém este checkpoint. A separação
mantém a consulta administrativa e seus testes como entrega atômica; os selos
e a navegação institucional ficam em um commit independente, passível de revert.
Não executar reset/clean na árvore com trabalho manual. O backup local anterior
continua disponível; depois de novos ajustes, conferir hashes antes de restaurar.

**Validação final do conteúdo autorizado:** clean verify em clone descartável
da base com sobreposição explícita dos 36 arquivos do lote. Java: 649 casos,
638 aprovados, zero falhas/erros e 11 condicionais ignorados na rodada principal.
Execuções adicionais em PostgreSQL 18.6 descartável: migração Flyway (1), listagem
administrativa (7) e EngajamentoPersistenciaTest (19 parametrizados H2/PostgreSQL),
todos aprovados; os nove cenários PG de engajamento foram exercitados com a fixture
específica exigida pelo teste. Ficou sem execução somente o caso de symlink no
Windows; manter a validação correspondente no CI Linux, sem enfraquecer o teste.

JavaScript: 301 aprovados. Dezesseis bundles Lightning CSS gerados e conferidos.
JAR e JaCoCo produzidos somente na cópia descartável; relatórios/checkpoints do
workspace preservados. Revisão de modelagem: controller coordena HTTP, serviço
aplica autorização/limites e repositório pagina no banco; sem migration ou nova
dependência. ES Modules mantêm transporte/DOM/relatório separados; CSS de página
e componente usa classes/atributos delimitados, tokens e entradas oficiais, sem
CSS inline novo. Isso não é certificação de DDD/ITCSS/SMACSS nem teste de carga.

A revisão corrigiu a identificação da página esvaziada após mudança concorrente,
com regressão automatizada. Barreiras Repository e Staged aprovadas. Blobs de
cada commit comparados ao índice; nenhum diagnóstico, print, backup, JAR, bundle
gerado ou segredo incluído. Sem novo CI remoto/Verifly/deploy neste checkpoint.

**Fora dos commits:** alterações manuais em README.md, exclusão de CHANGELOG.md,
package-info.java da raiz Java e scripts de diagnóstico do banco. Não descartar
nem integrar esses arquivos por arrasto. Auth.env não foi aberto ou copiado.

### Próximas entregas definidas pelo usuário

O protótipo visual enviado em 10/12 orientará a próxima revisão do painel.
Trocar a ação sugerida “Nova biblioteca” por “Solicitações pendentes”, com
contador de novos pedidos no padrão das solicitações de empréstimos. O contador
deve vir de consulta autorizada e limitada; falha/indisponibilidade não equivale
a zero. A tela atual continua somente leitura, sem inventar pedidos, responsáveis
ou totais não disponíveis. Busca por responsável, tipologia, favoritos, seleção
em lote e ações do protótipo dependem dos respectivos contratos antes de aparecer
como funcionais. Exclusão com aviso continua fora do primeiro lote.

Uploads de prints/imagens no suporte foram solicitados para uma etapa futura.
Não ativar multipart, armazenamento ou envio de anexos neste checkpoint. Antes
de implementar, definir formatos, tamanho/dimensões, recodificação, autorização,
retenção e descarte, com validação do servidor e testes de falha.

### Ambiente institucional — atalhos e recursos em preparação

- Atalho Empréstimos da página inicial corrigido para /perfil#emprestimos;
  /emprestimos permanece exclusivo da gestão institucional. Acervo, configurações
  pessoais e âncoras reais preservados. Sessão mantém a biblioteca selecionada.
- Em breve padronizado nos atalhos sem implementação: doação, educativo,
  atividades culturais, contato local, ajuda no perfil/menu, eventos inscritos,
  atalhos de avatar administrativos, relatórios/configurações institucionais,
  prateleira/exportação/filtros/paginação do repositório e filtros/exportação/
  impressão ainda não implementados nos empréstimos. Cores por área já estavam
  desabilitadas; receberam a mesma indicação. Não marcar desabilitação transitória
  de importação, edição, carregamento, permissões ou falhas de notificações reais.
- CSS compartilhado library-upcoming.css importado por header/sidebar. Nenhum
  listener ou endpoint novo; links vazios ficam sem href e com aria-disabled,
  botões sem ação usam disabled. Aba Eventos continua abrindo a explicação.
- NavegacaoBibliotecaHttpTest: dois testes novos com leitor em duas bibliotecas;
  perfil/acervo acessíveis, contexto preservado, gestão institucional com 403.
  Com FrontendArchitectureTest: 26 testes aprovados em H2 isolado, sem Auth.env.
- Navegador com fixtures locais: cinco contextos, quatro larguras e quatro temas
  (80 combinações), sem novos overflows, selos cortados ou erros de runtime;
  contraste dos selos >= 4,5:1. Atalhos #emprestimos e #dados-pessoais abriram
  as respectivas abas. Fixture visual não equivale a E2E contra produção.
- Reversão local em target/checkpoints/em-breve-20261210-rllupT/reverter.ps1:
  sem parâmetro confere hashes; -Aplicar restaura os arquivos deste lote,
  incluindo o destino anterior do atalho, e recompila CSS. Recusa restauração se
  houver edição posterior. Backup ignorado pelo Git, sem credenciais; não rodar
  clean antes de decidir sobre a revisão. Atualizar este checkpoint se reverter.

### Gestão e criação de bibliotecas — incrementos com revisão humana

**Escopo confirmado:** aproveitar a aba Bibliotecas da administração global para
listar instituições públicas/privadas, revisar pedidos e contactar responsáveis.
Aprovação/rejeição será no portal, não pela leitura de respostas de e-mail.
Limites configuráveis: uma biblioteca aprovada e um pedido pendente por conta.
WhatsApp externo e exclusão com aviso de sete dias ficam para depois.
Implementar um lote por responsabilidade e validar antes de prosseguir.

**Lote 1 implementado localmente:**

- GET /portal/administracao/bibliotecas/dados: autorização global por conta ativa
  em PORTAL_ADMIN_IDS, exigida também no serviço; cargo institucional não basta.
  Biblioteca selecionada na sessão não limita nem amplia essa consulta global.
- ConsultaBibliotecasAdministracaoService aplica paginação no banco: padrão
  12, máximo 24 itens, deslocamento máximo de 100.000 registros. Ordem nome/id
  resolve empates. Filtros opcionais visibilidade e ativa são parametrizados.
  Não retornar entidades, contas, endereços ou descrições completas no JSON.
- A API inclui instituições inativas e privadas somente nessa área protegida;
  não muda a descoberta pública, vínculos ou acesso às bibliotecas privadas.
  Cache-Control no-store; consulta somente leitura e sem migration neste lote.
- Aba habilitada com banner, filtros, cards, paginação e sincronização. Busca
  somente na primeira abertura ou ação explícita, sem polling. Uma inicialização
  por elemento e uma consulta por vez; mudanças de filtro voltam à página zero.
  Capturar FormData antes de desabilitar selects para não perder filtros.
- API JS exige JSON e valida página/itens; timeout de 15 s cobre leitura completa,
  sem retry automático. Falha ou revogação limpa cards; não vira resultado vazio.
  DOM usa textContent, sem interpolação de HTML. Tokens e bundle administrativo
  existentes, fontes/ações compartilhadas e animação com reduced-motion.
- Validação em cópia isolada, sem Auth.env: 62 testes Java direcionados aprovados
  em execuções por responsabilidade (arquitetura 37, serviço público 5, relatório
  HTTP 13 e nova listagem 7). Os sete casos novos passaram também em PostgreSQL
  18.6 descartável, encerrado ao final. Não equivale a CI ou validação de produção.
- Suíte JS após o checkpoint: 301 testes aprovados, incluindo contrato,
  erro de rede, injeção de texto, timeout e impressão da página filtrada. Dezesseis bundles gerados/conferidos. Edge com dados sintéticos:
  abertura sob demanda, inicialização única, filtros/páginas, recuperação de 503,
  revogação 403 e oito combinações de largura/tema (320/390/768/1366, claro/escuro),
  sem overflow ou erro de runtime. No acabamento, verificados preenchimento das
  linhas do grid, posição das tags/botões e geração de PDF restrito à seção.
  Não é E2E contra o banco operacional.
- Compilação local aprovada, sem clean e sem iniciar aplicação. Barreira Repository
  aprovada em 1.010 arquivos; diff deste lote sem whitespace inválido. Alterações
  manuais anteriores continuam preservadas. Consolidação local descrita abaixo;
  nenhum push ou deploy foi iniciado neste checkpoint.
  Para revisar a nova aba, iniciar/reiniciar a aplicação local e abrir Administração
  → Bibliotecas. A revisão visual humana continua pendente.

**Acabamento visual da aba, 10/12:** SVG de circuitos distribuídos nas bordas superior e inferior de toda a largura
do banner, com fade e camada decorativa sem eventos. Pictogramas de livro/prédio
removidos; região dos textos e controles preservada. Ações reutilizam estilos
e impressão das outras seções, alinhadas na base do banner. Galeria com gradiente,
título em tag maiúscula, grid automático e tags escuras de visibilidade/situação
no topo direito. A ordenação nome/id existente continua no banco, entre páginas;
não ordenar somente o conteúdo já recebido pelo JS.

Imprimir relatório identifica filtros, instante local da consulta, página e total:
exporta somente a página exibida, sem buscar toda a base. Botão indisponível antes
da consulta, durante carregamento e após falha/revogação. Usa imprimirSecao,
com limpeza por afterprint/erro; CSS de impressão oculta outros painéis, controles
e decoração. Quatro testes cobrem resumo/escopo, restauração do estado e página
esvaziada por mudança externa.
Barreira FrontendArchitectureTest: 24 testes aprovados após o acabamento.

**Próximos lotes, ainda não implementados:**

2. Modelar propriedade e solicitação; migration aditiva após V18, testada em
   PostgreSQL vazio/upgrade. Conta ativa pode pedir sem vínculo institucional.
   Persistir cópia dos campos, protocolo, estado, limites e idempotência por conta;
   serializar concorrência no banco. Não presumir dono de biblioteca existente.
   Biblioteca + proprietário com cargo institucional existente é alternativa ao
   novo perfil DONO; decidir contrato antes de mexer em enum/autorização.
3. Revisão no painel: aprovação/rejeição autenticada e com CSRF. Decisão atômica
   cria instituição e vínculo administrativo, sem promoção global. Repetição e
   concorrência não duplicam biblioteca. Planejar entrada autorizada do dono em
   biblioteca privada; a rota atual só permite instituições públicas/ativas.
4. Contato com responsável e avisos por SMTP compartilhado. Destino de suporte
   e novos pedidos: SUPORTE_EMAIL_DESTINATARIO (suporteportalbd@gmail.com).
   Para contactar o dono, destino vem da conta persistida, nunca de campo livre.
   Reutilizar JavaMailSender/configuração; não adaptar pedidos a SuporteRequest.
   Fila persistente na mesma transação, consumidor limitado, envio fora da
   transação, tentativas/retenção configuradas e estado de envio separado da decisão.
5. Acabamento, retenção/limpeza em lotes, regressões, documentação e preparação
   de CI. Commits por responsabilidade e revisão humana antes de publicação.

**Cuidados para o próximo lote:** o formulário ainda abre revisão local e não
salva/envia pedidos. Biblioteca não tem proprietário, imagem própria ou horários.
Imagem pendente não pode ficar no upload público (/uploads/** publica toda a
raiz configurada). Validar conteúdo/dimensões/recodificação no servidor; frontend
aceita WebP, mas o decoder atual do avatar só garante PNG/JPEG. Não copiar o
limitador por origem do suporte como quota principal: proxy/NAT pode agrupar
contas diferentes. Definir retenção de pedidos finalizados, imagens e envios antes
de ativar coleta real; não apagar silenciosamente pedidos pendentes.

Auth.env não foi aberto. SMTP real, credenciais, banco operacional e infraestrutura
não foram alterados. O usuário informou ter configurado SMTP local/GitHub; isso
não é evidência de teste de entrega neste lote. O conflito 409 das notificações
internas continua pendente com a infraestrutura, independente deste fluxo.

### Resultado da retomada local

- Cadastro público: JSON limitado a 16 KiB, concorrência de cadastros limitada
  a quatro por instância (configurável 1–16), sem fila e com 429/Retry-After.
  Regressão concorrente: quatro vagas ocupadas, 46 recusas em 50 tentativas;
  capacidade liberada após conclusão/falha. Não é limite de usuários ou quota temporal.
- Cliente de cadastro confirma JSON/201/ID, com prazo de 20 s e sem retry.
  Corrigida falsa confirmação ao receber HTML/200. Timeout também durante leitura
  do corpo recebe orientação de resultado incerto. Módulo de API separado do DOM.
- ZAP identificou fallback GET do cadastro: method=post e destino explícito
  impedem campos de senha/e-mail na URL sem JS. Fallback de formulário é recusado
  pela API, sem conta criada; envio JSON normal e CSRF preservados.
- SRI em 16 links Font Awesome, sem trocar versões. Navegador confirmou três
  versões corretas e bloqueou hash adulterado. Google Fonts permanece pendente
  de estratégia própria, por entregar CSS dinâmico.
- CSP: exceção autorizada para beacon Cloudflare, somente arquivo e caminho
  de versões em ambas as políticas. Sem novas origens de conexão ou snippet
  duplicado. Mais 47 testes Java direcionados aprovados (contexto, injeção e
  renderização); não somar às rodadas sobrepostas. Navegador sintético preserva
  bloqueios de outros scripts, inline e eval; configuração efetiva de produção
  depende de futura publicação.
- Navbar institucional: fundo opaco e cobertura superior de 1px; 60 posições
  locais verificadas. O fixture não reproduziu margem geométrica anterior;
  conferir a fresta de pintura em dispositivo real.
- [Triagem dos scans](seguranca-e-recuperacao.md#triagem-dos-quatro-scans--09122026):
  CSRF dos forms revisados e dois indícios XSS sem exploração confirmada;
  HTTP 200 e TLS antigo dependem da borda; CSP completa exige etapa própria.
  Nmap/OpenVAS atingiram IPs da Cloudflare, não demonstram portas da origem.
- Incidente: log PostgreSQL de 09/12 registra No space left on device no
  checkpoint de pg_logical, com reinícios. Infra confirmou zero espaço e ampliou
  armazenamento; usuário informou recuperação. Logs HTTP com espera de ~30 s
  mostram consequência. Não indicam qual diretório ocupava o disco.
  A investigação do consumo ficou com infraestrutura. Nenhum deploy foi disparado
  nem houve nova carga em produção nesta retomada.

Validação da retomada:

- Maven verify integral na cópia isolada: 639 casos, 628 aprovados e 11 ignorados,
  sem falhas/erros. Dez ignorados dependem de PostgreSQL sintético não configurado;
  um exige permissão de symlink no Windows. Não foi clean na árvore original;
  relatórios acadêmicos preservados.
  Depois do último ajuste de templates/fallback: 23 casos direcionados aprovados
  (cadastro público, suporte/CSRF e renderização), com um novo caso. Rodadas se
  sobrepõem: não somar os totais como testes únicos.
- JavaScript completo: 288 aprovados. Build/check dos 16 bundles aprovado;
  npm audit anterior deste lote sem vulnerabilidades nas dependências npm.
  Não equivale a scan atualizado de todas as dependências Java ou da imagem.
- HTTP local com H2: 50 leituras anônimas concorrentes concluídas; na última
  rodada p50=501 ms, p95=663 ms, máximo=686 ms. Outras rodadas variaram com
  aquecimento/carga local. Não mede login/reserva concorrente nem capacidade
  de 50 pessoas no servidor real.
- Navegador isolado com template/assets reais: falso sucesso recusado,
  fallback sem JS usa POST sem credenciais na URL, CSS/fontes SRI carregam,
  hash inválido é bloqueado, sem exceções JavaScript. Servidor do fixture é
  sintético; não houve cadastro ou e-mail em produção.
- Integridade: 104 arquivos de texto alterados verificados em UTF-8, sem NUL,
  marcadores de conflito ou indícios de mojibake; sintaxe de 25 módulos JS
  conferida. Diff sem novos erros de whitespace; README manual preservado.
- Auth.env não foi lido nem copiado. Sem migration, alteração de versão, push ou
  alteração de infraestrutura. Sincronização local de recursos derivados não
  substitui recompilação/reinício para aplicar as mudanças Java.

Pendências: diagnóstico SQL de notificações ainda com infraestrutura; identificar
consumidores de disco e configuração efetiva dos logs Docker; HTTPS/TLS na borda;
planejar CSP completa e validar PostgreSQL/CI/imagem antes de futura liberação.

### Consolidação Git local — 09/12/2026

- c4a5d6e fix(seguranca): permitir beacon Cloudflare e verificar recursos externos
- fe24dc8 feat(portal): adicionar criacao com previa e compactar galeria
- 061cccc fix(engajamento): esclarecer retornos e contagem de paginas
- 57dd033 fix(usuarios): corrigir confirmacao e avisos de mensagens
- 6fe5b03 fix(logs): registrar conflitos sem expor dados sensiveis
- 9a6c497 fix(cadastro): limitar requisicoes e confirmar criacao de contas
- 9b778b8 fix(interface): padronizar acoes e ajustar cabecalho movel

Documentação consolidada em commit próprio após esses lotes. Hooks de integridade
aprovaram os arquivos selecionados; git fsck --full --no-reflogs terminou sem
erros de integridade (objetos dangling não foram removidos).

Fora dos commits, preservados localmente: scripts/banco/diagnosticar-notificacoes.sql,
a edição de scripts/banco/diagnosticar-privilegios.sql, README.md, comentário
package-info.java da raiz e exclusão manual de CHANGELOG.md. Nenhum relatório
bruto, credencial, dump, log ou recurso gerado foi incluído.

O próximo envio exige revisão do SHA final, Verifly/CI e alinhamento da base/versão
para a liberação. Os testes anteriores continuam válidos para o conteúdo funcional;
a divisão em commits não altera o fonte. Não houve push nem contato com produção.

### Ajuste de avisos após revisão da PR #71

As quatro opções de ocultação de detalhes usam spring.web.error.include-*
no Spring Boot 4.1.3. Metadados adicionais documentam o limite de cadastro
para o editor. O ensaio concorrente exige duração não nula antes de converter
Long para long; nenhuma supressão de warning foi adicionada. O teste de contexto
confere os quatro valores efetivos de ocultação de erros. Correção incremental
na mesma feature; o SHA novo requer nova validação antes de integrar a PR.

### Mapa de acessos — correção após revisão da PR #71

A ordenação anterior combinava o recorte móvel de sete dias com ordenação
por dia da semana: quarta 09/12 era seguida de quinta 03/12. O mapa agora usa
a semana civil da referência da resposta, de domingo a sábado. Em 09/12,
a sequência é 06/12–12/12. A associação de picos continua por data ISO; dias
de outra semana são descartados da apresentação, e datas futuras conservam
null nos dados e zero visual com tooltip/ARIA de data futura. A sincronização
usa a nova referência recebida, sem depender do relógio/fuso do navegador.
Os outros indicadores mantêm seus intervalos próprios. Regressões cobrem
09/12→10/12, avanço no domingo, virada de ano, zero real e ausência de medição.

### Resultado da revisão atual

- 09/12: Encontrar bibliotecas, Expandir, Acessar novamente e Fale com a equipe
  compartilham portal-action (components/portal/action.css), com estados de hover,
  foco e clique e respeito ao movimento reduzido. Regras repetidas removidas de
  hero/catalog/guidance; cores e dimensões próprias preservadas. Build/check dos
  16 bundles aprovados. Navegador com markup real em 360/768/1366px: 24 combinações
  botão/tema/largura, sem mudança de dimensões, erros JS ou rolagem lateral.
  Fixture valida os estados visuais e não executa navegação ou POST real.

- Retorno: teste HTTP confirma inclusão de conta antiga sem vínculo, exclusão
  de conta sem visita e contagem de nova visita após inatividade. O denominador
  não é o total cadastrado. UI agora explicita a base e tem texto curto no mobile.
- Páginas: 25.919 era agrupamento de milhares pt-BR; agora exibe 25919, sem
  alterar o contador inteiro do banco.
- Mensagens: reproduzidos no navegador erro escondido atrás do dialog e falsa
  confirmação após redirecionamento para login. Corrigidos com role=alert interno,
  preservação do texto, confirmação JSON/201/ID, limite de espera e proteção
  contra submissão paralela/resposta antiga. Nenhum reenvio automático. Recusas
  malformadas, inclusive HTML rotulado como JSON e texto JSON isolado, passam
  a usar aviso padrão no cliente estrito, sem expor o corpo bruto.
- Fonte remota: componentes de mensagem, API, consulta de engajamento e V1
  coincidem com a base local anterior às correções. Comparação por conteúdo,
  não evidência de que o runtime ou o schema de produção coincidem.
- Produção: JSON fornecido pelo usuário confirma CONFLITO_DADOS/409 no envio.
  O evento histórico está sanitizado, sem causa SQL; não é enriquecido retroativamente.
  Não confundir com CSRF, NAVIGATION_CONTEXT_CHANGED ou beacon Cloudflare bloqueado pela CSP.
- Logs: novos conflitos recebem descrição fixa com categoria e SQLState permitido,
  apenas no diário privado. Resposta pública genérica preservada; sem copiar SQL,
  mensagens, dados pessoais ou nomes de restrições. Formato JSONL, fila e retenção
  permanecem compatíveis; requer backend recompilado/reiniciado para aplicar.
  Reclassificação limpa origem, pilha e diagnóstico anteriores, preservando o UUID;
  dois cenários reproduziram a herança indevida antes da correção.
- Criação de bibliotecas: confirmada fronteira de protótipo GET público, sem
  endpoint de criação/upload ou concessão de cargo. Campos obrigatórios recusam
  espaços; cancelamento de imagem impede trabalho/resultado assíncrono antigo.
  Prévia usa textContent; tipo, assinatura, tamanho e dimensões foram exercitados.
  Trocas rápidas reproduziram decodificações paralelas. Preparação agora serial,
  com apenas a última imagem pendente; remoção/reset/saída descartam a pendência.
  Seis regressões automatizadas do componente cobrem descarte, falhas e URLs.
- Pendente: confirmar restrição/estado da sequência em produção antes de
  propor migration. Diagnóstico somente de leitura, com metadados e maior ID,
  preparado como artefato local e encaminhado à infraestrutura; não versionado.
- Banco local atual: autenticação autorizada via PGPASSFILE temporário, sem ler
  seu conteúdo ou Auth.env. Metadados sem CHECK legado de tipos; gravação SQL
  de AVISO_ADMINISTRATIVO validada com conta/mensagem sintéticas, IDs explícitos
  e ROLLBACK. Ausência dos dois registros conferida após a reversão; sequências
  não são usadas pelo ensaio. O fluxo HTTP completo foi validado em H2, não
  por login/entrega em conta real no PostgreSQL local. Não generalizar para produção.

Validações anteriores desta revisão (histórico; rodadas sobrepostas):

- Lote de correções atual: 93 testes Java direcionados em dez classes, sem falhas,
  erros ou ignorados; 279 testes JavaScript aprovados na suíte completa. Casos
  novos reproduziram falhas antes do ajuste. Navegador revalidou formatos de imagem,
  cancelamento, texto literal, reset e BFCache; nenhuma exceção JS ou POST.
  Ensaios Java continuam em cópia isolada, preservando relatórios originais.

- Rodada anterior de integridade/criação: 48 testes Java direcionados aprovados.
  Rodada de logs: 76 aprovados e um ignorado porque o Windows não permitiu
  criar symlink; zero falhas/erros. Rodadas têm sobreposição e não devem ser somadas
  como total único. Testes cobrem classificação fechada, cadeias limitadas/cíclicas,
  resposta pública sem dados internos e acesso restrito aos registros técnicos.
- Oito testes de integridade de recursos também passaram. XML consolidados desta
  rodada: 120 casos em doze classes, 119 aprovados e um ignorado, sem falhas/erros.
  74 arquivos de texto alterados passaram na inspeção de UTF-8, NUL, marcadores de
  conflito e mojibake; sintaxe de 21 módulos JS e os 16 bundles CSS validados.
- Navegador com template/assets reais e API sintética: bloqueio de espaços e
  injeção HTML, PNG/JPEG/WebP, rejeição de assinatura/tipo/tamanho/dimensões inválidos,
  cancelamento antes da recodificação, reset, BFCache e liberação de URLs locais.
  Sem POST, exceções JavaScript ou envio de arquivos. Não equivale a E2E de produção.
- Na rodada funcional anterior deste dia: 133 casos Java únicos direcionados,
  em onze classes, com zero falhas/erros/ignorados.
  Consolidação dos XML após rodadas sobrepostas, não uma suíte integral única.
  Inclui seis casos de mensagem com caixa do destinatário, titularidade,
  CSRF, papel, outra biblioteca, limite de texto e conflitos 409.
- Na rodada funcional anterior: 269 testes JavaScript aprovados; a execução
  completa atual tem 279 e está registrada acima.
- Navegador isolado com API sintética: falhas visíveis, login/HTML recusados,
  sucesso confirmado, concorrência e resposta tardia; oito layouts do modal
  e catorze combinações dos indicadores nos dois temas, sem erros JS.
- PostgreSQL 18.6 efêmero: a restrição de tipos anterior a AVISO_ADMINISTRATIVO
  reproduz SQLState 23514. Consulta de diagnóstico validada. Isso demonstra
  compatibilidade do cenário, sem confirmar que ele existe em produção.
- Ensaios Java em cópia isolada, sem copiar Auth.env; relatórios acadêmicos
  e banco operacional preservados. Sem nova dependência ou edição de Flyway.

### Referências da liberação anterior

Os dados abaixo registram a liberação 0.5.3 conferida anteriormente; não
substituem a leitura atual das refs, da imagem ou do servidor.


| Estado | Referência conferida |
| --- | --- |
| Clone ativo | `C:\Pasta_programador\Biblioteca` |
| Base do novo trabalho | `feature/multibiblioteca`, base `540e37c5b3a9c72267f6e9d46dde8d8c1d54c164`; commits de termos e engajamento; preparação de envio e PR para develop autorizada |
| Branches após a liberação | main, develop e feature/multibiblioteca sincronizadas no SHA acima; consultar refs antes de operar |
| Produção e release | 0.5.3, PR #68 integrada; tag/release `v0.5.3` no mesmo commit |
| Runtime | Spring Boot 4.1.3; bytecode Java 26; imagem/CI Temurin 27.0.1.1+4 |
| Correção de OpenSSL | `a31303a`: libcrypto3, libssl3 e openssl no mínimo 3.5.9-r2, conforme gate Docker documentado no workflow |
| CI e deploy anteriores | CI `46689738821`, diagnóstico SSH `46686697027`, implantação `46692033005` aprovados |
| Imagem liberada | `ghcr.io/gussi-byte/biblioteca@sha256:0da598e0a46956d307d0c7e0e5ebdd50798bea97350c2976c728b72a05f8bd40` |

Na liberação anterior, scan SO/JAR sem HIGH/CRITICAL e resposta HTTP completa
em /portal, /portal/bibliotecas e /portal/suporte. Essas evidências não aprovam
a árvore atual. Último Verifly da release: `20261201T161509Z-69b2d8fa`, para
a31303a; 548 casos Java, 546 aprovados/dois ignorados, 200 JavaScript.
Repositório tornado privado pelo usuário. Não mudar visibilidade ou regras.
Ngrok encerrado. Auth.env não deve ser aberto, analisado ou versionado.

### Incremento atual: Termos de Uso

- Cadastro: checkbox demonstrativo desmarcado entre confirmar senha e criar
  conta; não obrigatório, sem name e sem envio no payload.
- FAQ: acesso à mesma minuta na pergunta sobre proteção de dados.
- Metadados: fontes de 1rem; UEG somente como vínculo acadêmico; vigência
  “Em análise para 2027”. Demais dados indefinidos marcados “Em análise”.
  Box de rascunho removido pelo usuário; descrição acessível ligada à versão.
- Fragmento compartilhado com vinte tópicos do texto fornecido; versão 0.1,
  data da minuta e pendências visíveis. Revisão textual: 90 cláusulas principais, treze definições e nove referências com
  numeração 1.1, 1.2 etc., sem marcadores entre chaves. A introdução explica
  a manifestação de aceite e distingue a demonstração de assinatura contratual.
  Não é termo oficial nem certificação.
- Dialog nativo com foco, Escape, leitura por tópicos e temas claro/escuro.
  Sem JS, o documento continua na página. Nenhuma biblioteca recebe white label
  novo ou alteração de permissões.
- Nenhuma migration, rota/API ou dependência adicionada. Cadastro Google e
  local preservados; nenhum aceite é persistido em banco ou navegador.
- Futuro: revisão institucional/jurídica, dados do responsável, canais,
  privacidade/retenção, publicação versionada, aceites local/OAuth/contas
  existentes e distinção entre aviso editorial e novo aceite material.

Contrato completo no [guia frontend](frontend-e-pipeline.md#termos-de-uso-escopo-visual-de-01122026).
O plano de validação fornecido é referência de evolução, não prova de recursos
já entregues. A minuta descreve condições propostas; não afirmar que todos
os seus procedimentos já são executados pelo sistema.

### Incremento atual: Engajamento — refinamento de 03/12/2026

- Escopo: contas autenticadas, com ou sem vínculo institucional; visualizações
  públicas somente agregadas. Detalhes por 30 dias, totais por 90 dias;
  logs técnicos permanecem separados, com retenção de sete dias.
- Pacote próprio por feature, com domínio, aplicação, persistência, web e
  configuração. ColetaEngajamentoService concentra habilitação, pausa e
  tratamento de indisponibilidade; o adaptador HTTP mantém identidade e
  deduplicação, sem importar persistência. Reserva/empréstimo não importam
  Engajamento. O interceptor observa a reserva própria concluída; essa
  integração unilateral permanece explícita e coberta por teste de arquitetura.
- V17/V18 aditivas e imutáveis neste refinamento. JDBC com escrita atômica,
  índices, seis SELECTs por consulta de sete dias e descarte em lotes de até
  mil visitas e mil agregados por tabela a cada cinco minutos/inicialização.
  Atrasos têm indicador; o lote limita trabalho, não garante teto absoluto de
  espaço quando a entrada supera a capacidade de limpeza.
- Fuso America/Sao_Paulo; semana de cadastros domingo–sábado. Abas da mesma
  sessão compartilham visita; sinais aceitos em menos de 25 segundos não
  repetem a transação de atividade. Conta esperada, autenticação e CSRF
  continuam validados. Duração usa relógio do servidor e atividade com foco,
  sem somar abas inativas; o mapa usa picos amostrados a cada 30 segundos.
- Funil começa em visita autenticada, inclusive sessão existente/remember-me,
  e exige galeria → biblioteca → reserva própria concluída em ordem. Não
  apresenta recarregamento como login novo. Entradas gerais independem da
  galeria; retorno mede contas com mais de uma visita, não pessoas únicas ou
  satisfação. Faixas de referência continuam provisórias.
- Painel exige autorização global e no-store; atividade exige conta ativa,
  CSRF e conta esperada. Corpo de atividade limitado a 1 KiB antes do JSON,
  inclusive sem Content-Length. CorpoHttpLimitado também é usado pelo suporte,
  preservando seus 32 KiB e resposta 400. Sem IP, e-mail, conteúdo de formulário,
  token, query string ou URL livre nos agregados; catálogo de páginas fechado.
- Falhas DAO/transacionais pausam novas gravações por 30 segundos, sem quebrar
  página ou reserva já concluída. Atividade indisponível responde 503 sanitizado
  para o backoff do cliente; desativação/conflito responde 409. Logout simultâneo
  não gera 500. Não há fila durável: medições podem ser perdidas. Consulta e
  limpeza não dependem dessa pausa. Amostragem recria controle ausente sem
  sobrescrever o início original nem executar INSERT em cada ciclo saudável.
- JDBC tem timeout de três segundos; gravações, quatro segundos. Isso não
  limita a primeira espera por conexão nem isola o pool compartilhado. Há
  redução de tentativas repetidas, não garantia de latência sob indisponibilidade
  ou carga. Pausa/deduplicação em memória são locais à instância/sessão;
  expansão para múltiplas réplicas exige avaliação específica.
- Removido accessor sem consumidores e substituídos SELECTs integrais por
  colunas explícitas. Nenhuma dependência Maven/npm adicionada; regras de negócio,
  migrations e visual aprovado preservados neste refinamento.
- UI consulta dados reais; exemplos ficam em fixtures. Sincronizar atualiza a
  seção ativa, preserva janela/rolagem e repete a animação compartilhada;
  filtros/setas não repetem o efeito. Respeita movimento reduzido. Mobile até
  40rem usa textos curtos e mapa rolável com coluna Dia fixa. Sem medições:
  aviso claro centralizado e células visuais zero; null continua distinguível
  no contrato/dica acessível. Início/fuso não aparecem como aviso permanente.
- ENGAJAMENTO_HABILITADO, padrão true, desliga coleta após reinício, mantendo
  descarte. Workflow local preparado para V18 e backup pré-migration.
  pom permanece 0.5.3; candidata futura 0.5.4. CI remoto será disparado pela PR para develop; nenhum
  acesso/migration operacional ou deploy é parte desta preparação.

Validação local do refinamento:

| Verificação | Evidência e limite |
| --- | --- |
| Java, consolidação final | 597 casos em 106 classes: 595 aprovados, dois ignorados, zero falhas/erros nos XML finais por classe |
| Procedimento Java | Suíte completa em cópia isolada; ResourceIntegrityTest repetido (8/8) após copiar o Dockerfile omitido no preparo do ensaio. Não foi uma única execução integral verde |
| Casos ignorados | FlywayPostgresIntegrationTest e RetencaoDiarioOperacionalTest condicionais; nenhum caso novo de Engajamento ignorado na matriz PostgreSQL dirigida |
| Ensaios dirigidos | 66 casos de integração/arquitetura/suporte, 17 unitários do refinamento e última execução HTTP com dez casos; sobrepõem a suíte, não somar |
| JavaScript | 256 testes aprovados; contratos e UI existentes, sem medir navegador ou cobertura acadêmica |
| Banco | H2 e PostgreSQL 18.6 efêmero: upgrade V16→V18, transações/rollback, concorrência, retenção, lotes e fuso; PostgreSQL 16 operacional ainda depende de CI/runtime |
| Visual aprovado, etapa anterior | Chrome isolado: nove larguras de 320 a 1366 px nos dois temas, repetição dirigida e impressão; API sintética. Nenhuma nova alteração visual neste refinamento |
| Integridade | Evidência fora do Git; Auth.env e banco operacional não consultados, JaCoCo acadêmico preservado; PostgreSQL efêmero encerrado |

Evidência atual: %TEMP%\biblioteca-refino-engajamento-b94cf6ae,
com logs, cópia de fontes, Surefire e resumo-surefire-final.json. O resumo
explica a consolidação após a repetição de ResourceIntegrityTest.
Evidência anterior de UI/SQL: %TEMP%\biblioteca-engajamento-real-5779aa32.

Ensaio SQL anterior ao refinamento: 100 mil contas sintéticas, dez mil visitas
e 36.720 linhas agregadas (90 dias); seis SELECTs somaram 3,989 ms em uma
execução local. Cinco tabelas com índices: 6.438.912 bytes (~6,14 MiB), sem
índice de usuarios, WAL ou backups. Fonte: medicao-sintetica.sql/log da
evidência anterior. Não é comparação antes/depois, teste HTTP/carga ou
validação de capacidade da nova coleta em produção.

Consolidação local autorizada em 03/12: commits separados de Termos/identidade
(fc5c0b4), componentes administrativos (4c9e39a), coleta e schema (898525e),
painel real (adea951) e controle operacional de deploy (8af038c), seguidos
deste checkpoint em commit documental próprio. Hooks de integridade ativos.
Edições manuais de README.md, .gitattributes, package-info.java da raiz e
exclusão de CHANGELOG.md preservadas fora dos commits; não são parte do lote.

Correção de 04/12: 02980b5 troca Long::sum por computeIfPresent na soma de
páginas, removendo a origem dos dois avisos de nulabilidade do editor.
Compilação e dez testes HTTP aprovados em cópia isolada, sem alterar o JaCoCo
acadêmico. Evidência: warning-null-safety-20261204.log na pasta do refinamento.

Próximo checkpoint: inspeção do SHA final em clone limpo pelo adaptador Verifly,
sem backup nem alteração de gates; depois push e PR para develop. CI deve
validar PostgreSQL 16/Linux e scanners. A inspeção local não substitui esses
gates. Main, versão do POM, tag e deploy continuam inalterados nesta etapa.
Persistência de aceite dos Termos de Uso permanece em lote futuro separado.

### Validação do protótipo de Termos de Uso

| Verificação | Resultado e limite |
| --- | --- |
| Lightning CSS | build e check dos quinze bundles aprovados; somente portal/cadastro incorporam o componente |
| JavaScript | 205 testes aprovados, incluindo cinco novos do componente de leitura; Node não é navegador |
| Java | 50 testes aprovados em PortalRenderingHttpTest, FrontendArchitectureTest, ResourceIntegrityTest e PackageArchitectureTest; H2 isolado, sem importar Auth.env; não é a suíte Java completa |
| Navegador | Chrome headless, 320/375/390/768/1024/1366 px, claro/escuro; 12 combinações sem corte lateral; fechar/Escape e retorno do foco conferidos |
| Limite visual | Página sintética com fragmento/CSS/JS reais; não certifica leitor de tela, Safari/iOS ou cadastro E2E; revisão visual do usuário pendente |

Revisão de metadados em 02/12: seis testes HTTP e cinco JS do modal aprovados;
CSS recompilado/verificado e doze combinações no Chrome conferidas, incluindo
fontes de 16px e referência ARIA existente. Evidência em
`%TEMP%\biblioteca-termos-metadados-7de48ac4`, fora do Git.

Os relatórios acadêmicos anteriores não devem ser substituídos nem somados
a esta execução dirigida. Evidência temporária desta etapa em
`%TEMP%\biblioteca-termos-redacao-4250c6a0` (revisão textual) e
`%TEMP%\biblioteca-termos-da90ca1a` (protótipo inicial), fora do Git. Evidências da release anterior
em `%LOCALAPPDATA%\Biblioteca\Evidencias\release-053-20261201-849a49fc`.

### Próximo passo e riscos preservados

Revisão humana da integração de Engajamento; persistência/validação dos aceites
somente em lote posterior definido. Commits locais, push e PR para develop autorizados, sem autorização de merge
nesta etapa; main, release e deploy ficam para aprovação posterior. Preservar stash e arquivos acadêmicos.

A auditoria anterior concluiu os lotes locais principais e duas extras:
barreira Java corrigida; reconstrução histórica bare independente verificada,
sem recuperar o HEAD exato da cópia danificada nem aplicar sua diferença local.
O original permanece intocado. Auditoria de acompanhamento continua local e
ignorada, não adicionar ao índice.

Backup externo/restore operacional e papéis PostgreSQL separados ainda exigem
infraestrutura e evidência real; deploy aprovado não encerra essas pendências.
Os ensaios anteriores de escala, SQL, imagens e build são evidências históricas
de 30/11, não medições de capacidade ou benchmark de produção deste incremento.

## Produto e limites de entrega

| Contexto | Implementado | Em planejamento |
| --- | --- | --- |
| Portal público | Início, FAQ, acesso recente, galeria pública, perfil, edição de foto, suporte por e-mail e autenticação central | Transparência completa, convites e criação/aprovação de bibliotecas |
| Galeria | Busca local por nome/cidade/endereço, ordenação, 12 cards/página, modal de detalhes | Distância, agenda de funcionamento e aberto/fechado calculado |
| Administração global | Visão geral, relatórios e logs; Engajamento real em validação local | Gestão nas abas Usuários/Bibliotecas |
| Biblioteca | Catálogo, acervo, circulação, gestão de vínculos, notificações e white label | Evolução da separação institucional e eliminação dos fallbacks legados |

A aba privada não enumera bibliotecas privadas reais. Recursos indisponíveis
não devem simular autorização, horários, localização ou ações concluídas.
“Autenticado” não significa que o e-mail local foi confirmado.

## Mapa do backend

Raiz: [com.library.demo](../../src/main/java/com/library/demo).
Organização por feature; camadas usuais `dominio/aplicacao/persistencia/web`.

| Módulo | Escopo |
| --- | --- |
| `biblioteca` | Instituição, visibilidade, contexto, vínculo e relatório da rede |
| `usuario` | Identidade global, autenticação, foto e gestão |
| `catalogo` | Obra/edição e importação Open Library |
| `acervo` | Registro, exemplar, capa e compatibilidade legada |
| `emprestimo` | Empréstimo, renovação, devolução e atendimento de reserva |
| `reserva` | Solicitação e decisão administrativa |
| `notificacao` | Mensagens, eventos e lembretes agendados |
| `preferencia` | Tema e identidade institucional |
| `integracao` | Referências externas |
| `suporte` | Contato público do portal, validação, limites e adaptador SMTP |
| `observabilidade` | Metadados HTTP, diário privado e consulta |
| `engajamento` | Coleta limitada, agregados de uso, retenção e painel global |
| `compartilhado` | Exceções e contratos sem importar negócio |
| `configuracao` | Segurança, propriedades, relógio e recursos web |

Referências de classes e suas funções:
[arquitetura para desenvolvedores](../desenvolvedor/arquitetura.md).
Persistência operacional PostgreSQL; `open-in-view=false`;
Flyway comum + variante por vendor; Hibernate apenas valida.

### Limites reais da arquitetura

Entidades usam JPA, alguns serviços dependem diretamente de persistência,
e existem dependências cruzadas. A auditoria por imports explícitos encontrou
o mesmo componente cíclico de sete módulos antes/depois da atualização:
acervo, biblioteca, configuracao, emprestimo, notificacao, reserva e usuario.
Relatórios acrescentaram dependências de biblioteca para circulação.
Observabilidade depende de segurança do usuário e contratos compartilhados,
sem introduzir novo ciclo nesse levantamento.

Isso não mede reflexão nem toda dependência dinâmica. Não afirmar modularidade
somente por existir camadas. Refatorar por caso concreto, com portas/eventos
quando houver benefício; não redesenhar todo o domínio.
`GraficosRelatorioPortal` ainda calcula coordenadas SVG em DTO de aplicação:
candidato a separação futura, sem prioridade sobre correções de segurança.

## Identidade e contexto institucional

- `Usuario`: conta global.
- `VinculoUsuarioBiblioteca`: perfil e estado na instituição.
- `ContextoBibliotecaSessao`: biblioteca selecionada e validada pelo servidor.
- `Usuario.perfil` e biblioteca padrão mantêm compatibilidade; não são a
  arquitetura final desejada.

Cadastro local sempre atribui LEITOR, ignorando papel extra do cliente.
Login/cadastro local ou Google retorna ao portal com `ROLE_PORTAL`, sem
criar vínculo. Google OIDC exige identidade/e-mail verificado; login Google
não equivale a cadastro implícito.

A seleção efetiva usa POST `/bibliotecas/{slug}/acessar`, com CSRF, para
instituição pública/ativa. Visitante passa pelo cadastro/login e volta ao
portal para escolher novamente. GET legado valida/redireciona sem mutar estado.

Primeiro vínculo é LEITOR. Exceção: `ServicoVinculoBiblioteca.perfilInicial`
preserva cargo administrativo legado na biblioteca padrão quando ainda não
há vínculo. Entrar novamente não promove, rebaixa nem reativa vínculo.
Remover essa ponte exige migração/teste, não troca simples de condição.

POST `/bibliotecas/sair` preserva login/Remember-Me, troca cargos por
`ROLE_PORTAL` e conserva o último slug. POST `/logout` encerra a conta global.
Não trocar esses destinos. Administração global usa conta ativa + IDs
operacionais em `PORTAL_ADMIN_IDS`, sem herdar ADMINISTRADOR institucional.

## Gestão, circulação e dados

A gestão institucional lista apenas vínculos daquela biblioteca, inclusive
suspensos. Bibliotecário consulta histórico, envia mensagem e suspende/reativa
vínculos permitidos. Administrador pode alterar perfis, remover vínculo e
reverter alterações permitidas; preservar proteção administrativa e autoalteração.

Remoção é transacional e restrita a usuário + biblioteca: renovações,
empréstimos/reservas encerrados, histórico do alvo e vínculo.
Empréstimo ativo ou reserva pendente/aprovada bloqueia remoção.
Conta, avatar, credenciais, tokens, outras bibliotecas, notificações globais
e registros em que a pessoa atuou sobre outra são preservados.
Revalidar no DELETE; GET prévio não garante ausência de corrida.
Remoção e operações de circulação compartilham bloqueio da conta.

Suspensão local preserva login global, mas impede nova reserva, empréstimo e
renovação. Empréstimo direto ou atendimento de reserva usa disponibilidade
institucional/transação/locks; devolução preserva histórico.
A aba de devoluções filtra `[início do mês, início do próximo)` pela data
real da devolução. Não existe tarefa de apagar histórico todo mês.

Catálogo descreve obra/edição; acervo representa registro e exemplar da
instituição. Não confundir obra compartilhável com autorização sobre exemplar.
`ObraService` em compatibilidade não é sobra removível sem mapa de consumidores.

Foto é da conta global, editada somente pelo portal. Remover upload restaura
Google ou iniciais. Notificações ainda são globais, sem biblioteca_id.


Agendamentos de escala: lembretes selecionam os primeiros 100 elegíveis de cada
tipo por prazo/ID; marcador e notificação confirmam juntos. Não usar offset
sobre fila que encolhe. Expiração busca IDs de instituições por cursor crescente,
100 por consulta, e no máximo 100 reservas por transação REQUIRES_NEW por unidade;
falha não bloqueia o commit das seguintes. A chamada síncrona mantém seu contrato
integral. Limites distribuem trabalho entre ciclos; observar fila/idade dos itens.
Não confundir teste sequencial sem reenvio com garantia multirréplica.
Listagens integrais não podem ser truncadas sem adaptar filtros, totais e
paginação da interface; fetch de coleção deve usar IDs paginados antes do fetch.

## Integrações e prioridades posteriores

Open Library usa hosts fixos, timeout de conexão 3 s/leitura 8 s e intervalo
mínimo padrão 1 s. Google OIDC, fontes e recursos externos têm requisitos
próprios de privacidade e disponibilidade. Libphonenumber não verifica posse.

Grafana Cloud recebeu telemetria **local** pelo Java Agent/Alloy fora do POM.
Isso não confirma integração de produção. Não confundir relatórios de negócio,
diário técnico e observabilidade de infraestrutura.

Após mitigações: teste concorrente do primeiro vínculo, redução dos fallbacks
de contexto, confirmação de e-mail, convites privados, aprovação de bibliotecas,
E2E e avaliação de consultas da galeria (carrega coleção pública; paginação
local não limita a consulta no servidor). Novas features exigem escopo próprio.
