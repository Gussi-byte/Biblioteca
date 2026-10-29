# Arquitetura CSS

## Objetivo

Organizar os estilos por responsabilidade, reduzir arquivos monolíticos e tornar
a cascata previsível. O Lightning CSS reúne os módulos de cada página em um
bundle minificado durante o build, sem alterar os nomes de classes.

## Responsabilidades das ferramentas e convenções

O projeto mantém responsabilidades distintas e pragmáticas:

1. **Lightning CSS** é a ferramenta oficial de compilação. Responde por
   bundling, minificação e transformações de compatibilidade.
2. **BEM** é a convenção preferencial para componentes novos. Classes legadas
   não precisam ser renomeadas apenas para aderir ao padrão.
3. **SMACSS** é a referência para separar responsabilidades entre estilos
   globais, componentes, estados e identidade visual institucional.
4. **ITCSS** orienta a organização e a previsibilidade da cascata, sem impor uma
   estrutura de sete camadas quando ela não trouxer benefício concreto.

CSS custom properties preservam os tokens e o whitelabel definido pelo tema.
Essas convenções não exigem a reescrita imediata dos seletores legados.

## Camadas

A ordem conceitual dos estilos é:

1. **Theme/tokens**: cores, superfícies, tipografia e demais decisões do
   whitelabel.
2. **Foundation**: reset, elementos globais e composição principal da página.
3. **Layout**: regiões estruturais sem regra de negócio visual específica.
4. **Components**: cartões, tabelas, filtros, modais e outros blocos reutilizáveis.
5. **Page**: particularidades de uma tela ou fluxo.
6. **State/motion/responsive**: estados, animações e adaptações carregadas por
   último quando ainda dependem da cascata legada.

Não será introduzido `@layer` durante a primeira migração. Regras sem camada têm
precedência diferente de regras dentro de camadas, o que poderia alterar a
interface mesmo sem mudança nos valores.

## Organização de diretórios

```text
static/css/
├── entries/       ordem declarativa dos módulos de cada página
├── pages/         estilos pertencentes a uma página
├── components/    estilos compartilhados e independentes
└── bundles/       saída gerada e ignorada pelo Git
```

Arquivos dentro de `pages/<pagina>/` não devem ser consumidos por outras telas.
Quando um bloco possuir a mesma semântica em pelo menos duas páginas, ele pode
ser promovido para `components/` em uma alteração separada e testada.

Todas as folhas específicas de página estão no pipeline: portal, usuários,
empréstimos, reservas administrativas, repositório, acervo, estante, login,
cadastro, página inicial e perfil. Os antigos monólitos `style.css`, `cadastro.css` e
`perfil*.css` foram substituídos por módulos; estilos realmente compartilhados
continuam em `components/`.

## Ordem de carregamento e bundles

Cada arquivo em `entries/` declara seus módulos com `@import` na ordem exata da
cascata. Esses imports são resolvidos pelo Lightning CSS durante o build e não
chegam ao navegador como requisições sequenciais. O template consome somente o
bundle correspondente à página.

A ordem dos imports faz parte do contrato arquitetural e é protegida por
`FrontendArchitectureTest`. Uma migração deve preservar a ordem relativa dos
blocos presentes no arquivo original.

Estilos compartilhados, como `header.css`, `sidebar.css` e `oauth-login.css`,
continuam separados para preservar reutilização e ordem relativa.

`theme.css` é carregado depois do bundle. Ele aplica aliases semânticos do
whitelabel sobre valores legados; antecipá-lo pode permitir que a página
sobrescreva o tema institucional. Não coloque layout estrutural nesse arquivo.

CSS Modules permanece explicitamente desabilitado. Ativá-lo exigiria uma decisão
arquitetural própria, pois a transformação dos nomes de classes afetaria HTML e
JavaScript.

## Build dos estilos

Depois de instalar as dependências com `npm.cmd ci`, use:

```powershell
npm.cmd run build:css
npm.cmd run check:css
```

`build:css` compila e minifica todas as entradas. `check:css` recompila em memória
e falha se um bundle estiver ausente ou diferente do resultado esperado. Durante
os dois comandos, cada `url()` local emitido também deve resolver para um arquivo
existente. Os bundles ficam ignorados pelo Git e nunca devem ser editados
manualmente.

O GitHub Actions executa o build antes dos testes Java. O Dockerfile possui um
estágio Node isolado e copia somente os bundles resultantes para o estágio Java.

Ao introduzir um `url()` local para imagem ou fonte, valide o recurso no bundle
e no navegador.

## Convenção de nomes

Componentes novos seguem BEM quando possuem partes ou variações:

```css
.user-actions-menu { }
.user-actions-menu__trigger { }
.user-actions-menu__content { }
.user-actions-menu--compact { }
```

Regras:

- nomes descrevem a responsabilidade, não a aparência momentânea;
- evitar seletores baseados na árvore completa do HTML;
- evitar IDs para estilização;
- estados funcionais usam `is-*`, `has-*` ou atributos semânticos;
- não criar sufixos de versão como `-v2`, `-novo` ou `-final`;
- `!important` exige justificativa e não deve ser usado para corrigir ordem de
  carregamento.

## Responsividade

Durante a migração de arquivos legados, `responsive.css` pode ser mantido como o
último módulo da página para preservar a cascata. Componentes novos devem manter
suas media queries próximas das regras que elas modificam. A separação posterior
de um `responsive.css` legado deve acontecer somente após equivalência visual.

## Processo de migração

1. Separe fisicamente sem alterar seletores, valores ou ordem.
2. Registre os imports, o build, o template e o teste arquitetural.
3. Compile, compare a saída e valide recursos e breakpoints.
4. Faça deduplicação ou mudança visual somente em refinamento posterior.

Separação e refinamento em commits diferentes tornam regressões rastreáveis.

## Critérios de conclusão

Uma modularização está pronta quando:

- a página mantém a mesma apresentação e comportamento;
- nenhum seletor ou valor foi alterado na etapa de separação física;
- os arquivos são carregados em ordem explícita;
- o bundle é reproduzível e `npm.cmd run check:css` passa;
- CSS Modules permanece desabilitado;
- caminhos relativos usados por `url()` continuam válidos após a compilação;
- os testes de arquitetura e integridade de recursos passam;
- a suíte funcional relacionada passa;
- a barreira de integridade e, antes do commit, o Verifly aprovam o estado.
