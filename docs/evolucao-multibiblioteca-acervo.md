# Evolução multibiblioteca e do acervo

## Status

Decisão aceita para orientar as migrations posteriores à V3. Este documento
define os limites do próximo incremento, mas não cria antecipadamente uma nova
migration. O SQL só deve ser versionado junto do código e dos testes que o
consomem.

## Contexto atual

A V2 criou `bibliotecas` e `usuario_biblioteca`. A V3 preservou a chave da
instituição existente e definiu sua identidade como `Biblioteca Municipal`, com
o slug `biblioteca-municipal`.

O modelo atual ainda possui duas limitações importantes:

- `Obra` reúne dados da obra, da edição e da cópia física, inclusive ISBN,
  edição e disponibilidade;
- configurações visuais, empréstimos e reservas ainda não usam uma fronteira
  institucional completa.

A evolução deve preservar o funcionamento atual enquanto esses conceitos são
separados.

## Decisões

### 1. Fronteira institucional

- `Usuario` continua representando a identidade global de autenticação.
- `VinculoUsuarioBiblioteca` define perfil, estado e permissões do usuário em
  cada instituição.
- comandos protegidos não devem confiar em um `bibliotecaId` arbitrário enviado
  pelo cliente.
- um componente central resolverá a biblioteca ativa e validará o vínculo do
  usuário antes de executar operações administrativas.
- na primeira etapa, `biblioteca-municipal` será o contexto padrão explícito.
  Resolução por domínio, subdomínio ou seleção do usuário será acrescentada sem
  alterar os serviços de negócio.

### 2. Propriedade dos dados

Para evitar que uma instituição altere acidentalmente o catálogo de outra, as
obras cadastradas ou importadas pertencem a uma biblioteca. Edições e exemplares
herdam essa fronteira por seus relacionamentos.

| Informação | Escopo |
| --- | --- |
| conta e autenticação do usuário | global |
| perfil e situação do usuário | por biblioteca |
| obra, edição, exemplar e categorias locais | por biblioteca |
| empréstimo, reserva e renovação | por biblioteca |
| tema, marca, textos e contatos | por biblioteca |
| credenciais técnicas e configuração do processo | global |

Toda consulta de dados institucionais deve partir da biblioteca ativa. O nome da
biblioteca deve aparecer nos índices usados nas consultas mais frequentes.

### 3. Modelo bibliográfico

```text
Biblioteca 1 ── N Obra 1 ── N Edicao 1 ── N Exemplar 1 ── N Emprestimo
                                  │              ↑
                                  └── N Reserva ─┘ alocação opcional
```

- **Obra** representa o conteúdo intelectual: título, subtítulo, descrição,
  autores e categorias.
- **Edicao** representa uma publicação identificável: ISBN, editora, idioma,
  ano, número da edição, volume, páginas, capa e referências externas.
- **Exemplar** representa uma unidade administrada pela instituição: tombo ou
  código de barras, localização, condição, situação de circulação e datas de
  aquisição ou baixa.
- a disponibilidade é calculada a partir dos exemplares; não permanece como
  estado da obra.
- identificadores de provedores externos ficam na edição ou em uma tabela de
  referências externas, nunca como chave primária interna.

### 4. Circulação

- empréstimo sempre referencia um exemplar específico;
- reserva referencia uma edição;
- quando a reserva for aprovada ou atendida, um exemplar disponível da edição
  é alocado com controle concorrente;
- a interface poderá agrupar edições por obra, mas deve preservar qual edição
  foi reservada;
- empréstimos e reservas nunca podem consumir exemplares de outra biblioteca.

Reservar por edição mantém a equivalência com os registros atuais, que possuem
um ISBN e uma edição, e permite evoluir posteriormente para reservas mais amplas
por obra sem perder a escolha bibliográfica inicial.

### 5. Integrações de catálogo

A aplicação usará um contrato interno de consulta bibliográfica. Open Library,
Google Books ou outro fornecedor serão adaptadores desse contrato.

- a busca externa não substitui o cadastro manual;
- a importação cria ou complementa dados da biblioteca ativa somente após
  revisão do operador;
- ISBN normalizado, fornecedor e identificador externo ajudam a detectar
  duplicações;
- falhas, limites e indisponibilidade do fornecedor não podem impedir o uso do
  acervo local.

## Estratégia de transição

A alteração seguirá expansão, migração e contração:

1. **Institucionalizar:** introduzir o contexto da biblioteca ativa e associar
   obras e preferências existentes à Biblioteca Municipal.
2. **Expandir:** criar as estruturas de edição e exemplar sem remover as colunas
   atuais de `obras`.
3. **Preencher:** converter cada obra atual em uma edição e um exemplar,
   comparando contagens e chaves antes e depois.
4. **Migrar a aplicação:** mudar consultas, API, reservas e empréstimos para o
   novo modelo, mantendo compatibilidade apenas durante a transição.
5. **Contrair:** remover colunas e chaves antigas em uma migration posterior,
   somente depois de um release estável e de uma verificação do banco remoto.

Cada etapa deve ter sua própria migration e seus testes. Uma migration aplicada
não pode ser alterada, renumerada ou reutilizada.

## Próximo incremento implementável

O próximo PR de código terá apenas a fundação institucional:

1. criar o resolvedor central da biblioteca ativa com slug padrão configurável;
2. validar vínculos administrativos no servidor;
3. associar obras e preferências globais existentes à Biblioteca Municipal;
4. aplicar filtros institucionais nos novos pontos de acesso;
5. provar com testes que uma biblioteca não lê nem altera dados de outra;
6. criar a próxima migration somente junto dessa implementação e do backfill;
7. validar H2, PostgreSQL e o histórico Flyway no CI.

Edição, exemplar e circulação ficam no incremento seguinte. Essa separação evita
misturar isolamento institucional com a mudança do modelo de empréstimos.

## Critérios de segurança para migrations

- mudanças estruturais destrutivas exigem backup pré-migração específico;
- migrations aditivas devem preceder remoções;
- o backfill deve ser idempotente dentro da mesma transação quando o PostgreSQL
  permitir;
- restrições `NOT NULL` e chaves estrangeiras entram somente após o backfill;
- o deploy deve validar versões, contagens essenciais e saúde da aplicação;
- o rollback operacional deve restaurar o backup ou usar uma migration corretiva,
  nunca editar uma versão já publicada.

## Fora do escopo imediato

- seleção de biblioteca pelo usuário;
- roteamento por subdomínio ou domínio personalizado;
- compartilhamento de registros bibliográficos entre instituições;
- fila de reserva que aceite qualquer edição de uma obra;
- sincronização automática e bidirecional com catálogos externos.

Esses itens continuam possíveis porque o contexto institucional, a API interna
e os adaptadores externos terão fronteiras explícitas.
