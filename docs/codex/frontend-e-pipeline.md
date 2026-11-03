# Frontend e pipeline

## Regra de localização

| Recurso | Compartilhado | Exclusivo |
| --- | --- | --- |
| HTML | `templates/fragments/` | `templates/<contexto>/<modulo>/` |
| CSS | `static/css/components/` | `static/css/pages/<pagina>/` |
| JS | `static/js/compartilhado/` | `static/js/<feature>/` |
| assets | URL pública estável | mover só com compatibilidade |

Shell de rota pertence a `templates/portal/` ou `templates/biblioteca/`,
organizado por módulo funcional. Login e cadastro são identidade central e
ficam em `portal/autenticacao/`. Partes exclusivas ficam em `partes/` junto ao
shell que as consome. Preservar `id`, `name`, `data-*`, `aria-*`, `th:*`,
`sec:*`, forms, CSRF, ordem de scripts e contexto Thymeleaf.

`fragments/` não é depósito de qualquer trecho: contém somente reutilização
entre páginas. Componentes compostos compartilhados podem ter subdiretório
explicitamente protegido por teste.

A raiz de `templates/` aceita somente `portal/`, `biblioteca/` e `fragments/`.
Movimentar um shell exige atualizar a view name do controller, referências
Thymeleaf, testes de arquitetura e renderização das rotas.

## ES Modules

```text
js/<feature>/
├── orquestrador.js
├── api/
├── regras/
└── componentes/
```

- `api`: HTTP;
- `regras`: funções sem DOM/rede;
- `componentes`: estado/interação de uma região;
- raiz: composição e inicialização;
- `compartilhado`: consumo por múltiplas features.

Evitar `components-<feature>`, API/regra na raiz e dependência de
`compartilhado` para domínio.

## CSS

- Lightning CSS: compilação;
- BEM: componentes novos;
- SMACSS: responsabilidade;
- ITCSS: ordem da cascata.

Invariantes:

1. `cssModules: false`;
2. `entries/*.css` contém imports em ordem contratual;
3. `bundles/*.min.css` é gerado/ignorado;
4. página não importa módulo de outra página;
5. compartilhado fica em `components`;
6. componente composto ganha diretório; singleton fica arquivo;
7. `theme.css` carrega depois do bundle;
8. `url()` local precisa existir;
9. separação não muda seletor, valor, especificidade ou ordem;
10. refinamento visual ocorre em checkpoint posterior.

Componentes atuais:

```text
components/
├── header/{foundation,notifications,account,responsive}.css
├── sidebar/foundation.css
├── preferences/*.css
├── toast.css
├── page-loader.css
└── theme.css
```

## Modularização mecânica

1. registrar fonte, hash/blob e contagem;
2. mapear blocos, imports, URLs e media queries;
3. mover lote coeso sem refinar;
4. usar UTF-8 explícito no Windows;
5. comparar conteúdo com a fonte, não apenas tamanho;
6. atualizar entradas, templates, imports e testes;
7. compilar e validar;
8. somente depois deduplicar/renomear.

Comandos:

```powershell
npm.cmd run build:css
npm.cmd run check:css
npm.cmd run test:js
.\mvnw.cmd "-Dtest=FrontendArchitectureTest,ResourceIntegrityTest" test
git diff --check
```

Validar desktop, notebook, tablet, celular, foco, teclado, modal, erro e ao menos
dois temas quando aplicável.

## Assets

`static/img` e `static/uploads` podem estar em CSS, banco, migrations ou
conteúdo publicado. Caminho é contrato. Migração exige inventário, fallback ou
redirect e teste de dados persistidos.

## Bloqueios

Pare em bundle divergente, import ausente, ID perdido, URL quebrada, mojibake,
mudança de especificidade ou visual inesperado. Restaure a fonte íntegra e
reaplique o primeiro corte.
