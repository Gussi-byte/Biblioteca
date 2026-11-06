# Frontend

## HTML por contexto e módulo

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

Shells de rota ficam no contexto funcional. Partes exclusivas ficam em
`partes/` ao lado do shell. `fragments/` contém apenas componentes reutilizados
entre páginas. Não crie HTML na raiz de `templates/`.

Mover um template exige atualizar a view name do controller, referências
Thymeleaf e testes de arquitetura.

Cabeçalho e rodapé do portal são reutilizados por
`fragments/portal/cabecalho` e `fragments/portal/rodape`.

## JavaScript

```text
static/js/<feature>/
├── <orquestrador>.js
├── api/
├── regras/
└── componentes/
```

- `api`: transporte HTTP;
- `regras`: funções sem DOM ou rede;
- `componentes`: interação de uma região da tela;
- raiz: composição e inicialização;
- `compartilhado`: código usado por mais de uma feature.

Use ES Modules. Evite globais em `window`, handlers inline e lógica extensa no
orquestrador.

## CSS

```text
static/css/
├── entries/             ordem oficial da cascata
├── pages/<pagina>/      estilos exclusivos
├── components/          estilos compartilhados
└── bundles/             saída gerada
```

- Lightning CSS faz bundling, minificação e compatibilidade;
- BEM é a convenção preferencial para componentes novos;
- SMACSS orienta responsabilidades;
- ITCSS orienta a ordem da cascata;
- CSS Modules permanece desabilitado;
- `theme.css` aplica white label depois do bundle e não recebe layout.

Não edite `bundles/*.min.css` diretamente.

## Nomenclatura

```text
bloco
bloco__elemento
bloco--modificador
is-estado / has-estado
```

Prefira nomes de responsabilidade. Evite nomes por cor, data, `novo`, `v2` ou
`final`.

## Comandos

```powershell
npm run build:css
npm run check:css
npm run test:js
```

Mudança visual também exige inspeção em desktop, tablet e mobile, com teclado e
estado de foco visível.

A galeria concentra os pontos de quebra em `pages/galeria/responsive.css`:
três, duas e uma coluna conforme o espaço disponível. Usa `rem` para fontes,
ajustes e breakpoints; medidas fluidas para layout; `px` para detalhes finos.
Para revisar, experimente larguras de 320, 375, 640, 768, 1024 e 1440px e zoom
de 200%. Confira busca, filtros, navegação, paginação e modal sem rolagem lateral.

No portal, “Bibliotecas” abre `/portal/bibliotecas`. Busca por texto, cidade e
endereço, ordenação e paginação de 12 cards usam os dados públicos carregados.
O modal reúne endereço, cidade, país e status de funcionamento. Horários e
distância ainda não são calculados. Bibliotecas privadas não são publicadas.
