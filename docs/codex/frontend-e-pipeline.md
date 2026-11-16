# Frontend e pipeline de assets

Contratos de implementação; instalação em [Guia Dev](../desenvolvedor/Guia_Dev.md),
publicação em [workflow](workflow-qualidade-git.md).

## Estrutura e fronteiras

| Recurso | Compartilhado | Específico |
| --- | --- | --- |
| HTML | `templates/fragments/` | `templates/<contexto>/<modulo>/` |
| JavaScript | `static/js/compartilhado/` | `static/js/<feature>/` |
| CSS | `static/css/components/` | `static/css/pages/<pagina>/` |
| Assets | URL pública estável | Pasta funcional quando não compartilhado |

Contextos HTML: `portal` e `biblioteca`; não criar HTML na raiz.
Shells de rota pertencem ao módulo; partes exclusivas em `partes/` ao lado.
`fragments/` exige reutilização real, não é depósito de recortes.

Mover HTML exige atualizar view name, th:replace/insert, consumidores e testes;
URLs HTTP não precisam mudar. Preservar IDs, names, data-*, ARIA, th:*, sec:*,
forms e token CSRF. Nunca desabilitar segurança para contornar renderização.

## ES Modules e erros

Separar transporte (`api`), regras determinísticas sem DOM/rede (`regras`),
interações (`componentes`) e inicialização/orquestração.
Imports relativos resolvem com extensão `.js`.
Evitar handlers inline, globais e dependência de compartilhado para feature concreta.

Cliente HTTP deve aceitar `application/problem+json`, ler detail e preservar
prioridade da extensão legada mensagem. Usar CSRF para mutações; não interpretar
401/403 como sucesso. Dados dinâmicos entram por textContent/DOM seguro.

## CSS: convenções oficiais

1. Lightning CSS compila, agrupa, minifica e transforma compatibilidade.
2. BEM é preferencial para novos componentes; preservar classes legadas.
3. SMACSS separa base, layout, componente, estado e tema.
4. ITCSS orienta cascata/especificidade sem impor sete camadas.
5. CSS Modules permanece desabilitado.

[entries](../../src/main/resources/static/css/entries) define imports na ordem
contratual. Bundles são gerados, ignorados e nunca editados.
Ao extrair fragmentos, preserve cascata e verifique `url()` de imagem/fonte
depois do bundling. Não empilhar overrides só para corrigir a regra anterior.

`theme.css` vem depois do bundle **nas bibliotecas** para aplicar white label,
sem receber estrutura. Portal/login/cadastro não carregam identidade ou
configuração visual institucional. Autenticação compartilha
`components/autenticacao/foundation.css` e `institutional-panel.css`;
manter a ordem em ambas as entradas e estilos exclusivos em pages.

`build:css` e `check:css` são comandados por
[scripts/build-css.mjs](../../scripts/build-css.mjs), com Lightning CSS como
devDependency. Maven não compila CSS; Docker/Actions o fazem antes do pacote.
Não adicionar bundler concorrente ou dependência de runtime por conveniência.

## Navegação, perfil e imagem

- Cabeçalho/rodapé compartilhados em `fragments/portal/`.
- Navegação institucional aponta para `/inicio`, não para a raiz do portal.
- Menu mobile usa dialog nativo, Escape, fechamento externo, restauração de
  foco e liberação da rolagem ao voltar ao desktop.
- Tooltips/expansões não devem deslocar o alvo sob o mouse.
- Perfil usa identidade local/OAuth resolvida no servidor; não consultar
  permissões por JS nem usar cargo institucional como administração global.
- Avatar compartilhado trata imagem ausente/carregada/erro e até duas iniciais.
  Registrar handlers uma vez, liberar Object URLs e ignorar respostas antigas.
- Foto é editada apenas no portal. GET/PUT/DELETE `/api/usuarios/me/foto`
  usa identidade da sessão, retorna FotoPerfilResponse e não exige/cria vínculo.
- Editor avatar reutiliza Cropper.js do WebJar, dialog, foco e CSRF data-*.
  O perfil institucional somente exibe a imagem.
- “Voltar ao portal” usa POST `/bibliotecas/sair`; logout global POST `/logout`.

A engrenagem é preparação indisponível. Não simular configurações salvas.
Versão vem de biblioteca.versao filtrada pelo Maven e de
AtributosGlobaisAplicacao; não fixar versão em JS/HTML.

## Galeria e componentes públicos

`portal/bibliotecas/galeria.html` usa entry galeria e módulos da feature.
Somente públicas ativas; filtros de texto/cidade/endereço e ordenação com
paginação local de 12 cards. Privadas são uma aba explicativa, não enumeração.

Distância/dias/períodos/aberta agora permanecem indisponíveis até existir dado
e regra de cálculo. Modal mostra endereço/cidade/país/status sem inventar status.
No mobile, busca principal fica acessível e filtros secundários em modal
centralizado; apresentação compacta não muda autorização.

FAQ deve começar fechado. Carrossel, ornamentos, cartões e CTA respeitam
contraste, espaço, nome acessível e movimento reduzido. SVG decorativo não
recebe foco nem substitui informação textual.

## Administração e relatórios

Central `portal/administracao/inicio.html` e relatório completo permanecem
rotas válidas. O fragmento de gráficos é compartilhado, sem IDs duplicados.
Abas locais alternam hidden/aria-selected/foco roving com setas/Home/End;
não buscam HTML nem redirecionam. Usuários/Bibliotecas/Feedback são placeholders.

Estilos admin-hub/admin-page são específicos, no entry relatorios-portal.
Animação de entrada ocorre ao mudar de aba, não ao filtrar logs:
Web Animations, cancelamento ao ocultar, movimento reduzido e sem salto de altura.
Imagem administrativa preserva sombras/transparência; não usar screen que
apague relevo. SVG tecnológico fica ao fundo sem sobrepor o conteúdo.

Gráficos agregados têm título/descrição, valores em texto e estado vazio.
Cadastros: seis meses com lacunas zero. Distribuição: apenas bibliotecas ativas.
Taxas `parte/total × 100`, HALF_UP com uma casa; denominador zero identifica
ausência de base. Não criar boxplots sem distribuição.
ConsultaRelatorioPortal faz seis consultas agregadas por atualização; isso
não demonstra desempenho em escala.

## Logs: contratos de consulta e renderização

Fontes:
[fragmento](../../src/main/resources/templates/portal/administracao/partes/logs.html)
e [módulos ES](../../src/main/resources/static/js/portal/administracao/logs).

| Contrato | Regra |
| --- | --- |
| data-endpoint | /portal/administracao/logs/dados, resposta completa e paginação de 20 |
| data-serie-endpoint | /portal/administracao/logs/serie, DTO leve consultadoEm/requisicoes/serie |
| Autorização | Administrador global ativo, no-store; nenhuma rota pública de diagnóstico |
| Limites | de/ate validados, até sete dias; busca até 100 caracteres |
| Filtros | Datas afetam totais; texto/nível/método refinam o diário |
| Série | Janela de até uma hora independente dos filtros textuais; 24 pontos agregados |
| Compatibilidade | API completa conserva média, 4xx e filtros avançados mesmo sem UI |

Série leve evita ordenar durações/eventos, p95 e grupos. Reutilizar pontos
completos somente se o período inteiro couber na janela; não recortar os 24
pontos de um dia para fingir precisão de uma hora. Setas ficam nos limites
das datas e não alteram diário/indicadores.

Sincronizar atualiza todos os blocos e aguarda gráfico. Fim não editado avança
até agora; fim histórico explícito é preservado. Limpar restaura o dia atual,
primeira página e modo ao vivo. Filtrar/paginar preserva janela quando datas
não mudaram. Cancelar requisições anteriores e ignorar respostas atrasadas.
Não há polling automático.

Filtro com cinco campos: início, fim, nível, método e texto maior.
Datas/seleções consultam ao mudar; texto tem debounce 300 ms.
Seletores são nativos com melhoria progressiva em portal-select:
base-select/::picker/@starting-style sob @supports; fallback convencional,
teclado/change/reset preservados e movimento reduzido.

Diário vem antes de “Resumo dos logs”, gráficos e recorrências.
Manter SVG anterior durante consulta, área estável e aviso sobreposto;
não reiniciar animação da aba nem provocar tremor. ResizeObserver adapta
largura sem buscar novamente. Escala vertical mínima 20, ampliada conforme
dados; não truncar picos. Horários locais e intervalo realmente desenhado.

Cards mostram requisições, 5xx, respostas 2xx+3xx e p95 com número de amostras.
“Do dia” somente no recorte do dia atual; caso contrário “Período selecionado”.
Ausência de medições não significa sucesso. Estado normal da fila não precisa
de faixa, mas persistência degradada, descartes e cobertura parcial permanecem
visíveis por armazenamento.js. Limites detalhados ficam na API/documentação.

Resumo final: até cinco grupos WARN/ERROR por nível, código, origem, método,
rota e status; ERROR primeiro, depois última ocorrência e quantidade.
WARN de login com 302 não é 5xx. Mostrar última ocorrência/primeira/quantidade,
ID e Traceid da última ocorrência; ausente/inválido vira texto “Null”.
Traceid fica acima da duração, sem desalinhamento dos campos inferiores.

Modal usa pre/textContent, descrição e um botão Fechar; Copiar log usa o texto
exibido, Clipboard API com fallback de seleção e confirmação só após sucesso.
Ignorar cópia concluída de modal anterior. Impressão é do estado/página atual,
com filtros, paginação e intervalo; não exporta todo o histórico.

## Validação e acessibilidade

Build/check CSS, testes JS e testes Java:
FrontendArchitectureTest, ResourceIntegrityTest, PackageArchitectureTest.
Template extenso com POST exige também PortalRenderingHttpTest: primeira
visita sem cookies precisa receber até </html>, scripts, rodapé e token.
Status 200/MockMvc sozinho não detecta resposta truncada por CSRF tardio.

Revisar 320/375/640/768/1024/1440 px, zoom 200%, teclado, foco/contraste,
nomes longos, modal, imagens ausentes, mobile e impressão.
Botão de topo aparece somente perto do fim, com foco no título, safe areas e
movimento reduzido; não inserir dentro de painel animado.
Preservar URLs de img/images/assets/uploads e consultar referências no banco
antes de remover duplicatas. Gerados e saídas de testes não são fonte.
