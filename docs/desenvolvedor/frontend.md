# Frontend

## Organização

| Tipo | Compartilhado | Específico |
| --- | --- | --- |
| HTML | `templates/fragments/` | `templates/portal/` e `templates/biblioteca/` |
| JavaScript | `static/js/compartilhado/` | `static/js/<funcionalidade>/` |
| CSS | `static/css/components/` | `static/css/pages/<pagina>/` |

A raiz é [src/main/resources](../../src/main/resources). Partes HTML exclusivas
ficam em `partes/`, próximas à página; `fragments/` exige reutilização real.
Mover arquivos exige atualizar controllers, referências Thymeleaf e testes,
mas não exige mudar URLs públicas.

## JavaScript

ES Modules por funcionalidade: `api/` para HTTP, `regras/` para funções sem
DOM/rede, `componentes/` para interação e orquestrador para inicialização.
Evite duplicação, handlers inline e globais em `window`. Imports usam `.js`.

Dados do servidor são exibidos como texto, sem inserir nomes, mensagens ou
logs em `innerHTML`. Reutilize o cliente HTTP para CSRF e mensagens de erro.

Na central de notificações, os componentes separam apresentação, atualização
periódica e coordenação. Repetir a inicialização no mesmo elemento não cria
consultas extras; respostas antigas não desfazem ações confirmadas.

## CSS

| Referência | Uso |
| --- | --- |
| Lightning CSS | Compilar, agrupar, minificar e transformar compatibilidade |
| BEM | Nomear componentes novos: `bloco__elemento--modificador` |
| SMACSS | Separar base, layout, componentes, estados e tema |
| ITCSS | Organizar cascata/especificidade, sem impor sete pastas |

`static/css/entries/` define a ordem dos imports; `bundles/` é saída gerada.
Não edite bundles nem habilite CSS Modules. Classes legadas não precisam ser
renomeadas em massa.

Na biblioteca, `theme.css` vem depois do bundle para aplicar white label.
Portal, suporte, login e cadastro têm identidade neutra. Tema não recebe layout estrutural.

O portal oferece modo claro/escuro pelo botão de lua/sol, também presente em
login/cadastro e no menu mobile. Na conta, a escolha fica salva no banco e é
reutilizada em outros dispositivos ao abrir ou voltar à página. Para visitantes,
fica apenas neste navegador. Sem escolha salva, segue o tema do dispositivo.
Bibliotecas mantêm o white label. Tokens e
variações estão em `css/components/portal-theme/`; cada entrada importa apenas
seu contexto. Não inverter fotos ou logotipos para adaptar o contraste.

## Compilar e revisar

```powershell
npm.cmd run build:css
npm.cmd run check:css
npm.cmd run test:js
```

Maven sozinho não produz bundles. Docker e CI executam o build CSS.
São 16 bundles, incluindo suporte e criação de bibliotecas. Ao mover CSS, confira url(), cascata e aparência.
Se adicionar recurso local em url(), atualize a cópia do estágio frontend no
[Dockerfile](../../Dockerfile). Imagens do HTML continuam incluídas no JAR.

Revise 320, 375, 640, 768, 1024 e 1440 px, zoom de 200%, teclado, foco, modais,
nomes longos, imagens ausentes e rolagem lateral. Animações respeitam
`prefers-reduced-motion`.

Portal compartilha cabeçalho, perfil, menu mobile e rodapé. Galeria tem 12
cards por página e filtros locais; filtros secundários abrem em modal mobile.
Recursos futuros ficam indisponíveis, sem simular operações ou status.

Evite nova dependência quando HTML, SVG ou componentes existentes resolverem.
Contratos detalhados: [frontend do Codex](../codex/frontend-e-pipeline.md).

## Suporte

A página usa `portal/suporte/pagina.html`, `entries/suporte.css` e
`js/portal/suporte.js`. As orientações mudam conforme o assunto, respeitando
movimento reduzido. Navbar, rodapé, tema, toast e cliente HTTP são reutilizados.

O tema é único entre as páginas. O ícone é desenhado desde o bootstrap e fica
inerte até o módulo estar pronto; sem JS permanece oculto. Confira navegação,
recarregamento e histórico, inclusive com o módulo carregando lentamente.

## Cadastro e recursos externos

O cadastro só confirma sucesso com JSON, HTTP 201 e ID válido. Em timeout,
orienta tentar login antes de reenviar; não repete o pedido automaticamente.
O formulário declara POST para impedir senha/e-mail na URL se o JavaScript falhar.
Sem JavaScript, o cadastro não é concluído e a página orienta sua ativação.

Font Awesome usa SRI: o navegador confere o hash do CSS de versão fixa.
Ao trocar a versão, atualizar o hash integrity e manter crossorigin="anonymous".
Google Fonts usa CSS dinâmico e não recebe esse hash fixo.

A CSP permite somente o arquivo beacon Cloudflare e seu caminho de versões.
A injeção automática continua configurada na Cloudflare; não adicionar outro
script nos templates. A coleta usa /cdn-cgi/rum no próprio domínio. Outros
produtos Cloudflare precisam de avaliação separada.

No cabeçalho institucional, o contêiner sticky tem o mesmo fundo da navbar;
a borda superior recebe cobertura de 1px no breakpoint compacto para evitar fresta.


## Mensagens na gestão de usuários

Falhas aparecem dentro da janela de mensagem e preservam o texto digitado.
O envio só é confirmado com a resposta de criação da notificação. Sessão
expirada, conflito ou falha de rede não viram sucesso; não há reenvio automático.
Respostas malformadas usam um aviso padrão, sem mostrar o corpo bruto.

## Criação de bibliotecas — protótipo

A rota /portal/bibliotecas/criar permite preencher e revisar o card localmente.
Não envia pedidos, imagens ou e-mails. A criação e a aprovação dependem de
uma próxima etapa de backend.

Nome, país e cidade exigem conteúdo além de espaços. A imagem local aceita
JPEG, PNG ou WebP, até 5 MiB e 4096 pixels por lado; é recodificada para a
prévia e descartada ao remover/substituir. Ao trocar rapidamente, apenas uma
imagem é preparada por vez e somente a última escolha fica aguardando.
Nenhum arquivo é enviado.

No celular, “Ver prévia” fica em Apresentação; a mesma prévia volta à lateral
no desktop. As seções abrem suavemente e os campos incompletos usam o toast
compartilhado com validação nativa. Manter foco por teclado, os dois temas e
movimento reduzido ao alterar essa tela.

## Termos de Uso — protótipo

Cadastro e FAQ consultam a mesma minuta v0.1, com suporte aos temas claro e
escuro. O checkbox começa desmarcado e é demonstrativo: não bloqueia o cadastro,
não é enviado à API e não registra aceite. Sem JavaScript, o texto continua
na página. A publicação oficial e o aviso automático por atualização ficam
para uma próxima etapa, após revisão do texto e implementação no servidor.

## Engajamento

A aba de administração consulta dados reais em
`/portal/administracao/engajamento/dados`. Apenas administradores globais
podem consultar o painel; cargos de bibliotecas não concedem esse acesso.

- Páginas públicas: somente totais, sem identificar visitantes; contagem inteira sem separador de milhares.
- Retorno: contas novas ou antigas com mais de uma visita entre as contas que tiveram visitas medidas nos sete dias. Não usa o total cadastrado. O mobile tem texto curto.
- Tempo e fluxo: visitas autenticadas, mesmo sem vínculo com biblioteca. Abas da mesma sessão não duplicam o tempo;
  outra visita começa após 30 minutos sem sinais ou em outra sessão/dispositivo.
- Tempo: estimativa de atividade com aba visível, foco e interação recente.
  Visitas sem medição são identificadas e não entram na média.
- Mapa: picos amostrados na semana da referência recebida, de domingo a sábado,
  com datas contínuas. Dias futuros mostram zero com indicação de data futura;
  ausência de medição continua distinta de pico medido igual a zero.
- Sincronizar consulta todos os indicadores; as setas usam os dados já recebidos.
  Erro de rede mantém valores anteriores com aviso; perda de permissão limpa a tela. Sem amostras fictícias.
- Sessões identificáveis: 30 dias. Totais: 90 dias. Limpeza automática em lotes,
  com sinalização de atraso. Não são guardados cliques ou textos digitados.

CSS, navegação do gráfico, teclado, temas e impressão preservam o modelo
revisado. Os exemplos foram movidos para fixtures em `src/test/js/`.
A origem e a definição técnica dos cálculos estão no guia do Codex.

## Recursos em preparação na biblioteca

As tags “Em breve” identificam ações ainda sem implementação. O estilo fica em
`components/library-upcoming.css`, compartilhado pelos bundles de header e sidebar.
Ao implementar uma ação, remova a tag e os atributos de indisponibilidade do item.
Desabilitação temporária por carregamento ou permissão não significa “Em breve”.
O atalho de empréstimos do leitor usa `/perfil#emprestimos`; `/emprestimos` é a gestão
institucional. A biblioteca selecionada continua no contexto da sessão.
