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
