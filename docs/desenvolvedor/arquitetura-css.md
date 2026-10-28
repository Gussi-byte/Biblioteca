# Arquitetura CSS

## Objetivo

Organizar os estilos por responsabilidade, reduzir arquivos monolíticos e tornar
a cascata previsível sem introduzir uma etapa obrigatória de build no frontend.

O projeto adota uma combinação pragmática de:

- **SMACSS/ITCSS** para separar responsabilidades e ordenar a cascata;
- **BEM** para nomear partes internas de componentes novos;
- **CSS custom properties** para preservar o whitelabel definido pelo tema.

Essa combinação é uma convenção arquitetural, não uma exigência de reescrever
imediatamente os seletores legados.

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
├── components/              # Componentes compartilhados e independentes
│   ├── header.css
│   ├── sidebar.css
│   └── theme.css
└── pages/                   # Estilos pertencentes a uma página
    ├── usuarios/
    │   ├── foundation.css
    │   ├── metrics.css
    │   ├── directory.css
    │   ├── message-dialog.css
    │   ├── motion.css
    │   └── responsive.css
    └── emprestimos/
        ├── foundation.css
        ├── controls.css
        ├── metrics.css
        ├── filters.css
        ├── table.css
        ├── dialog-shell.css
        ├── loan-form.css
        ├── responsive.css
        ├── empty-state.css
        ├── reservation-requests.css
        ├── tabs-refresh.css
        ├── requests-responsive.css
        └── renewal-requests.css
```

Arquivos dentro de `pages/<pagina>/` não devem ser consumidos por outras telas.
Quando um bloco possuir a mesma semântica em pelo menos duas páginas, ele pode
ser promovido para `components/` em uma alteração separada e testada.

## Ordem de carregamento

Os módulos são ligados diretamente pelo template na ordem necessária. Evitamos
`@import`, pois ele esconde dependências e pode criar carregamento sequencial.

A ordem dos `<link>` faz parte do contrato da página. Uma migração deve preservar
a ordem relativa dos blocos presentes no arquivo original.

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

Cada página passa por duas etapas independentes:

### 1. Separação física

- mover blocos sem alterar seletores ou declarações;
- preservar a ordem original;
- não deduplicar regras;
- validar que todos os recursos são encontrados;
- comparar a interface nos breakpoints relevantes.

### 2. Refinamento

- consolidar seletores repetidos;
- reduzir especificidade e `!important`;
- aproximar media queries dos componentes;
- promover componentes realmente compartilhados;
- remover regras obsoletas somente com evidência de que não são utilizadas.

Misturar as duas etapas dificulta identificar se uma regressão veio da cascata
ou de uma mudança visual.

## Critérios de conclusão

Uma modularização está pronta quando:

- a página mantém a mesma apresentação e comportamento;
- nenhum seletor ou valor foi alterado na etapa de separação física;
- os arquivos são carregados em ordem explícita;
- os testes de arquitetura e integridade de recursos passam;
- a suíte funcional relacionada passa;
- a barreira de integridade e, antes do commit, o Verifly aprovam o estado.
