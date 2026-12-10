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

## Contratos de cadastro e assets — revisão de 09/12/2026

O form registerForm declara method=post e destino /api/usuarios. O módulo ES
intercepta submit e envia somente o DTO JSON com CSRF; não mover credenciais
para query string nem tratar resposta HTML/200 como cadastro criado. O fallback
sem JS é recusado por formato na API, sem criar conta, e tem orientação noscript.
O aceite dos Termos continua demonstrativo, sem nova validação de servidor.

Font Awesome mantém versões existentes, com hashes SHA-512 por arquivo e CORS
anônimo em 16 links. Hash adulterado foi bloqueado no navegador; três versões
corretas carregaram CSS e fontes. SRI não fixa recursos transitivos nem serve
como hash estável para o CSS dinâmico do Google Fonts. Nenhuma biblioteca nova.

O cabeçalho de biblioteca usa var(--header-green) no contêiner sticky e cobertura
superior de 1px até 1100px. Ensaio em três páginas, quatro pares largura/DPR e
cinco posições de scroll: 60 posições com top=0 e fundo igual ao da navbar.
O fixture anterior já tinha top=0: a mudança mitiga uma fresta de pintura,
sem alegar reprodução de uma margem real. Conferir dispositivo/paletas reais.


## ES Modules e erros

Separar transporte (`api`), regras determinísticas sem DOM/rede (`regras`),
interações (`componentes`) e inicialização/orquestração.
Imports relativos resolvem com extensão `.js`.
Evitar handlers inline, globais e dependência de compartilhado para feature concreta.

Cliente HTTP deve aceitar `application/problem+json`, ler detail e preservar
prioridade da extensão legada mensagem. Usar CSRF para mutações; não interpretar
401/403 ou redirecionamento para login como sucesso. Dados dinâmicos entram
por textContent/DOM seguro. exigirJson valida MIME e parsing nos consumidores
que exigem confirmação JSON. Em recusas desses consumidores, somente objetos
JSON válidos alimentam a mensagem humana: HTML, JSON truncado, texto ou lista
usam a orientação padrão, mesmo com Content-Type JSON. Outros clientes preservam
seu contrato anterior; não exibir corpos brutos no fluxo de mensagens.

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

Mensagens: dialogo-mensagem.js apresenta recusas em região role=alert dentro
do dialog nativo; toast externo fica atrás da camada modal. Preservar o texto
em falhas e impedir submissões paralelas. A revisão de abertura impede uma
resposta atrasada de limpar ou fechar outro diálogo. A API exige CSRF, contexto
da página, Accept JSON e confirmação HTTP 201 com ID válido. O prazo de cliente
é 15 segundos, sem reenvio automático; aborto não garante rollback do servidor.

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
não buscam HTML nem redirecionam. Usuários/Bibliotecas são placeholders;
Engajamento substitui Feedback na candidata local.

Estilos admin-hub/admin-page são específicos, no entry relatorios-portal.
Animação de entrada ocorre ao mudar de aba e após sincronização manual
bem-sucedida de Logs/Engajamento; não ao filtrar, paginar ou navegar nos gráficos:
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
não reiniciar animação ao filtrar/paginar ou usar setas. Sincronização manual
repete a entrada compartilhada após atualizar os blocos e aguardar o gráfico,
somente se a seção ainda estiver visível. ResizeObserver adapta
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
`aria-selected`. A aba selecionada preserva texto claro no hover/foco; a
regra de texto escuro das abas claras não pode vencer seu gradiente escuro.
Testar antes/no/depois de cada breakpoint, não apenas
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

## Termos de Uso: escopo visual de 01/12/2026

Decisão explícita do usuário: somente protótipo; persistência e validação no
servidor depois. Fonte da minuta: TERMOS_DE_USO_v0.1.md fornecida em Downloads.
O fragmento compartilhado `fragments/portal/termos-uso.html` conserva os vinte
tópicos e registra o hash da fonte normalizada. A revisão textual de 01/12
organiza a minuta em 90 cláusulas principais, treze definições em subitens de 2.1–2.7 e nove
referências em subitens de 20.1, com redação formal e objetiva. Cada grupo
de definições tem uma explicação breve e reutiliza o recuo responsivo.
Não há marcadores entre chaves: pendências são descritas em texto e os
links de contato geral usam suporte/galeria existentes, sem inventar canais
especializados. Em 02/12, UEG identificada somente como vínculo acadêmico;
vigência indicada como “Em análise para 2027”, sem data efetiva aprovada.
Responsável legal/contato, privacidade e histórico seguem “Em análise”.
Metadados usam 1rem em títulos e valores. A descrição acessível do dialog
aponta para a identificação da versão, preservada após remover o box de rascunho.
A introdução distingue proposta normativa de capacidade já implementada.

`portal/componentes/termos-uso.js` transforma o documento em dialog nativo;
sem JS/suporte, o link ancora no texto da página. Fechar/Escape preservam
retorno de foco; modal tem rolagem própria, temas e dimensões fluidas.
Parágrafos mantêm alinhamento inicial em todas as larguras, sem justificação
ou hifenização automática. Quebras priorizam palavras inteiras; somente
sequências indivisíveis maiores que a coluna usam quebra de emergência.
text-wrap: pretty melhora o equilíbrio das linhas nos navegadores compatíveis.
Os avisos curtos não prometem notificação automática antes da implementação.
O CSS BEM fica em `components/portal/termos-uso.css`, importado pelas entradas
portal/cadastro e compilado pelo Lightning CSS. Não carregar white label.

O checkbox `termsPreview` é desmarcado, não obrigatório e não possui name.
Não acrescentar aceite ao payload de cadastro, OAuth, localStorage ou banco
neste lote. Leitura, marcação demonstrativa e consentimento LGPD não são o
mesmo evento. Nenhum popup automático por versão está ativo nesta etapa.
Não extrapolar o texto da minuta como certificação LGPD/eMAG/ECA.

Próximo lote, mediante definição: responsável legal, canais, privacidade,
retenção, publicação imutável/versionada e aceite explícito no servidor
(local, Google e contas existentes). O servidor deve escolher usuário,
versão/hash e instante; aviso editorial e novo aceite material são separados.
Não coletar IP/user-agent só para produzir comprovante. Não retirar acesso
público ou a canais de direitos para obrigar adesão. Testar versões antigas,
concorrência, adulteração, transação, isolamento e acessibilidade.

Favicon do portal: as sete telas completas reutilizam fragments/head :: favicon-portal,
com o PNG existente icone-portal-bibliotecas-3d.png. Não modificar o fragmento
favicon institucional, que resolve a marca da biblioteca no servidor.

## Engajamento — integração local de 03/12/2026

### Fronteiras e transporte

A interface aprovada permanece em `administracao/partes/engajamento.html`,
CSS BEM local e ES Modules da funcionalidade. Não conectar APIs de Logs para
preencher Engajamento: só limites de janela, navegação, cards, banner e impressão
são compartilhados. As amostras e o gerador artificial foram movidos para
`src/test/js/portal/administracao/fixtures/`; não entram no caminho de produção.

`painel.js` consulta `api.js`, que recebe o contrato tipado
`PainelEngajamento` em GET `/portal/administracao/engajamento/dados`.
O controller exige `AcessoAdministrativoPortal` e retorna `no-store`.
Uma consulta por abertura/sincronização, sem polling do relatório. A resposta
contém sete dias de agregados, sem IDs de conta ou sessão; as setas recortam
localmente faixas de seis horas. Atualizar preserva modo e intervalo e não
recarrega nem rola a página. Sincronização manual repete a entrada dos blocos
visíveis após receber e renderizar os dados, respeitando movimento reduzido;
erro não reproduz a entrada. O aviso anterior permanece durante a consulta
para evitar mudança transitória de altura no celular. Pedidos sobrepostos são bloqueados. Falha de rede mantém
a leitura anterior com aviso; 401/403 limpam os indicadores e bloqueiam impressão; nunca há fallback para exemplos.
Não exibir início da coleta e fuso como aviso permanente; o status só ocupa
espaço em carregamento inicial ou em alerta real (coleta desativada, atraso
da limpeza, perda de amostras, erro de rede ou acesso negado). A impressão
usa somente o painel consultado, com fuso e indicação de estimativa.

### Definições e limites das métricas

A base de retorno inclui contas novas e antigas com visitas medidas, não
todos os cadastros nem só contas da biblioteca. Rótulo completo e curto são
produzidos por rotulosRetorno; sem base há aviso específico. O contador de
páginas é inteiro e agora aparece sem agrupamento de milhares: 25919.
O ponto de 25.919 no formato pt-BR era agrupamento, não casa decimal.

| Indicador | Unidade, população e cálculo |
| --- | --- |
| Cadastros | Contas globais ainda existentes criadas na semana civil domingo–sábado em America/Sao_Paulo; consulta em usuarios.criado_em, não contagem de logins |
| Páginas | GET de página completa mapeada, renderizado com sucesso; inclui repetições, robôs, público e autenticados; exclui API, assets, erros, redirects, modais e troca de aba administrativa |
| Retorno | Contas com duas ou mais visitas autenticadas iniciadas nos sete dias ÷ contas com visita iniciada no mesmo período; dispositivos diferentes podem formar visitas diferentes; não são pessoas únicas |
| Entradas | Visitas que abriram alguma página de biblioteca, uma vez por visita, independentemente de ter vindo da galeria |
| Funil | Visita autenticada iniciada → galeria → página de biblioteca → POST próprio de reserva concluído; ordem e mesma visita obrigatórias |
| Conversão | Visitas na etapa final ÷ visitas iniciadas; sem base: —. Reserva administrativa, recusa ou rollback não avançam a etapa |
| Tempo | Soma de segundos ativos creditados ÷ visitas com pelo menos uma medição ÷ 60; coorte pelo início da visita, inclusive quando o crédito ocorre em outro dia |
| Simultaneidade | Máximo de visitas com sinal de atividade nos últimos 90 segundos, amostrado a cada 30 segundos; pico por faixa de quatro horas, sem somar máximos |

Os sete dias incluem o dia corrente e os seis anteriores. A referência civil
vem do servidor; as datas ISO já são rótulos no fuso de negócio. O uso de UTC
nos formatadores JS mantém esses rótulos, sem reconverter o dia pelo fuso do
navegador. criado_em legado é LocalDateTime da JVM; os limites da semana são
convertidos do fuso de negócio para o fuso da JVM. Histórico importado de JVM
com outro fuso exige validação própria, sem backfill silencioso.

A visita é ligada à sessão HTTP existente e ao ID global da conta; vínculo
com biblioteca não é requisito para tempo, retorno ou picos. Não é
criado identificador/cookie analítico para visitantes anônimos. Abas compartilham
a visita. Outro dispositivo é outra sessão. Trinta minutos sem sinais ou
24 horas de duração máxima iniciam outra visita. O primeiro passo descreve
uma visita autenticada, incluindo sessão já aberta/remember-me; não afirma
que cada carregamento executou novo login. Abrir aba ou atualizar dentro da
mesma visita não cria retorno. Cadastro sozinho não avança o fluxo.

`portal/engajamento/atividade.js` é incluído pelo fragmento head somente
em página mapeada e autenticada. A cada 30 segundos, com aba visível, foco
e interação confiável recente (até 60 segundos), envia o código da página,
sem ler texto de eventos. O servidor valida a conta esperada, CSRF e contexto
de navegação. Não confia em duração enviada pelo cliente: créditos a partir
do relógio do servidor, no máximo 30 segundos; sinais com menos de 25 segundos
não somam; intervalo superior a 90 segundos quebra a continuidade. Visitas
curtas sem sinal não têm média. O contrato distingue visitas totais de sessões
medidas: sem sinal válido aparece Sem medição, sem converter ausência em zero
ou incluir essas visitas no denominador. Há subestimação, suspensão de timers e sinais
forjáveis pelo titular: não usar essa estimativa para sanção, autenticação,
avaliação individual ou garantia de atenção humana. Falhas usam espera
crescente até cinco minutos; 401/403/409 encerram o temporizador.

Picos não são conexões TCP nem medida contínua: intervalos menores que a
cadência podem passar despercebidos e um sinal ainda recente pode sobreviver
ao fechamento por até 90 segundos. Por decisão visual, células sem amostra
exibem 0; dica e aria-label distinguem ausência de coleta de zero
medido. O dado original permanece null e não entra em cálculos. Sem amostras
do mapa, os dias consultados conservam seis células com esse padrão. O aviso
Sem medições no intervalo fica no mesmo eixo central do período, com fundo
claro, texto escuro e sem ícone nos dois temas.
Até 40rem, rótulos/descrições usam versões curtas; não alterar os cálculos
nem o período de referência. O mapa usa a semana civil da referência recebida,
de domingo a sábado, com datas contínuas e abreviadas apenas na leitura mobile.
Picos são associados pela data ISO; dados de outra semana não são realocados.
Datas futuras mantêm null e exibem zero com tooltip/ARIA de data futura. Textos completos permanecem no desktop
e na impressão. O mapa conserva as seis faixas de quatro horas, com largura
mínima de 32rem e rolagem horizontal dentro de região focável; coluna Dia
fixa, dica de gesto e cabeçalhos sem quebra. Não comprimir os horários ou
somar os picos para reduzir o número de colunas.
Faixas do fluxo continuam provisórias (<10%, <25%, ≥25%),
rotuladas como referência, sem meta validada ou conclusão de usabilidade.

### Armazenamento e trabalho limitado

Backend próprio `engajamento/{dominio,aplicacao,persistencia,web,configuracao}`.
`InterceptorEngajamento` reconhece view names fechados e a criação própria
em `ReservaRestController` após conclusão HTTP. A regra de reserva não depende
da telemetria. A primeira página inclui metadados apenas para a própria conta.
`RegistroNavegacaoEngajamento` trata identidade, sessão HTTP e deduplicação,
sem importar persistência nem enviar ID da visita ao cliente.
`ColetaEngajamentoService` concentra o interruptor e a política de falha/retomada;
repositórios mantêm as transações e comandos SQL. `SessaoEngajamento` mantém
expiração, crédito e avanço de etapa. Não criar interfaces/camadas sem consumidor.
O adaptador de reserva continua unidirecional e depende do handler criar: testar
essa integração ao renomear o controller. Não adicionar dependência inversa
da circulação para a telemetria.
Persistência JDBC usa transações isoladas, timeout e upsert atômico PostgreSQL;
adaptação H2 fica no mesmo adaptador. Nenhuma dependência foi adicionada.

- V17: sessões temporárias, páginas/hora, uso/hora, picos/hora e controle.
- V18: índice do cadastro semanal. Migrations anteriores preservadas.
- Sessões: 30 dias, ID aleatório separado do ID HTTP e FK de conta com cascade.
- Agregados: 90 dias; por hora e catálogo fechado de quinze páginas. Aproximadamente
  37 mil linhas agregadas em 90 dias no catálogo atual, além das visitas retidas.
- Sem diário por clique, fila ilimitada ou cardinalidade de URL/IP/agent.
- Limpeza no início e a cada cinco minutos, até mil visitas e mil horas por
  tabela por passagem (uma hora pode conter até quinze páginas). Recomeça no
  próximo ciclo. Atraso é exposto, não apresentado como exclusão instantânea.
- Amostragem tem uma consulta COUNT por ciclo, não por heartbeat. Consulta do
  relatório: seis SELECTs limitados a sete dias; até 168 horas de uso/picos
  e 2.520 linhas de páginas antes da compactação. Sem SELECT de eventos individuais.
- Sinais da mesma visita aceitos com menos de 25 segundos de diferença não
  abrem outra transação de coleta; a identidade/conta ativa continuam sendo
  verificadas. Recarregar a página preserva esse limite. A persistência também
  conserva sua deduplicação e trava de linha, como segunda barreira.
- O JSON de atividade é limitado a 1 KiB antes da conversão, inclusive sem
  Content-Length. `CorpoHttpLimitado` é compartilhado com suporte, que mantém
  32 KiB e o mesmo retorno 400 de corpo inválido. Nenhuma dependência nova.
- Falha da coleta desfaz sua própria transação e os contadores parciais; não
  reverte circulação nem derruba página. Há contador
  Micrometer e aviso genérico limitado a um por minuto. Sem fila durável,
  quedas/saturação podem perder medições; o painel sinaliza falhas desta instância.
  Consultas indisponíveis retornam erro, sem inventar números.
  DataAccessException e TransactionException abrem uma pausa de 30 segundos
  para novas gravações, sem fila de reenvio. Heartbeat com falha/pausa retorna
  503 padronizado para permitir o backoff do cliente; desativação continua 409.
  Logout simultâneo retorna 409 no heartbeat, sem crédito; na coleta de página
  ou reserva, preserva a resposta já concluída, sem 500.
  A amostragem recria o controle somente quando ele está ausente, sem alterar
  o início original ou fazer INSERT em todo ciclo saudável.
  JDBC usa timeout de três segundos e gravações transacionais de quatro;
  isso não limita a espera inicial por conexão no pool compartilhado nem
  transforma a coleta síncrona em processamento assíncrono. Medir sob carga.
- Sucessos do heartbeat/consulta não alimentam o próprio diário técnico;
  falhas HTTP continuam registradas. Nenhum endpoint Actuator novo foi exposto.

O interruptor operacional é `ENGAJAMENTO_HABILITADO`, padrão true. Desligar
não suspende o descarte. Não requer secret novo. A versão do pom permanece
0.5.3 até a preparação autorizada da release 0.5.4. Não executar migration,
publicação ou carga na base real como parte de testes.

### Verificação e próximo checkpoint

Regras, upgrade, isolamento e retenção têm testes novos em
`src/test/java/com/library/demo/engajamento/`. A matriz JDBC usa H2 e,
quando solicitado explicitamente, PostgreSQL efêmero exclusivo. Testes HTTP
cobrem autorização global, CSRF, troca/inativação de conta, reservas, limite
  do corpo e falhas de conexão/transação. Testes unitários verificam pausa,
  retomada, deduplicação e logout simultâneo; arquitetura impede import de
  persistência pela camada web e dependência da circulação em Engajamento.
JS valida os agregados, ausência de medições, catálogo Java/JS, foco/inatividade
e espera após erro. Chrome isolado já cobriu nove larguras nos dois temas, mais casos dirigidos
de sincronização, erro, vazio e impressão, com API sintética no contrato real.
Resultados e limites da rodada atual ficam no checkpoint único.
Isso não equivale a uma sessão E2E de produção ou teste de carga operacional.

Revisão humana: abrir Engajamento com contas sintéticas, navegar nas páginas,
aguardar sinais ativos e sincronizar; comparar totais e resposta do endpoint.
Commits locais separados por função; testes acompanham cada mudança e os
contratos ficam no commit documental. Push e PR para develop autorizados em 04/12; publicação e release dependem
de autorização posterior. O checkpoint registra os SHAs e as validações pendentes.


## Botões de conteúdo no início do portal

Encontrar bibliotecas, Expandir, Acessar novamente e Fale com a equipe usam
portal-action em components/portal/action.css, importado ao final da entrada
portal. O componente reúne transição, elevação/sombra, foco visível, pressão,
reação do ícone e movimento reduzido. Os modificadores primary/secondary
preservam as cores de cada contexto; medidas continuam nos arquivos de página.
Não repetir esses efeitos em hero/catalog/guidance nem aumentar especificidade
no tema escuro para competir com o componente. A redução de movimento própria
do card/imagem permanece em catalog.css. Preservar a rotação do chevron conforme
aria-expanded e não alterar destinos, POST ou CSRF para estilizar.

## Criação de bibliotecas: checkpoint visual de 07/12/2026

A rota pública GET `/portal/bibliotecas/criar` renderiza um protótipo, com
atalhos na galeria e no FAQ inicial. O controlador apenas entrega a página;
não há POST de criação, solicitação, envio de e-mail, vínculo de dono ou migration.
O formulário informa esse limite e revisa os dados em um diálogo local.

- A entrada CSS `criar-biblioteca` integra o pipeline, agora com 16 bundles.
- `components/portal/directory-card.css` e `gallery-button.css` são compartilhados
  com a galeria; ajustes exclusivos ficam em `pages/criar-biblioteca/`.
- Os banners de suporte e criação compartilham título, descrição e tag em
  components/portal/intro-banner.css; geometria e ilustração continuam
  específicas de cada página. As fontes adaptam-se ao mesmo breakpoint.
  Na criação, os ornamentos SVG são ancorados separadamente nas margens,
  com largura/altura limitadas pelo recuo do banner. A grade fica independente;
  as geometrias não ocupam a área dos textos ou da ilustração. No mobile,
  as geometrias laterais são substituídas por dois ornamentos compactos nas
  margens superior e inferior, sem deformação ou sobreposição ao conteúdo.
- A ilustração do banner é SVG decorativo, sem receber dados do formulário.
  pages/criar-biblioteca/decoracao.css alterna três exemplos de nome/cidade
  em 36 segundos, com ciclos de 12 segundos de preenchimento, conferência,
  cursor com clique, reação do botão e reinício. O botão recebe destaque,
  pressão e retorno sincronizados ao cursor. A troca de exemplo ocorre com
  os campos vazios, sem JavaScript ou dependências novas;
  movimento reduzido apresenta a versão estática preenchida. A arte principal
  permanece oculta em telas de até 48rem para preservar a leitura.
- A entrada ES Module delega regras de prévia, imagem e formulário para
  `portal/biblioteca/`. Conteúdo informado usa textContent, sem HTML dinâmico.
- Os formulários de suporte e criação compartilham o título e os ícones
  circulares em components/portal/form-elements.css. O seletor de imagem
  mantém o input nativo acessível por teclado, com nome próprio em textContent,
  reticências no final e nome completo no atributo title. O estado vazio é único;
  preparo/erro/sucesso usam região viva separada, sem repetir o nome do arquivo.
- Imagem opcional JPEG/PNG/WebP, até 5 MiB e 4096 pixels por lado, validada
  por tipo e assinatura, decodificada e recodificada em miniatura de até
  1200 × 800. URLs locais são revogadas ao substituir/remover a imagem ou
  sair sem cache de navegação; resultados assíncronos antigos são ignorados.
- A reação dos botões (elevação, sombra, pressão e movimento reduzido) é
  compartilhada por suporte e criação em portal-form-action. O rótulo
  “Submeter pedido” ainda abre a revisão local, via data-create-review;
  permanece type=button, sem disparar POST ou anunciar criação concluída.
  No reset, a prévia lê os valores na tarefa seguinte ao evento nativo:
  uma microtarefa pode executar antes de o navegador restaurar os campos
  quando o reset nasce de um clique real. Preservar essa ordem.
- Apresentação e horários usam details fechados inicialmente. O módulo
  secoes-expansiveis.js anima a altura em 380 ms, trata inversão rápida e
  redimensionamento e mantém o conteúdo recolhido inerte. A validação aguarda
  a abertura antes de focar um campo inválido; pagehide cancela a revisão
  pendente e movimento reduzido finaliza sem animação.
- Escolher/remover ficam lado a lado; remover permanece visível e desativado
  no estado vazio. O nome fica em caixa própria abaixo, com corte só no fim.
  O cabeçalho da prévia é centralizado e a imagem usa object-fit: contain,
  preservando a proporção e o conteúdo, com fundo neutro nas áreas restantes.
- Nome, país e cidade combinam required com pattern que exige conteúdo além de
  espaços. A revisão nativa/toast continua responsável pelo foco e erro acessível.
- O módulo de imagem verifica a revisão após a leitura da assinatura e após
  createImageBitmap; operações canceladas não iniciam recodificação nem publicam
  resultado. finally fecha o bitmap mesmo ao sair antecipadamente. A preparação
  é serial: no máximo uma operação ativa e a última escolha pendente, substituída
  a cada troca. Não enfileirar todas as imagens nem iniciar decoders em paralelo.
  Remoção/reset/saída definitiva descartam a pendência; BFCache mantém o documento.
  Os testes do componente simulam leitura/decoder/toBlob atrasados e verificam
  descarte, recuperação após falha e revogação de URLs sem nova dependência.
- Não há upload, fetch de submissão nem armazenamento do formulário. Essa
  validação no navegador não substitui validação de upload no futuro servidor.
- O catálogo fechado de páginas Java/JS passa a 16 entradas, com a nova rota.
  A coleta existente não recebe campos do formulário nem a imagem local.

Rodada inicial do protótipo: 261 testes JavaScript e 67 testes Java direcionados passaram.
Os testes HTTP usam Spring/H2 isolado; o navegador usa o template e assets
reais com servidor estático sintético, em 12 larguras nos dois temas.
Não representa E2E contra uma aplicação com autenticação e banco de produção.

No refinamento do formulário, os 261 testes JavaScript passaram novamente.
A página Spring local também foi verificada em navegador isolado, com 19
larguras nos dois temas: nome longo com reticências no fim, seletor acionado
por teclado, imagem válida, assinatura/tamanho/dimensões inválidos, remoção e
reset durante preparo. Título e círculos foram comparados com o suporte.
Nenhuma solicitação de criação ou mensagem de suporte foi enviada.

O acabamento dos botões passou em 12 larguras nos dois temas, incluindo
hover, pressão, foco por teclado, movimento reduzido, revisão local e reset
por clique real. As distâncias antes de Localização e Imagem ficaram iguais
(28 px). A suíte de 261 testes JavaScript e o teste HTTP específico de
renderização da criação passaram; o teste Java foi executado em cópia isolada.

Na etapa Apresentação, passaram novamente os 261 testes JavaScript. O
navegador verificou os dois painéis inicialmente fechados, quadros de altura
intermediária e final, inversão rápida, redimensionamento durante a abertura,
movimento reduzido e cancelamento ao sair da página. A validação abre a seção
recolhida antes do foco; remoção, reset e revisão local foram conferidos.
A matriz visual cobre 12 larguras nos dois temas e imagens horizontais,
verticais e quadradas, com os quatro cantos preservados na prévia.


No acabamento mobile de criação de bibliotecas:

- previa-responsiva.js move uma única prévia entre a lateral e o painel
  “Ver prévia”, dentro de Apresentação, em até 40rem. Mantém os mesmos nós,
  IDs, imagem local e dados. A seção começa recolhida e usa a animação
  existente de secoes-expansiveis.js, inclusive com movimento reduzido.
- A visibilidade do painel usa hidden, coordenado com matchMedia. Capturar
  o foco antes de ocultar o resumo evita perdê-lo na troca para desktop;
  se o foco estava na prévia ao entrar no mobile, abrir antes de restaurá-lo.
  Não substituir por display:none no breakpoint antes dessa coordenação.
- O toast compartilhado orienta sobre campos obrigatórios ou inválidos.
  A validação nativa continua responsável por indicar o campo, após abrir
  sua seção. Os campos de texto e horário mantêm pelo menos 16px no mobile.
- A prévia privada conserva o botão de entrada visível e desativado, como
  demonstração visual. Não há autorização de acesso implementada por esse botão.
- Cabeçalho e rodapé da prévia ficam centralizados; a identificação usa
  a cápsula compartilhada do banner. Livros e marcadores SVG estáticos,
  decorativos e não interativos, ocupam o fundo externo das caixas.
- Os textos descrevem o processo planejado de avaliação e retorno por e-mail
  em 2 a 3 dias úteis. A revisão local continua explicitando que nada foi
  enviado; os textos não implementam submissão, aprovação nem entrega de e-mail.

Validação desse acabamento: 261 testes JavaScript aprovados; 16 bundles
compilados e conferidos; teste HTTP específico de renderização aprovado em
cópia isolada com Spring/H2. A matriz de navegador usa template e assets reais
com servidor estático de teste: 16 larguras, de 320 a 1920px, nos dois temas
(32 combinações). Conferidos teclado, expansão gradual, foco entre breakpoints,
prévia única, imagem local e assinatura inválida, texto literal, reset por
clique real e movimento reduzido. Sem POST de criação ou suporte.
UTF-8, sintaxe e caminhos de importação dos módulos foram conferidos.
A aplicação local estava desligada; essa matriz não é um E2E autenticado.

No refinamento do fundo, library-create-stage envolve somente o conteúdo
entre cabeçalho e rodapé. A cena SVG fica atrás do main, ocupa a largura
disponível e é limitada por overflow:clip; não usar overflow:hidden, que
pode alterar o comportamento sticky da prévia. O padrão de fichas, livros
e marcadores é atenuado no centro por máscara e distribuído nas margens.
É estático, aria-hidden e pointer-events:none. Não recebe dados do formulário.
O aviso final usa círculo de 24px, alinhamento vertical ao centro e recuo compacto.
Conferência na aplicação local: 16 larguras entre 320 e 2560px nos dois temas
(32 combinações), mais oito combinações com os painéis abertos. Sem erros JS
ou rolagem lateral adicional; prévia sticky, botões e limites do rodapé preservados.

Próximo checkpoint: revisão humana do protótipo. Persistência, aprovação,
perfil gestor e validação de upload no servidor exigem etapa própria.

## Contratos dos incrementos locais de 10/12/2026

Bibliotecas administrativas: CSS BEM no módulo da página, importado somente pela
entrada relatorios-portal; não distribuir overrides em CSS inline ou nos temas
globais. Usar tokens do portal para superfícies e contraste. API, apresentação,
relatório e coordenação ficam em módulos ES separados, sem API pública em window.
Reutilizar imprimirSecao, animação de painéis e ações do banner. Dados de domínio
entram por textContent; não substituir indisponibilidade por lista vazia.
Relatório é da página filtrada, não exportação integral. Mudança concorrente que
esvazia uma página deve ser identificada sem produzir “Página 3 de 1”.

Indicadores institucionais: library-upcoming.css é componente compartilhado
importado por header/sidebar. Marcadores data-library-upcoming e library-soon
definem o escopo; não adicionar seletores globais de disabled, a ou button.
Botão sem implementação usa disabled; link sem destino não mantém href="#".
Desabilitação por carregamento, permissão ou falha não significa “Em breve”.
Ao implementar um controle, retirar o selo e revisar seus atributos juntos.
Atalhos pessoais usam /perfil#emprestimos e /perfil#dados-pessoais; não mudar a
rota administrativa /emprestimos para acomodar acesso de leitor.

NavegacaoBibliotecaHttpTest valida leitor em duas instituições e os destinos HTTP;
fixture do navegador verifica CSS/abas nas quatro paletas, sem equivaler a E2E
contra produção. Respeitar os componentes/seletores/ARIA existentes e conferir
bundles oficiais. Checkpoint de reversão é artefato local ignorado; depois dos
commits, a reversão Git deve ser uma mudança explícita, sem reset da árvore suja.
