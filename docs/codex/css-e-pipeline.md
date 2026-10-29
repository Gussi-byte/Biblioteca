# Protocolo CSS e pipeline

Este documento define os invariantes técnicos para alterar ou modularizar CSS.
O guia curto para pessoas está em
[`arquitetura-css.md`](../desenvolvedor/arquitetura-css.md).

## Responsabilidades oficiais

- **Lightning CSS:** bundling, minificação e compatibilidade.
- **BEM:** nomes de componentes novos; não renomear legado durante separação.
- **SMACSS:** fronteiras entre base, layout, componente, página e estado.
- **ITCSS:** ordem da cascata do genérico para o específico.

Não introduzir outro bundler, CSS Modules, `@layer` ou framework visual no mesmo
incremento sem decisão explícita e teste de migração.

## Invariantes

1. `cssModules` permanece `false` em `scripts/build-css.mjs`.
2. `entries/<pagina>.css` declara somente imports e sua ordem é contratual.
3. `bundles/*.min.css` é gerado, ignorado pelo Git e nunca editado.
4. Módulos de `pages/<pagina>/` não são importados por outra página.
5. Componentes compartilhados permanecem em `components/` e fora do bundle
   quando a posição relativa atual precisa ser preservada.
6. `theme.css` permanece depois do bundle e não recebe layout estrutural.
7. Todo `url()` local emitido precisa resolver para um recurso existente.
8. Separação física não altera seletor, declaração, especificidade ou ordem.
9. Refinamento visual e deduplicação acontecem em checkpoint posterior.

## Ordem do template

A ordem precisa ser conferida por página. Os padrões atuais são:

```text
header compartilhado → bundle → theme
bundle → sidebar compartilhada → theme
bundle → oauth-login compartilhado → theme
```

Não mova um componente para dentro do bundle apenas para reduzir tags. A ordem é
protegida por `FrontendArchitectureTest` e pode ser diferente conforme a página.

## Protocolo de modularização

### 1. Registrar a fonte

- confirmar branch, worktree e arquivo original;
- obter contagem de linhas e hash ou usar o blob de `HEAD` como referência;
- mapear blocos por responsabilidade sem editar valores;
- identificar `@import`, `url()`, media queries e estilos compartilhados.

### 2. Dividir sem corromper

- preferir patches pequenos e revisáveis;
- se uma divisão mecânica for necessária, declarar destinos e intervalos
  explicitamente;
- no PowerShell, gravar texto com `UTF8Encoding(false)`; não confiar na
  codificação padrão de `Out-File` ou `Set-Content`;
- não carregar e regravar o arquivo inteiro apenas para normalizar formatação;
- preservar todos os blocos e remover somente EOF vazio se a barreira exigir.

Depois da divisão, compare cada linha concatenada com a fonte. Contagem igual
não basta: o incidente de 2026 demonstrou que arquivos contaminados podem manter
o mesmo tamanho.

### 3. Conectar o pipeline

1. criar `entries/<pagina>.css` com os imports ordenados;
2. registrar entrada e saída em `scripts/build-css.mjs`;
3. apontar o template para `bundles/<pagina>.min.css`;
4. preservar links de componentes e `theme.css` na posição original;
5. registrar módulos e posição compartilhada em `FrontendArchitectureTest`;
6. atualizar o status no guia de arquitetura CSS.

### 4. Validar

```powershell
npm.cmd run build:css
npm.cmd run check:css
.\mvnw.cmd "-Dtest=FrontendArchitectureTest,ResourceIntegrityTest" test
git diff --check
powershell.exe -NoProfile -ExecutionPolicy Bypass `
  -File .\scripts\git\verificar-integridade.ps1 -Mode Repository
```

Também verificar:

- igualdade linha a linha com a fonte na separação física;
- ausência de `<<<<<<<`, `>>>>>>>`, NUL, UTF-8 inválido e mojibake;
- recursos locais encontrados pelo bundle;
- desktop, notebook, tablet, celular, foco, modal e estados de erro;
- tema padrão e ao menos uma variação whitelabel quando aplicável.

O commit só acontece após validação visual. O Verifly inspeciona o SHA com
worktree limpa; portanto, sua aprovação ocorre depois do commit e antes do push.

## Sinais de bloqueio

Pare a refatoração quando ocorrer:

- diferença de conteúdo fora de comentários ou EOF previamente explicados;
- mudança de tamanho do bundle sem causa compreendida;
- `check:css` divergente;
- seletor ausente, especificidade alterada ou componente compartilhado duplicado;
- tema sobrescrito depois da mudança de ordem;
- texto acentuado transformado em sequências incompatíveis com o UTF-8 esperado;
- bundle ou mapa gerado preparado para commit.

Não “corrija” vários sintomas até o teste passar. Restaure a última fonte
íntegra, isole a primeira divergência e reaplique a divisão.

## Estado da migração

| Estado | Páginas/arquivos |
| --- | --- |
| Bundled | portal, usuários, empréstimos, reservas, repositório, acervo, estante, login, cadastro, página inicial e perfil |
| Legado pendente | nenhum CSS específico de página |
| Compartilhado | header, sidebar, OAuth, tema, toast, loader, changelog e preferências |

O retorno de `style.css`, `cadastro.css` ou `perfil*.css` na raiz é bloqueado por
`FrontendArchitectureTest`. Atualize esta tabela no mesmo checkpoint em que uma
nova página entrar no pipeline.
