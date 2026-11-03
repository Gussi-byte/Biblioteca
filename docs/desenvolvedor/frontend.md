# Frontend

## Estrutura

```text
templates/
├── portal/
│   ├── inicio.html
│   └── autenticacao/             login e cadastro centrais
├── biblioteca/
│   ├── inicio.html
│   ├── acervo/                   catálogo, estante e administração
│   ├── circulacao/               empréstimos e reservas
│   └── usuario/                  perfil e gestão institucional
└── fragments/                    componentes realmente compartilhados

static/js/
├── compartilhado/
└── <feature>/
    ├── <orquestrador>.js
    ├── api/
    ├── regras/
    └── componentes/

static/css/
├── entries/                      ordem da cascata
├── pages/<pagina>/               estilos exclusivos
├── components/                   estilos compartilhados
└── bundles/                      saída gerada
```

Os shells ficam dentro do contexto e do módulo funcional. `fragments/` é
reservado a elementos reutilizados entre páginas; partes exclusivas permanecem
ao lado do seu shell, em `partes/`. Não crie páginas HTML soltas na raiz de
`templates/`.

No JavaScript, `api` contém transporte, `regras` funções sem DOM/rede,
`componentes` controla regiões da interface e a raiz inicializa a feature.

## CSS

Responsabilidades adotadas:

- Lightning CSS: bundling, minificação e compatibilidade;
- BEM: convenção preferencial para componentes novos;
- SMACSS: separação por responsabilidade;
- ITCSS: ordem explícita da cascata.

`entries/<pagina>.css` contém somente imports em ordem contratual.
`bundles/*.min.css` é gerado, ignorado pelo Git e nunca editado. CSS Modules
permanece desabilitado.

Componentes compostos recebem pasta própria:

```text
components/header/
├── foundation.css
├── notifications.css
├── account.css
└── responsive.css
```

Singletons, como `toast.css`, permanecem arquivos. Não crie uma pasta sem uma
responsabilidade composta real.

`theme.css` é carregado depois do bundle para aplicar o whitelabel. Não coloque
layout estrutural nele.

## Nomenclatura

BEM para código novo:

```text
bloco
bloco__elemento
bloco--modificador
is-estado / has-estado
```

Prefira nomes de responsabilidade: `message-dialog`, `loan-form`,
`availability`. Evite `novo`, `v2`, `final`, cores ou datas.

## Build

```powershell
npm.cmd ci
npm.cmd run build:css
npm.cmd run check:css
npm.cmd run test:js
.\mvnw.cmd "-Dtest=FrontendArchitectureTest,ResourceIntegrityTest" test
```

O build valida também cada `url()` local. GitHub Actions e Docker recompilam
os bundles.

## Alterações seguras

1. localize consumidores e contratos (`id`, `data-*`, `th:*`, imports);
2. separe fisicamente sem mudar comportamento;
3. preserve ordem, especificidade, bindings e URLs;
4. atualize shell, entrada, build e teste no mesmo checkpoint;
5. valide desktop, notebook, tablet, celular, foco, tema e erros;
6. só depois faça refinamento visual ou deduplicação.

Não mova `static/img` ou `static/uploads` por estética: URLs podem existir em
CSS, banco ou conteúdo publicado. Migração exige compatibilidade.

Critério de conclusão: bundle reproduzível, testes aprovados,
`git diff --check`, barreira de integridade e validação visual.
