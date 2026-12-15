# Arquitetura frontend

## Tecnologias

- HTML e Thymeleaf: páginas renderizadas no servidor.
- JavaScript nativo: ECMAScript Modules (ES Modules).
- CSS: BEM, SMACSS e ITCSS.
- Lightning CSS: agrupamento e minificação de bundles.
- Node.js e npm: build e testes.

Comandos e dependências: [package.json](../../package.json).

## Estrutura

Raiz: [src/main/resources](../../src/main/resources).

| Diretório | Conteúdo |
| --- | --- |
| templates/portal | Páginas do portal |
| templates/biblioteca | Páginas institucionais |
| templates/fragments | Fragmentos reutilizados |
| static/js | Módulos por funcionalidade |
| static/css/components | Componentes visuais |
| static/css/pages | Estilos específicos de páginas |
| static/css/entries | Entradas de compilação |
| static/css/bundles | Saída gerada; não editar |

Módulos JS: `api/` para transporte, `regras/` para lógica sem DOM, `componentes/` para interação e um inicializador por funcionalidade.

O portal tem identidade própria; a biblioteca aplica white label com `theme.css` após o bundle.

## Compilar e testar

```powershell
npm.cmd run build:css
npm.cmd run check:css
npm.cmd run test:js
```

Maven não compila CSS. CSS Modules está desativado. Preserve os contratos HTML/JS e revise as telas no navegador.

Regras completas: [frontend do Codex](../codex/frontend-e-pipeline.md).
