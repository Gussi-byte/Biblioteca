# Frontend e pipeline de assets

Contratos de implementação; instalação em [Guia Dev](../desenvolvedor/Guia_Dev.md),
publicação em [workflow](workflow-qualidade-git.md).

## Estrutura e fronteiras

| Recurso | Compartilhado | Específico |
| --- | --- | --- |
| HTML | `templates/fragments/` | `templates/<contexto>/<modulo>/` |
| JavaScript | `static/js/compartilhado/` | `static/js/<feature>/` |
| CSS | `static/css/components/` | `static/css/pages/<pagina>/` |
| Assets | URL pública estável | Pasta funcional quando não compartilhado |

Contextos HTML: `portal` e `biblioteca`; não criar HTML na raiz.
Shells de rota pertencem ao módulo; partes exclusivas em `partes/` ao lado.
`fragments/` exige reutilização real, não é depósito de recortes.

Mover HTML exige atualizar view name, th:replace/insert, consumidores e testes;
URLs HTTP não precisam mudar. Preservar IDs, names, data-*, ARIA, th:*, sec:*,
forms e token CSRF. Nunca desabilitar segurança para contornar renderização.

O fragmento `fragments/portal/aparencia :: inicializacao` materializa
`_csrf.token` no head com `fragments/security :: csrf`, inclusive em login e
cadastro. Não duplicar essas metas. A criação tardia da sessão, durante um formulário
após o envio parcial de HTML, pode truncar a resposta. Preservar esse início
antecipado e o teste HTTP real de primeira visita sem cookies.

## ES Modules e erros

Separar transporte (`api`), regras determinísticas sem DOM/rede (`regras`),
interações (`componentes`) e inicialização/orquestração.
Imports relativos resolvem com extensão `.js`.
Evitar handlers inline, globais e dependência de compartilhado para feature concreta.

Cliente HTTP deve aceitar `application/problem+json`, ler detail e preservar
prioridade da extensão legada mensagem. Usar CSRF para mutações; não interpretar
401/403 como sucesso. Dados dinâmicos entram por textContent/DOM seguro.

### Central de notificações

- `notificacao/componentes/painel-notificacoes.js` coordena estado/ações; `apresentacao-notificacoes.js` monta DOM seguro e `atualizacao-notificacoes.js` controla o polling. Manter esses módulos no mesmo lote ao mover seus imports.
- Inicialização é única por elemento. Preservar os seletores/data-*, classes BEM e callbacks; não publicar a API em window.
- GETs capturam a revisão das mutações e a ordem do contador. Não aplicar uma resposta anterior a uma leitura/exclusão confirmada; o backend continua autorizando cada comando.
- Aba oculta e pagehide suspendem o timer. visibilitychange/pageshow retomam uma vez, inclusive pelo histórico do navegador. Isso não implementa descarte de uma futura SPA.
- `destinoSeguro` rejeita esquemas, dupla barra, barra invertida e controles; manter consulta/fragmento dos caminhos internos legítimos. Produtores atuais têm links fixos.
- A suíte `notificacao/painel-notificacoes.test.js` controla DOM/rede/timers. Distinguir essa evidência da comparação adicional em Edge registrada na auditoria; não chamar a fixture de E2E Spring.

### Organização dos testes ES

`src/test/js/<feature>/` acompanha os módulos de produção; utilitários de teste
reutilizados ficam em `src/test/js/suporte/`. Usar `.test.js` somente para suítes:
o comando oficial `node --test "src/test/js/**/*.test.js"` faz descoberta recursiva
também no CI. Não reintroduzir a lista manual de arquivos no `package.json`.

Separar transporte, regras e componentes quando houver responsabilidades
distintas; não importar uma suíte em outra. Nos logs, separar painel, gráfico,
intervalos, formatação, ações, detalhes e armazenamento. Helpers compartilhados
preparam/restauram o ambiente; as asserções permanecem no cenário correspondente.
Casos que substituem `fetch`, `document` ou `window` não devem rodar de forma
concorrente dentro do mesmo processo; a descoberta padrão isola os arquivos.
Comentários devem explicar intenção, isolamento e efeitos esperados. Uma inspeção
de texto-fonte ou um DOM simulado deve ser identificada como tal, sem descrição de E2E.

Movimentar suítes exige corrigir imports e caminhos de `new URL`/templates,
conferir consumidores e comparar casos executados antes/depois. Preservar nomes
e asserções durante refatoração mecânica; não atualizar relatórios históricos
para fingir que foram executados na nova estrutura.

## CSS: convenções oficiais

1. Lightning CSS compila, agrupa, minifica e transforma compatibilidade.
2. BEM é preferencial para novos componentes; preservar classes legadas.
3. SMACSS separa base, layout, componente, estado e tema.
4. ITCSS orienta cascata/especificidade sem impor sete camadas.
5. CSS Modules permanece desabilitado.

[entries](../../src/main/resources/static/css/entries) define imports na ordem
contratual. Bundles são gerados, ignorados e nunca editados.
Ao extrair fragmentos, preserve cascata e verifique `url()` de imagem/fonte
depois do bundling. Não empilhar overrides só para corrigir a regra anterior.

`theme.css` vem depois do bundle **nas bibliotecas** para aplicar white label,
sem receber estrutura. Portal/login/cadastro não carregam identidade ou
configuração visual institucional. Autenticação compartilha
`components/autenticacao/foundation.css` e `institutional-panel.css`;
manter a ordem em ambas as entradas e estilos exclusivos em pages.

`build:css` e `check:css` são comandados por
[scripts/build-css.mjs](../../scripts/build-css.mjs), com Lightning CSS como
devDependency. Maven não compila CSS; Docker/Actions o fazem antes do pacote.
Não adicionar bundler concorrente ou dependência de runtime por conveniência.

## Navegação, perfil e imagem

- Cabeçalho/rodapé compartilhados em `fragments/portal/`.
- Navegação institucional aponta para `/inicio`, não para a raiz do portal.
- Menu mobile usa dialog nativo, Escape, fechamento externo, restauração de
  foco e liberação da rolagem ao voltar ao desktop.
- Tooltips/expansões não devem deslocar o alvo sob o mouse.
- Perfil usa identidade local/OAuth resolvida no servidor; não consultar
  permissões por JS nem usar cargo institucional como administração global.
- Avatar compartilhado trata imagem ausente/carregada/erro e até duas iniciais.
  Registrar handlers uma vez, liberar Object URLs e ignorar respostas antigas.
- Foto é editada apenas no portal. GET/PUT/DELETE `/api/usuarios/me/foto`
  usa identidade da sessão, retorna FotoPerfilResponse e não exige/cria vínculo.
- Editor avatar reutiliza Cropper.js do WebJar, dialog, foco e CSRF data-*.
  O perfil institucional somente exibe a imagem.
- “Voltar ao portal” usa POST `/bibliotecas/sair`; logout global POST `/logout`.

A engrenagem é preparação indisponível. Não simular configurações salvas.
Versão vem de biblioteca.versao filtrada pelo Maven e de
AtributosGlobaisAplicacao; não fixar versão em JS/HTML.

### Gestão institucional de usuários

`users-workspace` é o contêiner nomeado `users-directory`. Na faixa intermediária,
`user-row__header` agrupa identidade e ações; `user-row__details` alinha perfil,
acesso e data em três colunas, com divisor e fundo institucional suave.
A partir de 64rem úteis, os agrupadores usam `display: contents` e os cinco
campos ficam na mesma linha. Até 32rem úteis, o mobile usa uma ficha contínua:
rótulos à esquerda, valores à direita, sem bordas individuais em cargo/data
somente leitura. O seletor editável ocupa uma linha completa e mantém 44px
de alvo. Identidade vem primeiro, ficha depois e ações ocupam o rodapé inteiro;
o menu abre para cima dentro da largura do card. Rótulos e controles mantêm
alinhamento e os estilos de laptop/desktop permanecem independentes.
Manter `minmax(0, ...)`/`min-width: 0`, os mesmos controles e handlers,
sem duplicar ações ou ocultar overflow como remendo. A ordem do DOM mantém
cabeçalho, dados e histórico; o histórico segue atravessando o card inteiro.
Na composição intermediária (mais de 32rem e menos de 64rem úteis), ocultar
somente a explicação positiva de circulação liberada; a ficha mobile também
dispensa essa repetição. O estado Ativo permanece; avisos de suspensão ou
conta desativada continuam visíveis.
Menus de ações se abrem alinhados à direita; no mobile mantêm largura útil
e alvos de pelo menos 44px, sem caber apenas na largura do botão.

Os quatro atalhos de ícone do cabeçalho institucional usam `data-tooltip`
e `components/header/tooltips.css`, compilado no entry header. A dica fica
fora do fluxo, aparece no hover e foco visível, respeita movimento reduzido
e consome `theme-primary-dark`/`theme-on-primary`. O último atalho alinha a
dica à direita para evitar corte na borda. Os nomes ARIA e a autorização
Thymeleaf permanecem; notificações abertas ocultam a dica para não cobrir o painel.

## Aparência do portal

O modo claro/escuro abrange início, galeria, login, cadastro e administração
do portal. Bibliotecas não carregam esse componente nem consomem sua escolha.
Todas as páginas completas do portal, incluindo suporte, recebem `data-portal` no elemento `html`
e o fragmento `fragments/portal/aparencia :: inicializacao` no início do head,
antes dos estilos. Não marcar partes ou shells institucionais.

`js/portal/tema-inicial.js` é uma exceção pequena e intencional ao carregamento
ES Module: script externo clássico, síncrono e sem dependências que aplica
`data-portal-theme` antes do primeiro desenho. Não adicionar rede, regras de
negócio ou globais nesse bootstrap. O controle interativo continua ES Module
em `portal/componentes/tema-portal.js`, com inicialização idempotente.

Visitante usa `portal-tema` no localStorage; conta autenticada usa a preferência
persistida por usuário, aceita somente `light`/`dark`. O servidor inclui dono e
preferência no script externo de bootstrap por data-*, sem JS inline. Sem
preferência da conta, seguir o sistema; não importar automaticamente a escolha
do visitante. Isso evita herdar a aparência de outra pessoa num computador comum.

GET/PUT `/api/usuarios/me/tema-portal` usam sessão e respostas no-store. PUT
exige CSRF e `X-Portal-Conta` igual à identidade atual; o cabeçalho detecta aba
antiga, nunca escolhe o usuário a alterar. Transportes ficam em `usuario/api`.
Cliques têm resposta visual imediata e gravações sequenciais; falha informa
que a escolha não foi salva. Não redirecionar a página em falhas de sincronização.
Cache `portal-tema:conta:<id>` só é publicado depois de gravação confirmada.
Abas sincronizam a mesma conta por storage; outras contas/chave visitante são
ignoradas. Foco, retorno de aba e pageshow persistido consultam o servidor para contas
autenticadas e releem a chave única do navegador para visitantes, sem polling
ou push entre dispositivos. Respostas atrasadas não vencem cliques.
Ao adicionar uma página, incluí-la em PAGINAS_PORTAL de AtributosGlobaisUsuario
para entregar a preferência da conta ao bootstrap antes do primeiro desenho.

Armazenamento negado não pode bloquear a tela nem a gravação no servidor.
Sem JS, manter tema claro e botão oculto. Nenhuma aparência altera a sessão,
os cargos, os vínculos ou a configuração white label das bibliotecas.

`css/components/portal-theme.css` reúne tokens e o botão BEM. As entradas
importam depois as variações necessárias de `portal-theme/`: `shared` para
cabeçalho/avatar, `public` para início/galeria, `admin` para administração e
`auth` para autenticação. Preservar ordem/especificidade perante
`portal-auth-theme.css`; não carregar todos os contextos em cada bundle.

Nos dois temas de login/cadastro, `auth.css` harmoniza `:autofill` e
`:-webkit-autofill` com o fundo do wrapper e seu foco, preservando texto,
cursor e preenchimento automático. Manter o inset do autofill também no tema
claro, com a mesma duração/curva da transição do fundo; removê-lo ao trocar
o tema produz flash dividido entre ícone e texto. Ambos respeitam movimento
reduzido. Não desativar autocomplete nem usar transições artificialmente
longas para ocultar o estilo do navegador.

Variantes escuras ficam em `@media screen`, sob
`:root[data-portal][data-portal-theme="dark"]`, preservando a impressão clara.
Tratar fundos, ornamentos SVG e cores semânticas por componente; não inverter
fotos/logotipos globalmente. Revisar textos secundários, gráficos, campos,
erros, foco, estados selecionados e o editor de avatar em ambos os temas.
O botão usa nome acessível estável, `aria-pressed` e tooltip da próxima ação,
exibido no hover/foco sem alterar o tamanho do alvo.
No celular, acesso mantém texto curto e o menu oferece o controle rotulado.

Login/cadastro recebem fundo grafite e halo discreto apenas em modo escuro
e layout de duas colunas (acima de 820 px), em `portal-theme/auth.css`.
Preservar o fundo responsivo e a aparência clara ao ajustar essa iluminação.

## Galeria e componentes públicos

`portal/bibliotecas/galeria.html` usa entry galeria e módulos da feature.
Somente públicas ativas; filtros de texto/cidade/endereço e ordenação com
paginação local de 12 cards. Privadas são uma aba explicativa, não enumeração.

Distância/dias/períodos/aberta agora permanecem indisponíveis até existir dado
e regra de cálculo. Modal mostra endereço/cidade/país/status sem inventar status.
No mobile, busca principal fica acessível e filtros secundários em modal
centralizado; apresentação compacta não muda autorização.

O modo compacto apresenta uma lista horizontal no desktop: miniatura,
informações e ações em colunas. No mobile, miniatura ao lado do nome/status
e ações abaixo; a descrição fica disponível no modal de detalhes. Reutilizar
os mesmos cards, formulários e atributos de seleção; não duplicar dados ou
reduzir os alvos das ações de cada card abaixo de 44 px para ganhar densidade.
Exibição é alternada por um interruptor (`data-gallery-layout-toggle`), com
dois ícones visíveis e indicador deslizante. Preservar `role="switch"`, nome
estável, `aria-checked` e dica da próxima ação sincronizados com a grade.
O controle tem altura de 36 px; não duplicar os formulários ou os cards.
Ao adaptar SVGs ao tema, preservar `fill="none"` nos grupos de caminhos
abertos: preenchê-los fecha as formas implicitamente e cria triângulos.

FAQ deve começar fechado. Carrossel, ornamentos, cartões e CTA respeitam
contraste, espaço, nome acessível e movimento reduzido. SVG decorativo não
recebe foco nem substitui informação textual.

## Administração e relatórios

Central `portal/administracao/inicio.html` e relatório completo permanecem
rotas válidas. O fragmento de gráficos é compartilhado, sem IDs duplicados.
Abas locais alternam hidden/aria-selected/foco roving com setas/Home/End;
não buscam HTML nem redirecionam. Usuários/Bibliotecas/Feedback são placeholders.

Estilos admin-hub/admin-page são específicos, no entry relatorios-portal.
Animação de entrada ocorre ao mudar de aba, não ao filtrar logs:
Web Animations, cancelamento ao ocultar, movimento reduzido e sem salto de altura.
Imagem administrativa preserva sombras/transparência; não usar screen que
apague relevo. SVG tecnológico fica ao fundo sem sobrepor o conteúdo.

Gráficos agregados têm título/descrição, valores em texto e estado vazio.
Cadastros: seis meses com lacunas zero. Distribuição: apenas bibliotecas ativas.
Taxas `parte/total × 100`, HALF_UP com uma casa; denominador zero identifica
ausência de base. Não criar boxplots sem distribuição.
ConsultaRelatorioPortal faz seis consultas agregadas por atualização; isso
não demonstra desempenho em escala.

## Logs: contratos de consulta e renderização

Fontes:
[fragmento](../../src/main/resources/templates/portal/administracao/partes/logs.html)
e [módulos ES](../../src/main/resources/static/js/portal/administracao/logs).

| Contrato | Regra |
| --- | --- |
| data-endpoint | /portal/administracao/logs/dados, resposta completa e paginação de 20 |
| data-serie-endpoint | /portal/administracao/logs/serie, DTO leve consultadoEm/requisicoes/serie |
| Autorização | Administrador global ativo, no-store; nenhuma rota pública de diagnóstico |
| Limites | de/ate validados, até sete dias; busca até 100 caracteres |
| Filtros | Datas afetam totais; texto/nível/método refinam o diário |
| Série | Janela de até uma hora independente dos filtros textuais; 24 pontos agregados |
| Compatibilidade | API completa conserva média, 4xx e filtros avançados mesmo sem UI |

Série leve evita ordenar durações/eventos, p95 e grupos. Reutilizar pontos
completos somente se o período inteiro couber na janela; não recortar os 24
pontos de um dia para fingir precisão de uma hora. Setas ficam nos limites
das datas e não alteram diário/indicadores.

Sincronizar atualiza todos os blocos e aguarda gráfico. Fim não editado avança
até agora; fim histórico explícito é preservado. Limpar restaura o dia atual,
primeira página e modo ao vivo. Filtrar/paginar preserva janela quando datas
não mudaram. Cancelar requisições anteriores e ignorar respostas atrasadas.
Não há polling automático.

Filtro com cinco campos: início, fim, nível, método e texto maior.
Datas/seleções consultam ao mudar; texto tem debounce 300 ms.
Seletores são nativos com melhoria progressiva em portal-select:
base-select/::picker/@starting-style sob @supports; fallback convencional,
teclado/change/reset preservados e movimento reduzido.

Diário vem antes de “Resumo dos logs”, gráficos e recorrências.
Manter SVG anterior durante consulta, área estável e aviso sobreposto;
não reiniciar animação da aba nem provocar tremor. ResizeObserver adapta
largura sem buscar novamente. Escala vertical mínima 20, ampliada conforme
dados; não truncar picos. Horários locais e intervalo realmente desenhado.

Layout adaptativo dos logs em `pages/portal/administracao/logs-responsive.css`,
importado após `logs.css` e antes do tema. Regras limitadas a `screen` para não
interferir na impressão. Até 100rem: ações abaixo do título, indicadores/filtros
em duas colunas e gráficos empilhados; até 44rem: filtros em uma coluna,
controles de toque maiores e setas abaixo da área útil do gráfico; até 36rem:
indicadores e dados de recorrência em uma coluna. No diário mobile, mostrar
nível, rota limitada visualmente a duas linhas, data, HTTP/duração e “Ver log”.
Código/classe ficam no modal completo; não truncar os dados recebidos nem a
rota do nome acessível. A linha inteira é um botão com `aria-haspopup="dialog"`.
Modal limitado ao viewport dinâmico, com conteúdo completo e opção de cópia.
No gráfico mobile: datas/horários em dois elementos `time`, controles com
“Anterior”/“Próximo”, legendas separadas e área de 17rem. SVG acompanha largura
e altura reais; ResizeObserver redesenha sem nova consulta ao mudar qualquer
dimensão. Em áreas estreitas, grade com quatro divisões e três horários.
Séries mantêm todos os pontos, inclusive zeros; círculos destacam somente
valores positivos para evitar sobreposição na linha de base. Preservar a
janela de até uma hora e ampliar a escala quando houver picos acima de 20.
Menu da central usa seis colunas acima de 100rem, três até 100rem e duas até
48rem. Por decisão visual do usuário, mantém composição original com ícone e
título agrupados, com ajuste óptico de .25rem à esquerda por padding assimétrico,
e destaque na aba ativa/hover. Contornos e preenchimento
permanentes separam cada aba em todas as larguras; não duplicar com linhas
verticais entre botões. “Em breve” participa do fluxo dentro do botão, antes
do ícone/título, com gradiente, borda interna e contraste próprio. No hover/foco,
entra da direita para a esquerda e abre espaço lateral, sem alterar a altura
do grid nem cobrir os elementos. Até 48rem, a tag fica abaixo do título e ao
lado do ícone para caber na mesma altura. Usuários, Bibliotecas e Feedback têm
`aria-disabled="true"`, ícones dessaturados e texto atenuado. A tag aparece no
hover ou foco visível; em dispositivos sem hover ou com ponteiro de toque,
permanece visível. Não usar `disabled` nativo: as setas podem dar foco a essas
abas para explicar a indisponibilidade, sem selecionar nem abrir seus painéis.
O seletor compartilhado bloqueia clique, ativação por teclado e atalhos
`data-admin-open`; a seleção inicial também ignora abas indisponíveis.
Visão geral, Relatórios e Logs continuam navegáveis. Os painéis futuros ficam
ocultos; a restrição visual não substitui autorização no servidor.
Respeitar movimento reduzido. Altura mínima 3.25rem, sem faixa extra reservada;
em telas até 24rem, ícones e espaçamento ligeiramente menores
evitam colisão com títulos. Testar também texto ampliado.
O agrupador experimental `admin-hub__tab-copy` foi removido.
O título do banner usa escala fluida única, sem
saltos de tamanho nos antigos breakpoints. Medidas em rem acompanham tamanho
de texto; preservar semântica e navegação por teclado. Cores de fundo, borda,
hover e foco escuros ficam em `portal-theme/admin.css`; hover não altera
`aria-selected`. Testar antes/no/depois de cada breakpoint, não apenas
resoluções isoladas associadas a nomes de dispositivos.

Até 40rem, metadados do banner ficam na mesma linha: última consulta à esquerda
e “← Voltar” à direita. O link mantém nome acessível “Voltar ao portal”; desktop
preserva o texto completo. Variantes visuais por CSS, sem alterar a navegação.

Cards mostram requisições, 5xx, respostas 2xx+3xx e p95 com número de amostras.
“Do dia” somente no recorte do dia atual; caso contrário “Período selecionado”.
Ausência de medições não significa sucesso. Estado normal da fila não precisa
de faixa, mas persistência degradada, descartes e cobertura parcial permanecem
visíveis por armazenamento.js. Limites detalhados ficam na API/documentação.

Resumo final: até cinco grupos WARN/ERROR por nível, código, origem, método,
rota e status; ERROR primeiro, depois última ocorrência e quantidade.
WARN de login com 302 não é 5xx. Mostrar última ocorrência/primeira/quantidade,
ID e Traceid da última ocorrência; ausente/inválido vira texto “Null”.
Traceid fica acima da duração, sem desalinhamento dos campos inferiores.

Modal usa pre/textContent, descrição e um botão Fechar; Copiar log usa o texto
exibido, Clipboard API com fallback de seleção e confirmação só após sucesso.
Ignorar cópia concluída de modal anterior. Impressão é do estado/página atual,
com filtros, paginação e intervalo; não exporta todo o histórico.

## Validação e acessibilidade

Build/check CSS, testes JS e testes Java:
FrontendArchitectureTest, ResourceIntegrityTest, PackageArchitectureTest.
Template extenso com POST exige também PortalRenderingHttpTest: primeira
visita sem cookies precisa receber até </html>, scripts, rodapé e token.
Status 200/MockMvc sozinho não detecta resposta truncada por CSRF tardio.

Revisar 320/375/640/768/1024/1440 px, zoom 200%, teclado, foco/contraste,
nomes longos, modal, imagens ausentes, mobile e impressão.
Botão de topo aparece somente perto do fim, com foco no título, safe areas e
movimento reduzido; não inserir dentro de painel animado.
Preservar URLs de img/images/assets/uploads e consultar referências no banco
antes de remover duplicatas. Gerados e saídas de testes não são fonte.

## Otimização e compatibilidade de imagens

No fechamento local de 30/11, URLs e metadados foram preservados na
recompressão de cinco PNGs; os seis PNGs com caBX/C2PA e os uploads legados
continuam intactos. Estado/testes no [checkpoint](contexto-e-arquitetura.md#checkpoint).
A validação sintética não substitui revisão visual das telas completas.

Medir antes de converter. Recompressão sem perda deve preservar dimensões,
alpha, perfis/metadados, pixels e URLs; conferir com decodificador independente.
Não remover caBX/C2PA ou reescrever o conteúdo mantendo manifesto antigo sem
avaliar procedência/assinaturas. Bytes iguais de pixels não provam assinatura
válida. Derivados WebP/AVIF exigem avaliação visual, fallback e benefício medido.

Uploads do classpath são compatibilidade, não lixo: conferir referências em
obras/edicoes.nome_arquivo_capa, usuarios.foto_perfil_url/foto_google_url e
imagem_marca.url antes de consolidar. ConfiguracaoWeb prioriza diretório externo
sobre o classpath; mesmo nome pode servir outro conteúdo. Preservar allowlist,
URLs codificadas/absolutas, contexto da biblioteca e histórico até migração
explícita com recuperação e testes. Não apagar por hash duplicado isolado.

## Suporte e estabilidade de carregamento

Página `portal/suporte/pagina.html`, entrada `entries/suporte.css` (15º bundle)
e orquestrador `js/portal/suporte.js`. HTTP em `suporte/api/envio.js`,
validação/interação em `componentes/formulario.js`, textos determinísticos em
`regras/orientacoes.js` e renderização em `componentes/orientacoes.js`.

Reutilizar navbar, rodapé, avatar, toast, CSRF, cliente HTTP e tokens de tema.
O atalho “Suporte” usa o ícone de pergunta anteriormente “Como funciona”;
não reintroduzir o segundo atalho de balão. FAQ permanece em `/portal#ajuda`.
A ilustração local é decorativa; SVGs ficam atrás do conteúdo, sem capturar
eventos. O canto esquerdo do banner usa escala .55 sem borrão/máscara.

Orientações: cinco itens por assunto, transição cancelável de saída/entrada,
sem resposta antiga vencer seleção recente; respeitar movimento reduzido.
Mensagens aparecem como texto. Em falha, preservar formulário; sucesso exige
protocolo. Timeout cliente 20 s, sem reenvio automático. Campo de mensagem
40–3000 caracteres, aparado também no servidor. Indisponibilidade do canal
bloqueia envio e tem tratamento 503; a faixa de prazo não certifica SMTP.

Toda rota completa de portal, inclusive suporte, integra PAGINAS_PORTAL em
AtributosGlobaisUsuario. Visitante relê a chave única ao receber foco,
visibilitychange e pageshow persistido; conta consulta preferência do servidor.
Não criar chave por página nem copiar preferência de outra conta.

No fragmento de aparência, o botão inicia `hidden inert`. Sem bootstrap,
continua oculto; com `data-portal-theme`, CSS desenha o controle no tamanho
final, sem aceitar interação. O módulo liga handlers antes de remover hidden
e inert. Preservar estado não interativo, ícone correto por tema e estabilidade
dos vizinhos; testar módulo atrasado, mobile e login/cadastro, além do caminho
normal. Não usar timeout ou JS inline para mascarar o carregamento.
