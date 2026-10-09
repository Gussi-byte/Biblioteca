# Refatoração e modularização do frontend

## Objetivo

Esta refatoração reorganizou o JavaScript da aplicação para reduzir acoplamento,
eliminar implementações duplicadas e estabelecer fronteiras previsíveis entre
acesso HTTP, regras, apresentação e coordenação das páginas.

O trabalho foi realizado na branch `refactor/refatoracao-geral` e consolidado
nos commits:

- `87647b0` — implementação modular do frontend;
- `4847f1e` — testes JavaScript e proteções estruturais;
- `a4c93fa` — atualização da arquitetura e do diagnóstico de qualidade.

## Problemas tratados

Antes da alteração, os principais scripts combinavam no mesmo arquivo:

- chamadas HTTP e tratamento de CSRF;
- regras de filtragem e transformação de dados;
- criação e atualização de elementos HTML;
- controle de formulários, modais e foco;
- estado da página e coordenação de eventos.

Também existiam utilitários repetidos, comunicação por propriedades de
`window`, handlers JavaScript inline e mais de uma implementação para alguns
comportamentos, como a sidebar móvel.

## Arquitetura adotada

A interface passou a usar módulos ES nativos, sem empacotador e sem novas
dependências de produção.

```text
template Thymeleaf (`type="module"`)
                 ↓
arquivo de entrada da página
                 ↓
funcionalidades do fluxo
       ┌─────────┼─────────┐
       ↓         ↓         ↓
      API      regras   apresentação
                 ↓
componentes compartilhados
```

As responsabilidades seguem estas convenções:

| Local | Responsabilidade |
| --- | --- |
| `js/*.js` | Inicializar e coordenar o fluxo de uma página |
| `js/components` | Oferecer componentes reutilizáveis e capacidades transversais |
| `js/funcionalidades/<fluxo>/api-*.js` | Concentrar endpoints, CSRF e leitura de respostas |
| `js/funcionalidades/<fluxo>/regras-*.js` | Manter funções puras e regras testáveis |
| `js/funcionalidades/<fluxo>/*painel*.js` | Renderizar e controlar uma região da interface |
| `js/funcionalidades/<fluxo>/*modal*.js` | Controlar ciclo de vida, foco e processamento de um diálogo |

Os arquivos de entrada permanecem necessários mesmo quando pequenos. Eles são
o ponto de composição dos módulos e não devem voltar a concentrar detalhes de
DOM ou transporte HTTP.

## Alterações compartilhadas

- utilitários de texto, datas, capas e respostas HTTP foram centralizados em
  `components/biblioteca.js`;
- CSRF e toast passaram a expor módulos ES;
- login e cadastro compartilham `components/campo-senha.js`;
- scripts consumidores passaram a declarar dependências com `import`;
- handlers inline e APIs internas publicadas em `window` foram removidos;
- comunicação entre avatar e perfil passou a usar o evento semântico
  `perfil:usuario-carregado`;
- `window.Cropper` permanece como exceção intencional por ser fornecido pelo
  WebJar do Cropper.js.

## Alterações por fluxo

### Repositório de obras

O antigo `repositorio.js` foi reduzido de aproximadamente 925 para 124 linhas.
O arquivo agora coordena ações, enquanto os detalhes vivem em:

- `api-obras.js`: consulta, atualização e exclusão;
- `filtros-obras.js`: busca e contadores;
- `formulario-obra.js`: campos, categorias, capa e zoom;
- `modal-exclusao-obra.js`: confirmação, foco e processamento;
- `regras-formulario-obra.js`: normalização e validação do formulário.

O controle duplicado da sidebar foi removido. A sidebar administrativa é
controlada somente por `components/sidebar.js`.

### Empréstimos

`emprestimos.js` foi reduzido de 924 para 448 linhas.

- `api-emprestimos.js` concentra o contrato HTTP;
- `regras-emprestimos.js` concentra filtros, resumos e estados;
- `painel-emprestimos.js` controla filtros, abas, indicadores e tabela.

O resumo de devoluções mensais passou a considerar a data real de devolução.
Registros sem data também deixaram de ser descartados quando nenhum filtro de
período foi informado.

### Reservas e renovações

Os fluxos público e administrativo foram organizados em
`funcionalidades/reservas`.

- `perfil-reservas.js`: 628 para 79 linhas;
- `emprestimos-reservas.js`: 499 para 229 linhas;
- `api-minhas-reservas.js`: consulta e cancelamento do usuário;
- `api-solicitacoes.js`: reservas e renovações administrativas;
- `painel-reservas-perfil.js`: cartões e estados do perfil;
- `modal-cancelamento-reserva.js`: confirmação de cancelamento;
- `fila-solicitacoes.js`: fila unificada de solicitações pendentes.

As decisões continuam sendo validadas pelo backend. A interface apenas reflete
permissões e transições informadas pela API.

### Preferências e identidade visual

`components/preferences.js` foi reduzido de 1.138 para 660 linhas.

- `api-identidade-visual.js` concentra a persistência multipart;
- `regras-identidade-visual.js` define temas, destinos e o contrato enviado;
- `editor-recorte.js` encapsula Cropper, prévia, dimensões e ciclo do modal.

O arquivo principal mantém a galeria e coordena o resultado devolvido pelo
editor, sem conhecer os detalhes internos do recorte.

### Notificações

O componente foi reduzido de 665 para 572 linhas com a extração de:

- `api-notificacoes.js`, responsável pelo transporte;
- `regras-notificacoes.js`, responsável por contagem, atualização imutável e
  validação de destinos.

Destinos externos, URLs relativas a protocolo e esquemas executáveis são
rejeitados antes da navegação.

## Testes e proteções

Foi criado um `package.json` sem dependências adicionais, usando o executor
nativo do Node.js.

A suíte possui:

- 23 testes JavaScript;
- 123 testes Java;
- 18 verificações de integridade de recursos incluídas na suíte Java.

Os testes estruturais verificam:

- existência dos módulos importados;
- ausência das APIs internas antigas em `window`;
- ausência de handlers inline nos templates;
- carregamento correto dos scripts como módulos;
- contratos necessários ao editor de identidade visual.

Comandos de validação:

```powershell
npm run test:js
.\mvnw.cmd clean verify
```

O checkpoint foi concluído com as duas suítes aprovadas e `BUILD SUCCESS`.

## Compatibilidade preservada

- endpoints e contratos do backend não foram renomeados;
- IDs, classes CSS e atributos HTML publicados foram mantidos;
- criação de novas obras continua usando o formulário MVC existente;
- atualização e exclusão continuam usando as APIs REST;
- autenticação, CSRF e regras de autorização não foram flexibilizados;
- não foi introduzido bundler ou framework JavaScript.

## Como continuar a modularização

Para cada arquivo restante:

1. identificar transporte, regras, apresentação e estado;
2. extrair primeiro a API e as funções puras;
3. encapsular painéis e modais com callbacks semânticos;
4. manter o arquivo de entrada como composição do fluxo;
5. criar testes somente para regras, contratos ou riscos que justifiquem a
   manutenção adicional;
6. executar as duas suítes antes de integrar a mudança.

Os próximos candidatos prioritários são `perfil-dados.js`, `acervo.js`,
`components/notifications.js` e `perfil-avatar.js`. Os scripts ativos em formato
legado (`script.js`, `components/header.js`, `components/sidebar.js` e
`perfil-abas.js`) devem ser convertidos para módulos antes de qualquer remoção.

## Critérios para remover arquivos antigos

Um JavaScript só pode ser removido quando:

- não é carregado por nenhum template;
- não é importado por outro módulo;
- sua responsabilidade já está coberta por uma implementação ativa;
- os testes e o smoke test das páginas relacionadas continuam aprovados.

Na auditoria realizada neste checkpoint, nenhum arquivo JavaScript estava
órfão. Os pontos de entrada pequenos devem permanecer.
