# Frontend e pipeline

## Fronteiras de localização

| Recurso | Compartilhado | Exclusivo |
| --- | --- | --- |
| HTML | `templates/fragments/` | `templates/<contexto>/<modulo>/` |
| CSS | `static/css/components/` | `static/css/pages/<pagina>/` |
| JS | `static/js/compartilhado/` | `static/js/<feature>/` |
| assets | URL pública estável | pasta da feature quando não compartilhado |

## HTML

O painel técnico de logs reutiliza `portal/administracao/partes/logs.html` na
central e na página própria. ES Modules exclusivos ficam em
`js/portal/administracao/logs/`; CSS BEM `ops-logs` fica em
`css/pages/portal/administracao/logs.css`, incluído no entrypoint existente.
Renderizar registros somente por `textContent`/DOM, nunca `innerHTML` ou HTML de
mensagens. JSON detalhado usa `<pre>` seguro em `<dialog>` nativo centralizado.
O modal tem descrição breve, um único botão Fechar e Copiar log. O módulo
`logs/detalhes.js` copia o texto já exibido pela Clipboard API; se indisponível
ou negada, seleciona o conteúdo para cópia manual e informa o usuário. Nunca
afirmar sucesso antes da escrita, usar HTML do registro ou fazer nova consulta
para copiar. Ignorar conclusões de cópia de uma abertura anterior do modal.

O banner reúne sincronização, impressão pelo navegador e alternância das métricas.
O botão de sincronizar pertence ao formulário por `form=`, mesmo fora dele;
preservar validação nativa e envio por Enter, sem disparar duas requisições.
Sincronizar renova todos os blocos de logs e aguarda também a consulta do gráfico
antes de liberar o botão. Na consulta padrão, avançar Fim até agora, preservando
milissegundos na requisição mesmo com exibição em segundos no campo. Se Fim foi
editado manualmente, preservar o recorte histórico; Limpar restaura o modo atual.
Sincronizar retorna o gráfico à última hora do período. Filtrar/paginar o diário
preserva a posição temporal quando as datas não mudaram.
Impressão inclui somente a página exibida e as métricas visíveis, com filtros,
data e paginação identificados; não prometer exportação do histórico completo.
O estado normal da fila não aparece como faixa; degradação e falhas continuam
visíveis. No topo ficam volume, 5xx, respostas sem erro HTTP e p95. O filtro tem
cinco campos visíveis: início, fim, nível, método HTTP e pesquisa textual maior.
Datas e seleções atualizam o diário ao mudar; texto aguarda 300 ms e cancela a
consulta anterior. Enter e sincronização continuam disponíveis; não há atualização
periódica automática. Limpar restaura o período inicial e a primeira página.
Os seletores de nível e método usam `components/seletor-portal.css`, com classe
`portal-select`. A melhoria é nativa e progressiva: `appearance: base-select`,
`::picker(select)` e `@starting-style` sob `@supports`, sem trocar o `<select>`
por widget JavaScript. Preservar nomes, valores, teclado, evento `change` e reset.
Abertura com deslize/fade de 180 ms e seta animada; desativar movimento por
`prefers-reduced-motion`. Navegadores sem suporte mantêm o seletor convencional.
Referência: [seletores personalizáveis na MDN](https://developer.mozilla.org/en-US/docs/Learn_web_development/Extensions/Forms/Customizable_select).
O diário vem imediatamente após o filtro; gráficos e códigos recorrentes vêm
depois, separados por “Resumo dos logs”. O servidor pagina o diário em vinte
registros; a mudança de página não altera os totais do período.
O detalhamento agregado de média/4xx e o rodapé extenso foram removidos
da interface; a API mantém esses dados e os filtros avançados por compatibilidade.
Não misturar WARN de login 302 com contagem 4xx. O filtro de método é exato e
validado; a pesquisa abrange rota, código, ID, origem, descrição, método e status.
O p95 acompanha número de medições, sem aviso de amostra pequena ou botão de
ampliar período. A consulta inicial começa à meia-noite local. Tags centralizadas
mostram “Do dia” somente nesse recorte do dia atual; outros filtros mostram
“Período selecionado”. Não chamar um intervalo arbitrário de “hoje”. Cada card
tem SVG decorativo próprio e números ampliados, com adaptação no mobile.

O gráfico temporal mostra até uma hora e abre no fim das datas consultadas.
Setas deslocam essa janela até os limites do filtro; não mudam o diário ou os
indicadores. `intervalo-grafico.js` limita a navegação e calcula a escala inteira;
`grafico.js` desenha grade, eixos, marcadores e consulta o mesmo endpoint protegido
quando precisa de agregação para uma janela menor. Não recortar os 24 pontos do
dia para fingir precisão de uma hora. Consultas anteriores são canceladas e
respostas atrasadas ignoradas; não há polling. O horário é local, e cada ponto
soma os eventos do intervalo agregado pelo servidor. Não há legenda textual
adicional abaixo do gráfico sobre a duração dos pontos. A linha 5xx é parte
do total, diferenciada também por tracejado. `ResizeObserver` adapta a largura
e reduz a quantidade de horários no mobile, sem novas consultas. O eixo vertical
usa teto mínimo de vinte requisições (marcas 0, 5, 10, 15 e 20), ampliando se os
dados excederem esse valor, sem truncar picos. A impressão inclui o intervalo
efetivamente exibido no gráfico.

Durante consultas, manter o SVG anterior visível dentro de uma área de altura
estável (15 rem). Carregamento, erro e ausência de eventos usam aviso sobreposto
nessa área, sem inserir/remover altura no fluxo da página. O período exibido
acompanha o último desenho concluído, inclusive durante redimensionamento;
não redesenhar dados antigos com as datas de uma consulta ainda pendente.
O marcador do período usa fundo escuro, texto claro e altura mínima reservada.

Nas páginas administrativas, `componentes/voltar-ao-topo.js` cria um único botão
circular fixo, fora dos painéis animados. Aparece somente após iniciar a rolagem
e quando faltam até 240 px para o fim da página. Recalcular no scroll passivo,
redimensionamento e mudanças de altura do conteúdo, com `ResizeObserver`.
Manter nome acessível e foco devolvido ao título principal ao ativar.
Usa rolagem suave, imediata sob movimento reduzido; CSS compartilhado reserva
as áreas seguras do mobile e oculta o controle na impressão.

A classificação mostra quantidade, participação e exemplos por nível: DEBUG
para GET/HEAD concluídos; INFO para outros métodos concluídos; WARN para 4xx e
falhas de autenticação, inclusive com redirecionamento; ERROR para 5xx. HTTP 200
não é falha. O resumo final usa até cinco grupos WARN/ERROR por nível, código,
classe de origem, método, rota e status. Priorizar ERROR; em cada nível, ordenar
pela última ocorrência e usar quantidade como desempate. Incluir WARN de login
com 302; não chamar isso de HTTP 5xx. `ResumoFalhasLogs` fornece contagem, primeira
data e evento completo mais recente por grupo; `logs/recorrencias.js` exibe esses
dados em cards de largura completa e abre o mesmo modal para a última ocorrência.
Os agrupamentos usam o período, independentemente dos filtros da lista e da
paginação do diário. O estado vazio descreve ausência de registros nesse período, sem
afirmar ausência de falhas em todo o sistema ou disponibilidade externa.
Exibir Traceid em campo próprio, na coluna acima do tempo da última resposta
no desktop; manter os quatro campos inferiores alinhados na mesma linha.
Usar o `traceId` válido da última
ocorrência; se ausente ou inválido, mostrar o texto “Null”, sem inventar identificador.

Tooltips da navegação têm altura mínima e alinhamento central, sem alterar o
alvo do mouse. A seta do perfil aponta à direita fechado e para baixo aberto,
com transição CSS; manter oculta no mobile e respeitar movimento reduzido.

`componentes/animacao-abas.js` anima blocos das abas administrativas via Web
Animations: 380 ms, deslocamento vertical de 16 px e atraso progressivo limitado.
Cancelar animações de abas ocultadas, respeitar `prefers-reduced-motion` e não
reiniciar a entrada ao filtrar/atualizar logs. Usar preenchimento `backwards`
para não manter estilos artificiais depois da animação. Não animar cada ícone
isoladamente nem alterar a altura do layout durante a transição.

Erros do backend podem usar `application/problem+json`. O cliente compartilhado
reconhece `+json`, lê `detail` e preserva a prioridade de `mensagem` legada.

Raiz permitida:

```text
templates/
├── portal/
│   ├── inicio.html
│   └── autenticacao/
├── biblioteca/
│   ├── inicio.html
│   ├── acervo/
│   ├── circulacao/
│   └── usuario/
└── fragments/
```

Regras:

- não criar HTML solto na raiz;
- shell pertence ao contexto e ao módulo funcional;
- parte exclusiva fica em `partes/` junto ao shell;
- `fragments/` exige reutilização entre páginas;
- `fragments/portal/` contém o cabeçalho e o rodapé compartilhados do portal;
- view names Spring usam caminho sem `.html`;
- preservar IDs, names, `data-*`, ARIA, `th:*`, `sec:*`, forms e CSRF;
- URLs HTTP não precisam acompanhar o caminho físico do template.

Ao mover template:

1. mover com histórico Git;
2. atualizar view name;
3. atualizar `th:replace`/`th:insert`;
4. atualizar testes que leem arquivo diretamente;
5. executar `FrontendArchitectureTest`, `ResourceIntegrityTest` e smoke;
6. validar visualmente.

## JavaScript ES Modules

```text
js/<feature>/
├── orquestrador.js
├── api/
├── regras/
└── componentes/
```

- `api`: fetch, contrato e tradução de erro;
- `regras`: funções determinísticas sem DOM/rede;
- `componentes`: estado e interação local;
- orquestrador: composição, preferencialmente sem transporte;
- `compartilhado`: somente consumo por múltiplas features.

Evitar handler inline, `window.foo`, DOM em regra pura e dependência de
`compartilhado` para uma feature concreta. Imports relativos devem resolver com
extensão `.js`.

## CSS

Responsabilidades oficiais:

- Lightning CSS: bundling, minificação e compatibilidade;
- BEM: classes novas;
- SMACSS: base, layout, componente, estado e tema;
- ITCSS: ordem de especificidade e cascata;
- CSS Modules: desabilitado.

`entries/<pagina>.css` contém imports em ordem contratual. `bundles/*.min.css`
é saída descartável, ignorada pelo Git. `theme.css` fica depois do bundle para
white label e não recebe estrutura.

Não mover `url()` sem confirmar resolução após bundling. Componentes compostos
podem usar diretório; singleton permanece arquivo.

Login e cadastro compartilham `components/autenticacao/foundation.css` e
`institutional-panel.css`. As duas entradas importam essa base nas mesmas
posições originais; os estilos específicos continuam em `pages/login` e
`pages/cadastro`. Não recriar cópias por página. A extração preservou os dois
bundles byte a byte, verificada por SHA-256.

## Portal versus biblioteca

- portal e autenticação usam paleta e marca neutras;
- biblioteca usa `theme.css` e identidade resolvida no servidor;
- nunca carregar `configuracaoVisual`/`identidadeVisual` no login central;
- navegação institucional aponta para `/inicio`, não para `/`;
- somente o fluxo explícito de retorno deve levar ao portal.

A galeria fica em `/portal/bibliotecas`, com template em
`portal/bibliotecas/galeria.html`, entrada `entries/galeria.css` e módulos
JavaScript sob `portal/`. A navegação “Bibliotecas” e o CTA do portal apontam
para essa rota. Busca, cidade, bairro/endereço, ordenação por nome e paginação usam
dados públicos reais. Detalhes abrem em `dialog` nativo; a entrada continua por
POST com CSRF e validação da conta no servidor. A aba “Privadas” é a estrutura
visual para futura publicação explícita de metadados, sem expor os registros
`PRIVADA` atuais. Os filtros ficam sempre visíveis, e o contador de bibliotecas
encontradas acompanha os resultados. Cards e modais não exibem quantidade de
obras. O funcionamento aparece como “Horário não informado” até haver horários
cadastrados. Distância, dias, períodos e “Aberta agora” são opções futuras,
desativadas, e não podem simular informações de funcionamento.

A paginação local usa 12 bibliotecas por página. Exibir `1 de 1` quando houver
uma única página, desativar setas nos limites e ocultar o controle quando não
houver resultados. Busca e filtros retornam à primeira página; a regra pura
também limita páginas fora do intervalo. Isso limita os cards exibidos, não a
quantidade carregada do servidor: paginação HTTP fica para evolução posterior.

O fundo da busca usa `img/galeria-fundo-busca.svg`, derivado dos azulejos do
banner: quadrados de 34 unidades, preenchimento `#8b7a9b` a 7% e traços a 13%.
Distribuição determinística em uma matriz repetida de 1440 × 1020 unidades,
com seis desenhos distintos por matriz, escalas entre 0.65 e 1.15 e posições
deslocadas para ampliar os espaços vazios. Preservar menor opacidade nos grupos
centrais e degradês leves; não gerar posições aleatórias a cada renderização.
Alguns grupos usam variações em L/degrau e peças com degradê grafite (até 20%
de opacidade), brilho de borda e sombra curta. Aplicar relevo pontualmente;
os demais grupos mantêm o desenho simples e as cores do banner.

### Responsividade da galeria

No lote de 09/11/2026, até `40rem`, busca e cidade ficam no painel reduzido.
O botão “Filtros” abre `galleryFilterDialog`, dialog nativo centralizado, com
bairro/endereço e opções futuras desativadas. `filtros-responsivos-galeria.js`
move os mesmos elementos para o dialog e os devolve ao painel no desktop:
não duplicar campos, IDs, valores ou listeners. Filtros continuam instantâneos;
Escape, fechar e “Ver resultados” encerram o dialog e restauram o foco.
Mudança de viewport também fecha o modal e preserva os valores.

`exibicao-galeria.js` oferece “Completo” e “Compacto”, sem persistência de
preferência por enquanto. Compacto reduz foto, descrição e espaçamento;
informações completas permanecem no modal e o POST de entrada não muda.
Apresentação fica em `pages/galeria/presentation.css`, após os ajustes responsivos.

`pages/galeria/responsive.css` concentra os ajustes do protótipo, carregados
depois dos componentes. Não alterar o breakpoint global do portal para corrigir
uma necessidade exclusiva da galeria: usar o escopo `.gallery-page`.

- Breakpoints em `rem`: 70 (título intermediário), 62.5 (duas colunas),
  56.25 (foto abaixo do texto), 42.5 (cabeçalho compacto), 40 (uma coluna),
  30 (navegação em segunda linha), 23 (busca empilhada).
- Na fonte padrão de 16px, equivalem a 1120, 1000, 900, 680, 640, 480 e
  368px. O navegador interpreta `rem` nas media queries pela fonte inicial;
  não presumir equivalência fixa se a preferência de fonte for alterada.
- Usar `rem` para tipografia e espaçamentos adaptáveis; `%`, `fr`, `clamp()`
  e limites de largura para layout. Bordas, sombras e detalhes podem usar `px`.
  Não converter medidas legadas apenas por uniformidade.
- Campos editáveis usam pelo menos `1rem` no mobile; controles principais
  têm altura mínima de `2.75rem`. Não bloquear zoom no viewport.
- Manter navegação, fechamento do modal e foco visível acessíveis; permitir
  quebra de títulos, contador e paginação. Cards filtrados aparecem sem fade-in.
- Validar manualmente em 320, 375, 640, 768, 1024 e 1440px, incluindo fonte
  ampliada, zoom de 200%, textos longos, modal aberto e movimento reduzido.
  Build e testes de arquitetura não certificam o resultado visual.

Changelog é exibido somente na página inicial do portal, com paleta neutra e
controle por versão no navegador (`portal.changelog.ultima-versao`). A versão
do modal e da tag do rodapé vem de `biblioteca.versao`, preenchida pelo Maven;
`AtributosGlobaisAplicacao` fornece esse metadado sem consultar preferências
institucionais. Não duplicar uma versão fixa em templates ou JavaScript.

## Build e testes

### Perfil na navbar do portal

Início e galeria usam `fragments/portal/perfil.html` pelo cabeçalho compartilhado.
`usuarioLogado` e `fotoPerfilUrlResolvida` vêm da resolução existente da conta
local/OAuth; não buscar identidade por JavaScript nem reutilizar cargos
institucionais como permissão global. Visitantes mantêm o CTA de cadastro.
O painel mostra nome/e-mail e logout POST com CSRF, sem selecionar biblioteca.
O perfil institucional em `/perfil` não é apresentado como perfil central.

`compartilhado/componentes/avatar.js` concentra o fallback da biblioteca e do
portal, reutilizando `obterIniciais`. O portal exibe até duas iniciais e trata
imagem ausente, erro e imagem já carregada. O menu usa `details/summary` nativo,
fechamento por Escape/clique externo/saída do foco e CSS neutro em `profile.css`.
No mobile o nome é compacto/oculto, mantendo avatar e identificação acessível.

O editor usa `atualizarAvatar` do mesmo componente para trocar/remover fotos.
Listeners são registrados uma vez por contêiner, com estado em `WeakMap`;
não repetir handlers de load/error dentro do editor. Ao trocar o nome, atualizar
também o fallback para que uma reinicialização não restaure iniciais antigas.
Revisar visualmente início e galeria com nomes longos, zoom e teclado.

A edição de foto é exclusiva da identidade central no portal. O painel da conta
usa foto/câmera à esquerda e dados à direita; o perfil institucional apenas exibe
a imagem e informa sua origem. Não reintroduzir botão, input, script ou modal de
edição na biblioteca. O recorte existente foi movido para
`usuario/componentes/editor-avatar.js`, com regras/imagem compartilhadas;
template `fragments/portal/editor-avatar.html` e CSS `pages/portal/avatar-editor.css`.
Início e galeria incluem o editor somente para contas autenticadas. Cropper.js
continua vindo do WebJar existente, sem CDN ou nova dependência. O editor usa
dialog nativo, Escape/foco, preview circular, liberação de Object URLs e timeout.

GET/PUT/DELETE `/api/usuarios/me/foto` operam sobre a conta autenticada e retornam
`FotoPerfilResponse`, sem consultar/criar vínculo institucional. PUT/DELETE
continuam exigindo CSRF e o serviço normaliza o upload; GET fornece metadados
mínimos para remoção/fallback Google. O token do cliente vem dos `data-csrf-*`
do dialog. Não reaproveitar `/api/usuarios/me` institucional para inicializar o editor.

Nos cabeçalhos desktop/mobile e sidebar da biblioteca, “Voltar ao portal” envia
POST para `/bibliotecas/sair`: preserva o login e retira cargos institucionais.
No perfil do portal, “Sair da conta” envia POST a `/logout` e encerra a sessão.
Ambos mantêm CSRF. Não trocar esses destinos entre si. Login local e Google
normal voltam ao portal; não redirecionar automaticamente à última instituição.

Na gestão institucional o texto da ação é “Remover vínculo”, nunca “Excluir
conta”. A confirmação explica remoção permanente do histórico local encerrado
e preservação da identidade global. O contrato HTTP DELETE existente permanece,
mas sua semântica agora é institucional; não solicitar nem executar remoção global.

```powershell
npm ci
npm run build:css
npm run check:css
npm run test:js
mvn.cmd "-Dtest=FrontendArchitectureTest,ResourceIntegrityTest" test
```

Testes arquiteturais protegem cascata, consumo de bundle, resolução de imports,
localização de templates e integridade de recursos. Eles não substituem revisão
visual, acessibilidade ou teste real do navegador.

Templates extensos com POST e CSRF precisam também de regressão HTTP em
container real, sem sessão/cookies prévios. Usar `PortalRenderingHttpTest`
para conferir recebimento integral do documento e funcionamento do token.
Status 200 ou renderização parcial em MockMvc não provam integridade da
transferência. Materializar CSRF antes da renderização quando o primeiro
formulário aparece após o buffer de resposta; não contornar desativando CSRF.

## Checklist visual

O cabeçalho mobile do portal compartilha `navegacao.html` entre início e galeria:
links comuns para desktop/menu, dialog lateral nativo e controlador ES em
`portal/componentes/menu-portal.js`. Até `42.5rem`, o menu substitui os links
da navbar. Escape, botão fechar, clique externo e escolha de link encerram o
dialog; retorno ao desktop também libera a rolagem. Preservar foco, ARIA,
`safe-area-inset` e movimento reduzido. Não reaproveitar estilos institucionais.

No mobile, o gatilho do perfil mostra somente o avatar. O cartão da conta no
menu lateral reutiliza o fragmento de avatar e abre o mesmo painel da navbar
após fechar o dialog, com transferência de foco; não aponta a `/perfil` de uma
instituição. A engrenagem é uma preparação desativada (“Em breve”): navbar acima
de `42.5rem`, seção Preferências do menu abaixo disso. Não simular salvamento
ou abrir modal inexistente.

No mobile o showcase usa área quadrada adaptável em vez de altura fixa de 310px,
com cabeçalho e legenda no fluxo. FAQ usa alinhamento à esquerda, fonte de 1rem
e entrelinha ampliada. Card recente usa ações com largura igual. Rodapé fica em
coluna, com crédito e marca UEG compactos; manter o link da instituição acessível.

- desktop, tablet e mobile;
- foco visível, teclado e ordem de tabulação;
- contraste e tema padrão/white label;
- loader encerrado em navegação inválida;
- dialogs com foco, fechamento e mensagens claras;
- imagens ausentes ou quebradas com fallback;
- animações respeitando `prefers-reduced-motion`;
- nenhum conteúdo escapando do container.

## Assets e conteúdo gerado

O relatório administrativo usa `entries/relatorios-portal.css` (14º bundle),
compartilhado com a central em `portal/administracao/inicio.html`. A central
tem identidade própria, navegação por abas locais e resumo. O componente
`abas-administracao.js` alterna painéis com `hidden`, `aria-selected` e foco
roving (setas, Home/End); não busca HTML nem muda a URL. Usuários, Bibliotecas
e Feedback mostram somente conteúdo em preparação. O resumo de Relatórios
abre na mesma página; a URL antiga do relatório completo permanece disponível.
Logo fornecida pelo usuário em `img/portal-administracao.png`, preservada sem
recompressão e com transparência original. Não aplicar `mix-blend-mode: screen`
à imagem atual: ele apaga sombras que definem o relevo. O fundo usa gradientes
e SVG decorativo. O banner foi simplificado para “Painel administrativo”, com
retorno na base esquerda e última consulta em texto simples. A ilustração
flutua em ciclo CSS de oito segundos, respeitando `prefers-reduced-motion`.
O botão de pausa e seus listeners foram removidos a pedido do usuário.
Ornamentos tecnológicos ficam somente no SVG de fundo, atrás do conteúdo,
com máscara nas bordas para não competir com título e imagem. Não colocar
cards de ícones sobre a ilustração. Não há polling nem animação por JS.
Os gráficos ficam em `portal/administracao/partes/graficos.html`, reutilizados
nas duas páginas sem duplicar IDs dentro do mesmo documento. Os estilos da
central ficam em `pages/portal/administracao/central.css`, após os do relatório,
restritos a `.admin-hub`/`.admin-page`. Ambos respeitam a mesma autorização.
O bundle continua
com shell compartilhado do portal e estilos específicos em
`pages/portal/administracao`. O orquestrador ES reutiliza menu/perfil; não
introduz dependência de gráficos. SVGs são gerados a partir de números agregados,
com título/descrição e valores textuais. A série de cadastros cobre seis meses,
preenche lacunas com zero e usa escala positiva mínima de 1. A distribuição
representa somente bibliotecas ativas públicas/privadas. Sem base, omitir o
gráfico de distribuição e explicar o estado vazio.

Taxas: `parte / total × 100`, uma casa decimal, arredondamento HALF_UP;
denominador zero mostra 0,0% com aviso. Não criar taxas de devolução usando
empréstimos de outro período nem boxplots sem distribuição adequada.
`ConsultaRelatorioPortal` faz seis consultas agregadas por atualização, sem
listas de entidades, polling ou histórico ilimitado no navegador. Grandes
volumes ainda exigirão análise de planos de execução e índices; esta estrutura
não demonstra desempenho de produção. Período usa datas locais do servidor,
intervalo fechado no início e aberto no mês seguinte. Situações atuais
independem do mês selecionado e são identificadas como tal na interface.

Preservar URLs públicas de `img`, `images`, `assets` e `uploads`. Imagem nova
deve ter origem conhecida, tamanho apropriado e alternativa acessível. Bundles,
`node_modules`, relatórios e outputs não são fonte e não entram no Git.
