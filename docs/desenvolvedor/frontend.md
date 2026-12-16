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

## Compilar e testar

```powershell
npm.cmd run build:css
npm.cmd run check:css
npm.cmd run test:js
```

Maven não compila CSS. CSS Modules está desativado. Preserve os contratos HTML/JS e revise as telas no navegador.

## Consultar Modern Web Guidance

Use `node scripts/dev/modern-web-guidance.mjs <comando>` para consultar os guias.
O script exige a versão 1.0.5 instalada em
`$CODEX_HOME/tools/modern-web-guidance/node_modules/modern-web-guidance`
(por padrão, `~/.codex/tools/modern-web-guidance/node_modules/modern-web-guidance`).
A skill deve estar instalada no ambiente do Codex. Atualizações da ferramenta,
da skill e da versão esperada pelo script exigem revisão conjunta.

São permitidos `search`, `retrieve`, `list` e `legacy-scan`, além da ajuda e da
consulta de versão. Mantenha `.mwgrc` com telemetria e recursos experimentais
desativados. Faça consultas genéricas e restrinja as revisões ao frontend em
questão, sem enviar dados de contas, credenciais ou bibliotecas privadas.

Adote Baseline Widely Available para Chrome, Edge, Firefox e Safari, inclusive
mobile. Confira os guias antes da implementação e valide no navegador as
larguras, os temas, o teclado e o foco afetados. Relatórios e prévias ficam em
`target/`; os guias complementam as regras de autorização e validação do backend.
