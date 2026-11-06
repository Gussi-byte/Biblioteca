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
