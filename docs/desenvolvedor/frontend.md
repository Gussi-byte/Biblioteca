# Frontend

## Pilha técnica

| Recurso | Papel |
| --- | --- |
| HTML e Thymeleaf | Páginas do servidor, fragmentos e dados da sessão |
| Integração Spring Security | Exibição conforme autenticação e permissão |
| JavaScript ES Modules | Interação e organização por funcionalidade |
| Fetch e cliente HTTP compartilhado | Chamadas à API, CSRF e erros |
| CSS, Grid/Flex e tokens | Layout responsivo, estados e temas |
| Lightning CSS com Node/npm | Build e conferência dos bundles |
| SVG e Font Awesome | Ilustrações e ícones |
| Node test runner | Testes dos módulos |

Não há framework SPA nem compilação TypeScript obrigatória neste fluxo.
As dependências de build estão em [package.json](../../package.json).

## HTML e composição

O servidor renderiza HTML com Thymeleaf e Spring Security.
A raiz é [src/main/resources](../../src/main/resources).

| Diretório | Uso |
| --- | --- |
| templates/portal | Páginas do portal |
| templates/biblioteca | Páginas do contexto institucional |
| templates/fragments | Componentes HTML reutilizados |
| partes, próximas da página | Trechos exclusivos de uma tela |
| static/js | Módulos JavaScript |
| static/css | Fontes e entradas CSS |

Preserve IDs, names, atributos data-*, ARIA, expressões Thymeleaf e URLs:
eles conectam HTML, scripts, controllers e testes.

## JavaScript: ES Modules

Cada funcionalidade reúne transporte em `api/`, regras sem DOM em
`regras/`, interação em `componentes/` e uma inicialização pequena.
Imports usam a extensão .js. Evite handlers inline e variáveis de negócio globais.

Reutilize o cliente HTTP compartilhado para CSRF e erros.
Dados recebidos devem entrar no DOM como texto; não componha HTML com nomes
ou mensagens fornecidos pelo usuário. A inicialização deve evitar eventos,
consultas e temporizadores duplicados.

Listas extensas recebem páginas do servidor. O navegador renderiza os itens
da resposta e usa o total informado; não filtra somente a página nem baixa
todos os dados para recortá-los. Busca com debounce e cancelamento de leituras
evita aplicar respostas antigas. Após um comando, releia o recorte atual.

## CSS: organização e bundle

| Prática | Aplicação |
| --- | --- |
| BEM | Classes novas no formato bloco__elemento--modificador |
| SMACSS | Separação entre base, layout, componentes, estados e tema |
| ITCSS | Ordem da cascata e controle de especificidade |
| Lightning CSS | Agrupamento, compatibilidade e minificação |

As entradas em `static/css/entries/` controlam os imports.
`static/css/components/` contém componentes reutilizados;
`static/css/pages/`, estilos específicos. `bundles/` é saída gerada:
não edite esses arquivos. CSS Modules permanece desativado.

Portal e biblioteca usam contextos visuais próprios. Na biblioteca,
`theme.css` é carregado após o bundle para aplicar white label.
Tokens de tema controlam cores; layout permanece nos estilos do componente.

## Compilar e conferir

```powershell
npm.cmd run build:css
npm.cmd run check:css
npm.cmd run test:js
```

Ao adicionar arquivos usados por url() no CSS, confira também a cópia de
assets no estágio frontend do [Dockerfile](../../Dockerfile).

Prototipação parte da tarefa do usuário, reutiliza componentes existentes e
passa por revisão visual antes de ampliar a implementação.
Use Design Thinking para explorar alternativas e heurísticas de Nielsen para
conferir clareza, consistência, feedback e prevenção de erros.
As diretrizes completas estão no guia do Codex.

Use componentes existentes como referência para protótipos. Confira telas
estreitas, tablet e desktop, zoom de 200%, teclado, foco, contraste e textos longos.
SVGs decorativos não devem capturar cliques nem encobrir conteúdo.
Animações respeitam prefers-reduced-motion.

Contratos detalhados de implementação:
[frontend do Codex](../codex/frontend-e-pipeline.md).
