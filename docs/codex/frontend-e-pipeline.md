# Frontend e pipeline de assets

## Estrutura e contratos

Use templates/portal e templates/biblioteca para seus contextos.
Fragmentos compartilhados exigem consumo real; partes exclusivas ficam próximas
do shell da página. Mover um template exige atualizar view names de controllers,
imports Thymeleaf e testes, preservando a URL pública quando não há mudança de rota.

IDs, names, data-*, ARIA, sec:*, th:* e URLs são contratos.
Preserve o bootstrap de aparência e CSRF no início do head:
materializar a sessão depois de começar a resposta pode truncar o HTML.

## ES Modules e transporte

- Organize por funcionalidade: api, regras puras, componentes DOM e inicializador.
  Imports usam .js; evite handlers inline e estado de negócio em window.
- Reutilize [http.js](../../src/main/resources/static/js/compartilhado/api/http.js).
  Preserve CSRF, contexto de navegação e interpretação de ProblemDetail.
  Exiba mensagem/detail segura; não despeje HTML ou resposta bruta no toast.
- Criação de conta só confirma sucesso com o status e JSON esperados, incluindo ID.
  Redirecionamento, HTML ou resposta vazia não são confirmação de cadastro.
- Formulários com credenciais têm method POST explícito também sem JavaScript;
  nunca deixar o fallback enviar campos por GET.
- Não interpolar entrada em innerHTML. Prefira textContent e criação segura
  de elementos. Links dinâmicos validam destino, esquema e contexto.
- Inicialização é idempotente por elemento. Remova listeners, timers,
  assinaturas e Object URLs quando o componente termina.
- Respostas antigas não sobrescrevem estado recente. Após uma mutação,
  uma consulta iniciada antes dela não pode desfazer a confirmação.
- Timeout de comando não prova rollback. Não repetir mutações automaticamente.
  Pare polling/atividade conforme ciclo de vida e visibilidade da página.

A central de notificações separa apresentação, atualização e coordenação.
Destinos de notificações devem ser internos e válidos; recusar esquemas
externos, //, barras invertidas e caracteres de controle.

Confirmação de cancelamento de reserva é compartilhada por acervo e perfil:
fragmento fragments/modal-cancelamento-reserva, componente ES em reserva/componentes
e CSS em components/reservation-cancel-modal.css, importado pelos dois bundles.
O diálogo nativo abre sem enviar comando, inicia o foco em Voltar e o devolve
à ação da obra após atualizar a lista. Bloqueia clique duplo e fechamento durante
o comando; erro permanece visível no diálogo. Resposta perdida exige releitura,
sem repetição automática de POST/PATCH. Reservar e cancelar reutilizam o cliente
reserva/api com CSRF, contexto e validação da resposta.

## Catálogo paginado

O cliente consome somente a página atual de /api/acervo. Contadores laterais
vêm de /api/acervo/filtros e representam a instituição inteira, sem depender
dos itens visíveis. Carregar mais categorias não perde seleções existentes.
Não manter fallback que baixe todas as páginas ou faça filtro/ordem local.

Busca aguarda 250 ms; nova consulta invalida a anterior imediatamente. IDs de
reserva são consultados apenas para os cards visíveis, sem reutilizar histórico
completo. Enquanto a leitura não é confirmada, bloquear ações de reserva,
preservando Detalhes. Após reservar/cancelar, releia página e estado pessoal,
preservando filtros, tamanho e modo visual. Erro não fabrica disponibilidade.
Quando uma leitura falha, identificar os dados preservados como anteriores;
não apresentar a contagem antiga como resultado confirmado da nova busca.
O retorno pelo cache de navegação também exige atualização da página.

## CSS e build

Fontes em static/css; componentes reutilizados em components e estilos de
tela em pages. Entradas em entries controlam a ordem dos imports.
Lightning CSS é a ferramenta oficial; bundles é saída gerada e ignorada.

BEM orienta nomes novos; SMACSS separa responsabilidades e ITCSS organiza
cascata/especificidade. Não são exigência de renomear todo legado ou criar
uma quantidade fixa de pastas. CSS Modules continua desativado.
Evite !important para encobrir erro de ordem ou de escopo.

```powershell
npm.cmd run build:css
npm.cmd run check:css
```

Maven não gera CSS. Docker e CI devem executar o mesmo pipeline.
Novo url() exige verificar os arquivos copiados no estágio frontend do
[Dockerfile](../../Dockerfile). Não editar bundle pronto como correção.

## Temas e carregamento

Portal tem identidade neutra; biblioteca tem white label.
theme.css institucional vem após o bundle, com tokens de cor,
sem incorporar layout estrutural nem inverter fotos/logotipos.

O bootstrap clássico externo portal/tema-inicial.js é uma exceção intencional
aos módulos: aplica aparência antes da pintura. Não mover regra de negócio
para esse bootstrap. Preserve marcadores de tema no HTML antes dos estilos.

Preferência autenticada pertence à conta; preferência de visitante é local.
Não herdar silenciosamente a preferência de outra conta.
O controle de tema reserva seu espaço durante o carregamento para evitar
mudança do número de ícones e deslocamento da navbar.

## Design Thinking e prototipação

Para cada requisito de interface:

1. Entender quem usa, qual tarefa tenta concluir e quais restrições existem.
2. Definir o problema e critérios verificáveis, incluindo telas pequenas,
   acessibilidade, contexto e estados de falha.
3. Explorar alternativas compatíveis com os componentes e a linguagem do portal.
4. Prototipar o menor fluxo completo; dados fictícios não simulam persistência.
5. Validar no navegador e com revisão humana; refinar antes de ampliar o lote.

Não alterar o visual aprovado durante refatoração de backend sem necessidade
do requisito. Priorize hierarquia, legibilidade e conclusão da tarefa;
decoração não deve competir com controles nem aumentar custo sem benefício.

## Heurísticas de Nielsen

Use a [referência do Nielsen Norman Group](https://www.nngroup.com/articles/ten-usability-heuristics/)
como roteiro de revisão:

| Heurística | Aplicação na revisão |
| --- | --- |
| Visibilidade do estado | Mostrar carregamento, sucesso, falha e ausência de dados |
| Correspondência com o mundo real | Usar termos familiares ao público |
| Controle e liberdade | Oferecer saída clara e cancelamento seguro |
| Consistência e padrões | Reutilizar aparência e comportamento dos componentes |
| Prevenção de erros | Validar antes de confirmar ações com consequências |
| Reconhecimento | Manter rótulos e opções compreensíveis à vista |
| Flexibilidade e eficiência | Facilitar ações frequentes sem confundir iniciantes |
| Estética e minimalismo | Priorizar informação necessária à tarefa |
| Recuperação de erros | Explicar o problema e o próximo passo possível |
| Ajuda e documentação | Oferecer orientação curta no contexto da dúvida |

A avaliação heurística identifica problemas potenciais; teste automatizado
e inspeção visual não comprovam compreensão por usuários reais.
Registre quais tarefas e estados foram avaliados, sem declarar conformidade
global a partir de um único fluxo.

## Composição, interação e acessibilidade

- Reutilize navbar, toast, modal, botões e impressão antes de criar variantes.
- Use min-width: 0 e grid/flex adaptáveis; overflow hidden não corrige layout
  que corta campos ou ações.
- Confira 320, 375, 640, 768, 1024 e 1440 px, zoom de 200%, nomes longos
  e imagem ausente. Hierarquia e ordem de leitura permanecem compreensíveis.
- Garanta foco visível, teclado, fechamento por Escape, retorno de foco,
  rótulos acessíveis, contraste e alvos de toque adequados.
- Animações respeitam prefers-reduced-motion. SVG decorativo tem aria-hidden,
  não captura cliques e não encobre textos ou controles.
- Recursos não implementados usam library-soon quando aplicável,
  com indicação acessível e sem link # que simule navegação.
  Implementar ação e remover indicação ocorre no mesmo incremento.
- Carregamento, falta de permissão e função futura são estados distintos.
- /perfil#emprestimos é atalho pessoal; /emprestimos é gestão da equipe.
  Navegação preserva o contexto institucional resolvido pelo servidor.

Sincronizar Logs ou Engajamento atualiza a seção ativa, preservando filtros,
janela e rolagem. A animação compartilhada respeita movimento reduzido;
não recarregar toda a página nem reiniciar efeitos em cada filtro/seta.

## Gráficos e relatórios

Use definições de métricas do [guia de negócio](contexto-e-arquitetura.md#engajamento).
Não fabricar atividade ou completar lacunas com valores de exemplo.
Labels e tooltips identificam janela, unidade e amostra.
Colunas horárias centralizam no intervalo correspondente; 24:00 encerra o dia,
não representa uma hora adicional.
Setas horárias alteram a janela indicada; não deslocam silenciosamente
o restante das métricas. Dias do mapa mantêm a ordem semanal e datas coerentes.

Impressão reutiliza imprimirSecao, com limpeza no afterprint e em exceções.
Identifique filtros, paginação e recorte: imprimir uma página não equivale
a relatório de todas as instituições. Não buscar todo o banco implicitamente.

## Testes de frontend

Testes JavaScript acompanham as funcionalidades e usam descoberta recursiva
de *.test.js. Utilitários compartilhados ficam no suporte de teste;
uma suíte não deve importar outra suíte.
Isole fetch, window, relógio e fixtures para evitar interferência entre casos.

Node valida contratos simulados; navegador valida renderização, acessibilidade
e interação real. Testes estruturais conferem assets e HTML renderizado,
incluindo resposta completa. Versão exibida vem do backend, não de constantes
copiadas em HTML ou JS.
