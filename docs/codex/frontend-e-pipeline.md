# Frontend e pipeline

## Fronteiras de localização

| Recurso | Compartilhado | Exclusivo |
| --- | --- | --- |
| HTML | `templates/fragments/` | `templates/<contexto>/<modulo>/` |
| CSS | `static/css/components/` | `static/css/pages/<pagina>/` |
| JS | `static/js/compartilhado/` | `static/js/<feature>/` |
| assets | URL pública estável | pasta da feature quando não compartilhado |

## HTML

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

Preservar URLs públicas de `img`, `images`, `assets` e `uploads`. Imagem nova
deve ter origem conhecida, tamanho apropriado e alternativa acessível. Bundles,
`node_modules`, relatórios e outputs não são fonte e não entram no Git.
