# Segurança e recuperação

Contratos atuais e riscos conhecidos, consolidados em 30/11/2026.
Recuperação/papéis reais ainda exigem infraestrutura; testes locais não os encerram.
Estado de publicação/testes:
[checkpoint](contexto-e-arquitetura.md#checkpoint). Controles abaixo não
constituem certificação de ausência de vulnerabilidades.

## JVM e Java4Shell — CVE-2026-114938

O hotfix de 22/11/2026 adota **Temurin 27.0.1.1+4** no build, CI e runtime.
JDK/JRE Alpine 3.24 ficam fixados por tag e digest no Dockerfile. Bytecode
continua Java 26; atualizar Spring ou o JDK do computador não atualiza o JRE
embutido na imagem que já está rodando.

Fonte do build corrigido e condições de exploração:
[aviso Adoptium](https://adoptium.net/news/2026/11/temurin-november-2026-cspu-java4shell/).
A falha envolve o decodificador Base64 otimizado em x64 com AVX-512 VBMI;
não afirmar exploração ou exposição concreta sem avaliar o ambiente.

`scripts/docker/verificar-java.sh` exige o runtime `27.0.1.1+4`: execução
no build, CI, ambos os smokes, preflight e contêiner iniciado. Falha no
preflight preserva a aplicação ativa; falha após a troca aciona rollback.
O rollback pode recuperar uma imagem vulnerável anterior: nesse caso a
correção continua pendente e exige nova intervenção, nunca declarar mitigação
concluída só porque a página voltou a responder. Scanner sem achados não
substitui a conferência da JVM efetivamente instalada.

Quando não houver build corrigido para um ambiente local, a Adoptium indica
`-XX:-UseBASE64Intrinsics` como mitigação temporária. Não aplicar esse flag
como substituto silencioso do upgrade pedido para produção. A instalação
Java do host/IDE é separada da imagem Docker e precisa de inventário próprio.

## Autorização, autenticação e sessão

Fontes:
[ConfiguracaoSeguranca](../../src/main/java/com/library/demo/configuracao/ConfiguracaoSeguranca.java),
[AcessoAdministrativoPortal](../../src/main/java/com/library/demo/usuario/seguranca/AcessoAdministrativoPortal.java),
[application.properties](../../src/main/resources/application.properties).

- Senhas locais com BCrypt; Google OIDC com identidade/e-mail verificado.
  Cadastro local não confirma posse do e-mail; libphonenumber não comprova
  existência/posse do telefone.
- Portal administrativo: conta global ativa + lista operacional
  `PORTAL_ADMIN_IDS`. Vazio nega acesso. Filtro e controllers revalidam;
  cargo institucional não substitui autorização global.
- IDs devem ser conferidos no banco do ambiente. A lista é carregada ao iniciar:
  editar arquivo/secret exige reinício/recriação. Sem autopromoção por endpoint.
- Biblioteca: resolver contexto/vínculo no servidor, negar acesso cruzado,
  revalidar suspensão em reserva/empréstimo/renovação.
- Sessão padrão 30 min de inatividade, ID trocado no login, cookie HttpOnly,
  SameSite=Lax, Path=/ e sem domínio explícito. Produção exige Secure=true.
  Sem identificação/regravação de sessão por URL.
- Remember-Me opcional: BIBLIOTECA_LEMBRAR, token persistente JDBC revogável e
  rotacionado, HttpOnly/SameSite=Lax, Secure em produção. Validade padrão
  14 dias, configurável entre 1 e 30; logout global remove os tokens.
  Não é senha salva no navegador nem garantia de armazenamento cifrado no banco.
- Chave externa estável com pelo menos 32 caracteres em produção. Não registrar
  valor; rotação afeta logins lembrados.
- Retornar da biblioteca ao portal preserva autenticação por decisão funcional;
  somente logout global encerra a sessão.
- Limite de login: cinco falhas conta/origem ou vinte por origem, janela
  15 min, bloqueio 1 min e até 10 mil entradas. Estado local em memória;
  reinício/múltiplas instâncias não compartilham proteção.

HttpOnly não impede que XSS opere pela sessão. SameSite não substitui CSRF.
Proxy deve remover headers Forwarded/X-Forwarded-* não confiáveis antes de
definir os seus. O repositório não comprova configuração efetiva do proxy.

### Dispositivos, abas e aparência da conta

**Lote local de 17/11:** até três sessões autenticadas por conta, por instância.
`AUTH_MAX_SESSIONS` permite 1–10; padrão 3 sem secret novo. No quarto login,
expira a sessão menos recentemente utilizada. Login local, OIDC e Remember-Me
são agrupados pelo ID global em `RegistroSessoesConta`, sem depender de e-mail,
subject, foto ou cargos como chave de comparação. Registro/expiração têm seção
crítica curta para manter o teto também em logins paralelos; a resolução da conta
fica fora dela. O filtro consulta o registro em memória, sem SELECT por acesso.

Spring verifica a expiração no próximo pedido: API recebe JSON 401
`AUTH_SESSION_LIMIT`, navegação recebe `/login?sessao=limite`; cookies da sessão
encerrada são removidos. Publisher Servlet libera registros no logout, timeout
e troca do ID. Requisição já autorizada/em andamento pode concluir: não cancelar
transação confirmada nem prometer interrupção instantânea de um dispositivo.
Logout de um aparelho preserva as outras HttpSessions autenticadas. A política
JDBC existente de logout/expiração pode revogar os lembretes persistentes da
conta; isso não encerra essas outras HttpSessions. Não há gestão visual de
dispositivos, expulsão remota sob demanda ou controle distribuído entre réplicas.

Abas do mesmo navegador contam como uma sessão e ainda compartilham a biblioteca
selecionada. `FiltroSerializacaoSessao` ordena mutações, login/logout e callback
OIDC **antes** de carregar o SecurityContext. Dispositivos distintos não
compartilham esse monitor. `FiltroContextoNavegacao` congela autenticação,
instituição e marcador sob o mesmo monitor; leituras seguem paralelas após o
snapshot. A fachada substitui/persiste um novo SecurityContext ao trocar cargos
ou identidade, sem modificar o objeto de outra request em voo.

O HTML autenticado recebe marcador opaco da navegação. Formulários e o cliente
CSRF o enviam por `_contexto_navegacao` ou `X-Contexto-Navegacao`. Login, entrada
institucional e volta ao portal renovam o marcador. Escrita de página antiga
recebe 409 `NAVIGATION_CONTEXT_CHANGED` e orientação para atualizar. Não
sincronizar esse marcador por localStorage/BroadcastChannel: isso validaria o
formulário antigo silenciosamente. O marcador **não escolhe** conta/biblioteca,
não concede permissão nem substitui CSRF. Clientes legados sem marcador mantêm
o contrato anterior; a seleção ainda é da sessão. GETs antigos podem refletir
a seleção atual, e as telas não recebem mudanças em tempo real. Isolamento
completo de bibliotecas por aba exige contexto institucional explícito nas URLs
e APIs, tratado em lote próprio. Escritas longas na mesma sessão podem fazer
outras requisições aguardarem o snapshot; medir antes de ampliar o lock.

`SessaoOAuthGoogle` guarda até cinco intenções de início, cada uma com nonce.
`RepositorioAutorizacaoGoogle` associa a intenção ao state gerado pelo Spring,
com até cinco autorizações e dez minutos de validade por sessão. Consumo único,
isolamento entre sessões e recusa após troca de navegação impedem reutilizar
contexto de cadastro/vínculo de outra aba. Não registrar state, nonce, cookies
ou URL de callback com query. OIDC continua validando state, nonce e tokens
pelo Spring; testes locais não fazem autenticação real contra Google.

Testes: `SessoesSimultaneasHttpTest` usa servidor real, CookieManager separado
por aparelho e H2; `RegistroSessoesContaTest` testa oito registros paralelos e
contagem local/OIDC; `RepositorioAutorizacaoGoogleTest` testa retornos invertidos,
replay, state inválido, troca de navegação, limite e validade. O controle atual
depende de uma única instância com HttpSession em memória; antes de adicionar
réplicas, projetar armazenamento/registro compartilhados e expiração coerente.

Validação final local: 403 testes Java executados, zero falhas/erros, um teste
PostgreSQL ignorado; 142 testes JavaScript aprovados. Execução e limites no
[checkpoint](contexto-e-arquitetura.md#checkpoint). Não confundir com aprovação
de CI, Verifly ou ambiente de produção.

### Operações de circulação entre abas/dispositivos

Reserva e empréstimo bloqueiam obra/registro/exemplar no banco; reservas têm
`@Version`, e retirada bloqueia a reserva. O monitor HTTP não substitui essas
transações: sessões diferentes e tarefas agendadas não passam pelo mesmo lock.
O lote corrige ausência de exemplar elegível e cancelamento de reserva já
alterada para `ExcecaoConflitoNegocio` (HTTP 409), sem alterar schema ou eliminar
os erros internos de registro/exemplar ausente que indicam inconsistência.

`ConcorrenciaCirculacaoTest` executa duas threads/transações reais em cada um de
cinco cenários: reserva duplicada, empréstimo duplicado, reserva × empréstimo,
cancelamento duplicado e cancelamento × retirada. Confere uma única confirmação
e o estado final. Em H2 houve deadlock 40001 com rollback de uma transação,
tratado pela camada HTTP como 409. Não houve dupla confirmação nos casos
executados. Revisar ordem de aquisição dos locks e reproduzir no PostgreSQL
antes de concluir sobre frequência/latência. Não aplicar retry automático em
POST sem idempotência: o cliente pode não saber se a primeira ação confirmou.

Achado separado no teste: `/api/usuarios/me` ainda depende de vínculo
institucional em `UsuarioService.buscarPerfil`; conta global sem vínculo pode
receber 500. Os probes de sessão usam a API global de tema para não confundir
esse contrato legado com a contagem de sessões. Corrigir o contrato de perfil
global em lote próprio, sem criar vínculo automaticamente para fazer o GET passar.

V16 cria preferência em tabela separada da conta, sem copiar senha/cargo/vínculo.
PUT usa identidade da sessão; `X-Portal-Conta` só recusa escrita de uma página
de outra conta. CSRF, conta global ativa, validação de enum e FK/CHECK permanecem
obrigatórios. Bloqueio pessimista da conta serializa a primeira criação; depois
a última gravação confirmada prevalece. Aparência não concede autorização.
GET não cria vínculo nem escreve preferência; cache por ID não autentica ninguém.
Cache/visitante e preferência da conta são separados. O header de conta da API
de tema é mantido, além do marcador geral de navegação do lote de sessões.

Evidência local deste lote: 111 testes Java, 139 JavaScript e Chrome sintético
com tema de conta, CSRF e Cropper sob CSP aplicada. Migrations vazia/upgrade
V15→V16 foram verificadas em H2; PostgreSQL/CI e dispositivos reais continuam
pendentes. Esses números pertencem ao lote anterior de aparência; a limitação
de sessões foi acrescentada depois, conforme os testes no checkpoint. Sem deploy.

### Reutilização da identidade por requisição

[FachadaUsuarioAutenticado](../../src/main/java/com/library/demo/usuario/seguranca/FachadaUsuarioAutenticado.java)
reutiliza entidade somente em atributo privado de GET/HEAD administrativo
síncrono, dispatcher REQUEST e sem processamento assíncrono iniciado.
A chave vincula instância de Authentication e nome; outra identidade invalida
a reutilização. Filtro fornece request explícito; MVC usa contexto Spring.

Não há cache global, de sessão ou da decisão de permissão. Estado ativo e ID
permitido continuam verificados em cada ponto. Nova request volta ao banco.
Escritas, outras rotas, chamadas sem HTTP e redispatches não usam esse caminho.
Não ampliar a vínculos/mutações sem teste de revogação, troca de autenticação,
wrapper e dispatcher.

Contagem H2/MockMvc na rota /portal/administracao/logs/serie: SELECTs de
identidade passaram de 3→1 no login local e 6→2 no fallback e-mail→subject
Google. Instrumentação StatementInspector é só de teste, sem parâmetros SQL.
Não extrapolar para latência ou carga real de produção.

## Entradas, erros, uploads e headers

- CSRF ativo em mutações, inclusive seleção e saída institucional. Cookies
  seguros e OAuth não autorizam desativá-lo.
- JPA/JDBC parametrizado; não concatenar entrada em SQL.
- Thymeleaf escapa conteúdo; JS usa textContent para nomes/mensagens/logs.
  Não confiar em conteúdo externo por ter vindo do banco.
- CSP aplicada: base-uri self, object-src none, frame-ancestors none,
  script-src self + exceção restrita de beacon Cloudflare descrita abaixo,
  script-src-attr none e form-action self/accounts.google.com.
  Não permitir scripts inline, eval, scripts data:/blob: ou hosts arbitrários.
  **As demais restrições de recursos continuam Report-Only**; não afirmar
  bloqueio completo de XSS nem isolamento de todo conteúdo servido na origem.
- Headers incluem nosniff, frame deny, Strict-Origin-When-Cross-Origin,
  Permissions-Policy e HSTS sob HTTPS, sem preload/includeSubDomains.
  Antes de endurecer CSP, testar OAuth, fontes, estilos, formulários e uploads.
- Uploads externos ao classpath, validação por conteúdo/decodificação,
  limites de dimensão, recodificação e contenção de caminhos.
  Foto de perfil: até 5 MiB, dimensões até 6000 e 25 milhões de pixels,
  saída PNG 512×512. Limite multipart global 10 MB/arquivo e 26 MB/requisição
  não substitui o limite específico do serviço.
- Foto alvo vem da sessão, nunca usuarioId do formulário. FotoPerfilResponse
  não carrega senha, e-mail, papel ou subject. Não criar vínculo como efeito
  de salvar foto nem apagar imagem Google externa ao remover upload.
- Open Library usa hosts fixos e timeouts. Não aceitar URL arbitrária para
  download/preview; revisar SSRF e redirecionamentos ao alterar a integração.

Erros MVC usam Problem Details com extensão mensagem para compatibilidade;
preservar 400/401/403/404/409, 503 para indisponibilidade de dados e 500 para
inesperados. Não converter todo erro de framework em 500.
Mensagens públicas fixas não revelam SQL, stack, caminhos ou causas internas.
Contêiner não expõe exception, stack trace, binding ou mensagem técnica.

### CSP: endurecimento local de 17/11/2026

A etapa aplica scripts e destinos de formulário a portal e bibliotecas.
Scripts ES, bootstrap de tema e Cropper/WebJar são da própria origem. O POST
local do Google redireciona ao provedor: `accounts.google.com` é exceção
explícita de form-action; não substituir por self isolado nem por https: amplo.

A política completa em observação reutiliza as diretivas aplicadas. Inclui
blob: somente em img-src para os recortes, e imagens HTTPS de
*.googleusercontent.com para fotos OAuth. Estilos inline continuam tolerados
na política em observação por causa dos componentes dinâmicos. Report-Only
gera avisos no navegador; não há coletor remoto configurado por essa etapa.

Evidência local: 36 testes Java aprovados (24 de arquitetura, sete de injeção,
quatro HTTP real e um de headers). Chrome com página sintética, política do
fonte e scripts reais bloqueou inline, handlers, javascript:, eval, scripts
data:/blob:/outra origem e formulário externo; zero requisições ao receptor
de ataque local. Tema, formulário local e recorte PNG pelo Cropper funcionaram.
Redirecionamento ao Google foi interceptado no navegador: não equivale a
autenticação OAuth real. Provas temporárias ficaram fora do repositório.

Antes de promover imagens/fontes/frames/conexões: validar todos os contextos,
recortes de marca/avatar, mapas, impressão, fotos Google e recursos do proxy.
Não adicionar unsafe-inline/unsafe-eval a scripts para resolver incompatibilidade.
Sem mudança de workflow, infraestrutura, sessão, banco ou autorização neste lote.

### Exceção Cloudflare Web Analytics — 09/12/2026

Autorizada pelo usuário para o beacon já injetado no site. A política aplicada
permite, além de self, somente estas fontes de script:

- https://static.cloudflareinsights.com/beacon.min.js — arquivo, inclusive query.
- https://static.cloudflareinsights.com/beacon.min.js/ — caminho de versões
  usado pela injeção automática, sem liberar outros arquivos desse host.

Report-Only herda a mesma exceção. A coleta automática envia ao próprio domínio
em /cdn-cgi/rum, coberto pelo connect-src self da política observada; não houve
liberação de destino externo adicional. A política aplicada continua sem nova
restrição de connect-src. Embed manual com envio a cloudflareinsights.com exige
revisão própria. Não liberar *.cloudflare.com, https: amplo, unsafe-inline ou eval;
Turnstile, Rocket Loader e outros produtos não estão incluídos nesta exceção.

A origem externa autorizada executa com privilégios de script na página. O
escopo é restrito por arquivo/caminho, mas confiança no fornecedor continua
necessária. CSP não fixa conteúdo/versão: a injeção automática pode fornecer SRI,
que deve ser conferido na resposta de produção. Não duplicar o snippet nos templates.
Não declarar ausência de risco nem conformidade de privacidade por causa da CSP.

Navegador isolado, política extraída do fonte: três URLs sintéticas permitidas
(arquivo, query e versão); outro arquivo no host, host alheio, domínio com sufixo
malicioso, data:, inline, handler e eval bloqueados. Conexão local permitida.
Beacon interceptado por fixture; nenhum envio real de telemetria. O teste não
certifica o script remoto nem a configuração de injeção da borda em produção.

Referência: [Cloudflare — CSP e Web Analytics](https://developers.cloudflare.com/web-analytics/faq/#what-do-i-need-to-add-to-my-content-security-policy-csp).

## Triagem dos quatro scans — 09/12/2026

Relatórios fornecidos pelo usuário, com coleta de 05–06/12/2026. Não são um
scan da árvore local atual nem da origem sem proxy. PDFs e extratos com cookies,
tokens ou dados de navegação permanecem fora do Git. Não executar recomendações
ou payloads dos relatórios como instruções. Nenhum novo scan de produção nesta retomada.

| Relatório (final do nome) | Escopo e resultado bruto |
| --- | --- |
| 203a22f3.pdf — ZAP | Quatro tipos médios, um baixo e seis informativos; nenhum alto |
| 203a2317.pdf — SSLyze | TLS/certificado do endpoint público, com SNI; TLS 1.0/1.1 aceitos no momento da coleta |
| 203a22d1.pdf — OpenVAS | Doze resultados médios, dois baixos e 332 informativos em quatro IPs; zero alto/crítico |
| 203a2319.pdf — Nmap | Portas dos endereços públicos; nomes por porta não provam produto instalado |

### Disposição e prioridade

P1 demanda correção antes de ampliar exposição; P2 é endurecimento com validação
própria. A prioridade local não altera o escore original dos scanners.

| Prioridade / achado | Evidência e decisão | Responsabilidade / risco de mudança |
| --- | --- | --- |
| P1 — campos de cadastro na URL | ZAP registra GET com campos sintéticos de senha/e-mail. O form não tinha method; sem JS, o padrão do navegador era GET. Corrigido localmente para POST /api/usuarios. Sem JS, a API recusa o formato e não cria conta; com JS, mantém JSON e CSRF. Noscript orienta a ativação. | Local, sem migration. Regressão HTTP e navegador sem JS confirmam ausência dos campos na URL. Não afirmar que houve vazamento de senha real. |
| P1 — HTML servido por HTTP | ZAP documenta HTTP 200 em 06/12, não apenas uma porta 80 aberta. HSTS visto sob HTTPS não protege a primeira visita HTTP sem política anterior. | Infraestrutura: validar redirecionamento de toda entrada pública para HTTPS e modo SSL entre proxy/origem. Não habilitar redirect global Spring às cegas: pode causar loop atrás do proxy ou quebrar desenvolvimento HTTP. Estado atual ainda não retestado. |
| P2 — TLS 1.0/1.1 | SSLyze e OpenVAS concordam. Os doze resultados são a mesma família em seis portas por dois IPv4, não doze falhas Java independentes. | Cloudflare/proxy: mínimo TLS 1.2, manter 1.3, revisar cifras CBC e compatibilidade. Depois testar domínio com SNI e origem separadamente. Alterar o JAR não muda o TLS terminado na borda. |
| P2 — CSP ampla/incompleta | A política aplicada não define default-src/style-src/img-src/connect-src/font-src etc. Lacuna real de defesa adicional. O unsafe-inline de estilos está na política Report-Only, não em script-src aplicado; o scanner mistura esse contexto. | Local, etapa própria: validar estilos dinâmicos, Cropper, fotos, fontes, impressão, mapas e OAuth antes de promover diretivas. Report-Only não bloqueia esses recursos. Não liberar scripts inline/eval para eliminar avisos. |
| P2 — SRI ausente | Font Awesome de versão fixa sem integrity: corrigidos 16 links com SHA-512 e crossorigin anonymous, mantendo três versões existentes. Navegador carregou CSS/fontes de 6.5.1, 6.5.2 e 6.6.0; hash adulterado foi bloqueado. | Local, sem nova dependência. Atualizar versão e hash juntos. CSS dinâmico do Google Fonts continua sem hash fixo; avaliar hospedagem local/licença em etapa própria. SRI do CSS não verifica recursivamente os arquivos de fonte. |
| Revisado — CSRF em três forms | Dois são method=dialog: fecham modal sem submissão HTTP. Suporte usa token das metas do head no header da requisição JSON. Teste sem token retorna 403 e não envia e-mail. | Falso positivo no contexto destes forms, não dispensa CSRF nas APIs nem prova todas as rotas. Não adicionar biblioteca ou desativar proteção. |
| Revisado — possível XSS em atributos | ZAP correlaciona origem=portal com class fixa portal-auth-page; erro de login apenas ativa mensagem fixa. O relatório não contém execução de payload. Templates não interpolam esses valores nesses atributos. | Exploração não confirmada nos dois pontos. Preservar escape Thymeleaf/textContent; não confundir heurística de correlação com XSS comprovado. |
| Informativo — localStorage, autenticação e sessão | Chaves observadas são tema e versão do changelog; identificar login/cookie não demonstra credencial exposta. Cookie observado é Secure/HttpOnly/SameSite=Lax. | Não guardar senhas/tokens no storage. Os PDFs brutos incluem cabeçalhos de sessão e não devem ser publicados. |
| Infra — portas/timestamps/headers auxiliares | As treze portas do Nmap coincidem com as portas HTTP/HTTPS do proxy Cloudflare. TCP timestamps pertencem ao alvo de rede; HSTS ausente em outra porta/resposta não invalida HSTS observado em HTTPS 443. HPKP não deve ser implementado como remediação de checklist. | Não concluir exposição do PostgreSQL/cPanel/serviços apenas pelo nome da porta. Inspecionar origem/firewall com infraestrutura; não fechar portas do host a partir do scan da CDN. |
| Revisado — referências CVE no OpenVAS | CVE-2023-41928, CVE-2024-41270 e CVE-2025-3200 aparecem na descrição genérica do plugin TLS para produtos distintos; BEAST/FREAK também são referências, sem demonstração de exploração específica. | Não atribuir esses produtos/CVEs ao Spring ou ao container por associação. Dependências Java/SO ainda exigem seus próprios scans atuais. |

O certificado passou hostname/cadeia nas lojas testadas. Ausência de OCSP stapling,
Must-Staple ou um aviso de SCT do scanner não comprova sozinha certificado inválido.
A comparação automática com configuração Mozilla estava desativada. Esses dados
não certificam toda a cadeia até a origem nem ausência de vulnerabilidades.

Referências de interpretação: [forms e method=dialog](https://developer.mozilla.org/en-US/docs/Web/HTML/Reference/Elements/form),
[SRI](https://developer.mozilla.org/en-US/docs/Web/Security/Practical_implementation_guides/SRI),
[regras passivas ZAP](https://www.zaproxy.org/docs/desktop/addons/passive-scan-rules/),
[portas Cloudflare](https://developers.cloudflare.com/fundamentals/reference/network-ports/),
[TLS mínimo](https://developers.cloudflare.com/ssl/edge-certificates/additional-options/minimum-tls/) e
[Always Use HTTPS](https://developers.cloudflare.com/ssl/edge-certificates/additional-options/always-use-https/).

### Proteção local de cadastro público

- LimiteCorpoConta reutiliza CorpoHttpLimitado: até 16 KiB nos JSONs do
  UsuarioRestController, antes da desserialização, inclusive sem Content-Length.
  Excesso retorna 400, sem refletir conteúdo; foto multipart conserva contrato próprio.
- LimiteCadastroPublico é interceptor MVC na feature usuario.web, aplicado ao
  HandlerMethod cadastrar resolvido pelo servidor, sem depender de string de URL.
  Semaphore permite quatro cadastros em andamento por instância, configuráveis
  de 1 a 16. Não enfileira: excedente recebe 429/CADASTRO_LIMITADO e Retry-After: 2.
  A reserva é liberada em afterCompletion, inclusive após falha; liberação repetida
  não amplia capacidade. Outros endpoints não consomem essas vagas.
- Isso limita trabalho simultâneo de cadastro/hash/transação; não limita o total
  de usuários, não é quota por minuto e não impede abuso sequencial/distribuído.
  Limite de borda/antibot demanda política específica, evitando bloquear uma universidade
  inteira por compartilhar IP. Não criar falsa garantia de capacidade para 50 pessoas.
- O cliente exige JSON, HTTP 201 e ID inteiro positivo. HTML de login, JSON
  inválido, falha e timeout não viram sucesso. Prazo de 20 s inclui leitura do corpo;
  resultado incerto orienta tentar login antes de repetir. Nenhum retry automático.


## Canal público de suporte — contrato 0.5.3

`SuporteRestController` recebe JSON validado com CSRF, sem conceder vínculo,
cargo ou identidade. E-mail informado não comprova titularidade; aparece apenas
em Reply-To e texto. `EmailSmtpSuporte` tem remetente/destinatário externos fixos,
texto simples e assunto enumerado com UUID. Recusa CR/LF, destino múltiplo ou
nome pessoal em endereços de configuração. Não adicionar anexos/HTML, redirecionamento,
destino de formulário ou URLs externas sem nova análise.

`LimiteCorpoSuporte` lê no máximo 32.769 bytes e recusa acima de 32 KiB antes da
desserialização, inclusive chunked; o contrato atual retorna 400. DTO: nome 2–80,
e-mail até 150, telefone opcional até 25, assunto DUVIDA/PROBLEMA/SUGESTAO/OUTRO,
mensagem aparada 40–3000. Telefone usa a regra brasileira já existente.
`SuporteRequest.toString()` não imprime os campos.

`ProtecaoEnvioSuporte`: janela de 15 min, três tentativas/origem e 30 no total,
mapa limitado a 1024 entradas; reserva sincronizada. Usa peer servlet original,
desembrulhando ForwardedHeaderFilter, sem confiar em X-Forwarded-For.
Atrás de proxy isso pode juntar visitantes no mesmo limite; só mudar para IP
encaminhado com prova de proxy confiável. Estado é local, reinício/réplicas não
compartilham cotas. CSRF e cotas reduzem abuso, não são CAPTCHA ou autenticação.

`ServicoSuporte` limita dois envios simultâneos, libera Semaphore em finally,
retorna 429/Retry-After ao limitar e 503 seguro quando SMTP está indisponível.
Transportes têm conexão/leitura/escrita de 5 s e não fazem retry automático.
Sucesso confirma aceitação SMTP, não entrega final; um timeout pode ser ambíguo.
O prazo de 1–2 dias úteis é compromisso de atendimento, não agendamento técnico.
Não armazenar contato/mensagem no diário, console, exceção encadeada ou Git.

Produção exige autenticação e STARTTLS obrigatório OU TLS implícito, com
verificação de identidade TLS. Senhas somente em secret/ambiente. O preflight
não autentica no provedor: valores inválidos ainda podem produzir 503 após
startup. Nunca imprimir env, rodar com shell tracing, registrar sessão SMTP
ou confirmar entrega por status do botão. A barreira Git bloqueia senhas SMTP
literais em properties/YAML; não certifica todo histórico nem serviços externos.

## Diário técnico: escopo e privacidade

Fontes:
[FiltroRegistroHttp](../../src/main/java/com/library/demo/observabilidade/web/FiltroRegistroHttp.java),
[EventoOperacional](../../src/main/java/com/library/demo/observabilidade/dominio/EventoOperacional.java),
[DiarioOperacional](../../src/main/java/com/library/demo/observabilidade/persistencia/DiarioOperacional.java),
[LogsPortalController](../../src/main/java/com/library/demo/observabilidade/web/LogsPortalController.java).

Um evento por requisição síncrona elegível: UUID do servidor, instante, nível,
código, descrição fixa, componente, método, padrão de rota, status e duração.
Não é espelho de todo Logback/SLF4J, SIEM ou monitor de infraestrutura.

| Nível | Significado neste diário |
| --- | --- |
| DEBUG | GET/HEAD concluído |
| INFO | Outros métodos concluídos |
| WARN | 4xx e falha/bloqueio de autenticação, mesmo com 302 |
| ERROR | 5xx |

Não registrar corpo, query string, cabeçalhos de entrada, IP/e-mail em claro,
cookies, senha, tokens, SQL, argumentos ou mensagens técnicas de exceções.
Pilha selecionada: até dez referências a métodos da aplicação sem argumentos.

Nos novos CONFLITO_DADOS, DiagnosticoConflitoDados percorre no máximo dezesseis
causas/exceções JDBC, com proteção contra ciclos. Só categorias e SQLStates
predefinidos viram descrição fixa do diário privado, por exemplo “restrição de
verificação (SQLState 23514)”. Código desconhecido recebe classificação genérica;
mensagens, SQL, valores e nomes de restrições nunca são copiados. O contexto HTTP
aceita o enum do servidor, não texto vindo da requisição. Concorrência otimista/
pessimista tem alternativa sem SQLState. A cada reclassificação, origem, pilha e
categoria anteriores são removidas antes de preencher a falha atual; o UUID de
correlação permanece. ProblemDetail público continua genérico.
Não há alteração do schema JSONL, fila, descarte ou retenção. Registros anteriores
não podem recuperar causas que não foram armazenadas; aplicar exige backend novo.

X-Request-Id/eventoId correlacionam resposta; Traceid é o MDC válido de 32
hexadecimais, opcional. Não inventar trace quando o agente está ausente.

Rotas desconhecidas usam padrão seguro; só lista explícita de caminhos fixos
(favicon, robots, manifest e Chrome DevTools) pode substituir curinga por
caminho exato, sem query. Registros antigos com /** não permitem reconstruir
o endereço. Não passar a registrar caminho bruto para resolver essa lacuna.

`GET /.well-known/appspecific/com.chrome.devtools.json` com 404 é compatível
com a descoberta automática de workspace do Chrome: arquivo opcional, não
uma falha funcional por si só. A pilha dos filtros indica passagem da request,
não prova origem do defeito. Não criar arquivo expondo caminhos locais nem
silenciar todos os 404 para reduzir ruído. Referência:
[Chrome DevTools](https://developer.chrome.com/docs/devtools/automatic-workspaces).

Sucessos de consultas aos próprios logs e estáticos selecionados não entram
nos totais, evitando realimentação. Falhas relevantes permanecem registradas.
Endpoints dados/serie são administrativos, no-store, com datas validadas.

### Armazenamento e métricas

| Limite | Comportamento |
| --- | --- |
| Janela | Até 10.000 eventos, com expiração por idade antes de consultar |
| Fila / escrita | 512 eventos; um escritor; fila cheia não bloqueia a request |
| Consulta | Até sete dias; página de 20; sem regex arbitrária ou varredura de disco |
| Disco | JSONL privado; rotação 5 MiB; teto assíncrono de 25 MiB rotacionados, mais ativo |
| Replay | Até 64 arquivos/30.000.000 bytes, linhas de até 8192 caracteres |
| Manutenção | Até 64 arquivos reconhecidos, 6.000.000 bytes por arquivo e 36 MiB no conjunto |

**Política decidida em 30/11/2026:** expirar eventos com idade superior a sete
períodos de 24 horas, também no arquivo ativo. O limite exato é preservado;
limites de quantidade/tamanho podem encurtar o histórico. Não prometer sete dias
completos nem eliminação em horário exato. Relógio incorreto, processo parado,
falta de permissões/disco ou arquivos além dos limites impedem essa garantia.

DiarioOperacional usa o Clock da aplicação; o escritor executa a manutenção
quando há vencimento e limita tentativas a uma por minuto. Não depende de novas
requisições: o poll periódico continua com a aplicação ativa. Ao iniciar, limpa
antes do replay; rejeita eventos já expirados e descarta os que venceram na fila.
Consultas removem vencidos da memória, sem I/O de disco. Durante a manutenção,
a fila pode acumular e chegar ao limite; descartes continuam sinalizados.

RetencaoDiarioOperacional trata somente arquivos regulares diretamente no LOG_DIR
com nomes eventos.jsonl ou eventos.AAAA-MM-DD.N.jsonl, sem seguir links ou
subdiretórios. Preserva eventos recentes; regrava por temporário no mesmo diretório
e troca atômica, ou remove arquivo que ficou sem registros. Temporários próprios
com nome .retencao-eventos-N.tmp são descartados na limpeza seguinte após
interrupção, com os mesmos limites de inventário/tamanho. LOG_DIR é por instância;
não compartilhar entre processos simultâneos. Não há fallback para
sobrescrita parcial. Linha inválida usa a última modificação do arquivo como
referência de idade; escrita no arquivo pode alterar essa referência. Não é prova
de data/autenticidade, e o diário não é evidência imutável. Não preservar incidente
apenas nele: copiar evidência necessária para destino privado e controlado.

Antes de modificar arquivos, valida o inventário inteiro e seus limites. Excesso,
falha de leitura/limpeza/movimento atômico sinalizam retencaoDisponivel=false e
falhasRetencao; a escrita permanece suspensa até manutenção bem-sucedida. A janela
em memória continua disponível. Janela/arquivos têm contadores de expiração
distintos, não somáveis como pessoas/eventos únicos. Os contadores são locais e
reiniciam com o processo. Campos antigos de Estado/HTTP foram preservados.

A UI informa retenção indisponível, descartes, falhas e janela parcial. A falha
de retenção pode se recuperar após nova verificação; erro do próprio appender
continua retido até reinício. Não apagar esse sinal só porque isStarted retornou
true. Replay valida campos obrigatórios, instante, nível, status 100–599,
duração finita não negativa e trace nulo/32 hex. Inválidos são contados/ignorados.

LOG_DIR fica fora de uploads/static, sem links; Git e Docker excluem logs.
Testes de arquivo usam @TempDir e relógio controlado. Nunca abrir o diário real
para comprovar a política. A rotação Logback continua adicional, assíncrona e
sem quota rígida de filesystem; monitorar disco e alertas operacionalmente.

O driver local 10m/3 da aplicação já existe. Para PostgreSQL, o override
opt-in docker-compose-db-logs.yml prepara o mesmo limite e **não entra no deploy
normal**. Aplicar exige recriação/reinício do banco: somente após backup/restore
validado, revisão do Compose mesclado e janela autorizada. Não apagar volume;
rotacionar stdout/stderr não limita PGDATA, WAL, dumps ou logs internos em arquivo.
GHCR/imagens com tag/cache exigem política própria; não usar prune global/volumes.
Uploads só podem ser classificados órfãos após comparar todas as referências do
banco e preservar URLs legadas. Não aplicar TTL técnico ao histórico de negócio.

Totais/p95 referem-se à janela e à instância, não histórico completo.
Taxa HTTP = (2xx+3xx)/total; não é taxa de login ou disponibilidade.
P95 nearest-rank mede servidor, exclui rede/navegador. Sem base, mostrar ausência.
Alerta visual: mais de dez ERROR nos últimos cinco minutos da janela,
independente dos filtros do diário; sem envio externo.
A 1 evento/s, 10 mil eventos cobrem ~2h46; a 10/s, ~16m40. Não chamar isso de
dia completo. Crash, sobrecarga e múltiplas instâncias têm limites de cobertura.

## Riscos e decisões operacionais

IDs Axx referem-se à [auditoria consolidada](workflow-qualidade-git.md#auditoria-consolidada).

| Prioridade | Condição/impacto | Ação e confirmação |
| --- | --- | --- |
| P1 · A01/A03 | Escrita no repo permite modificar workflows; políticas YAML não isolam colaboradores | Proteção/revisão obrigatória e environments conforme plano; chave diagnóstica mínima; testar negação |
| P1 · A04 | Host SSH sem identidade confirmada permite interceptação | Exigência de fingerprint retirada localmente a pedido do usuário em 17/11/2026; risco permanece aberto, sem substituto; chave privada não confirma o host |
| P1 · A05 | Retenção sem backups periódicos pode deixar recuperação insuficiente | Mínimo de três preparado; definir cópia externa e restaurar em banco isolado |
| P2 · A11 | Legado pode continuar como UID 0; faltam limites CPU/RAM | Migrar ownership de forma planejada, medir antes de limitar; não chmod/chown geral |
| P2 · A12 | Compose publica porta em todas as interfaces; alcance depende do firewall | Usuário confirmou bloqueio externo; verificar consumidores antes de bind loopback |
| P2 · A20 | CVE posterior ao deploy não dispara scan | Planejar scan periódico do inventário publicado, sem deploy automático |
| P2 | Tokens Grafana apareceram em material compartilhado | Titular deve confirmar revogação/rotação; nunca copiar valor para docs/testes |
| P2 | CSP parcial, rate limit local, dados/dumps sem criptografia comprovada | Revisões específicas e evidência de infraestrutura; não declarar resolvido |
| P2 | Galeria consulta coleção inteira, contexto legado e primeiro vínculo concorrente | Medir consulta; testar corrida; migrar compatibilidade por lote |

O usuário informou que PostgreSQL não está publicamente acessível; informação
do responsável não equivale a varredura independente.
Cookies seguros observados anteriormente em /login são evidência pontual,
não auditoria contínua. Grafana local não comprova produção monitorada.

## Incidentes e recuperação

### Credencial histórica de banco — revisão de 26/11/2026

A auditoria encontrou uma senha literal em versões antigas de
`src/main/resources/application.properties:4`, presentes nos commits
`6e3c23b` e `c30910e`; a retirada ocorreu em `930a8f1`. Não reproduzir o valor
em documentação, fixtures, mensagens ou arquivos de bloqueio. O usuário confirmou
a troca em todos os ambientes. A comparação local em memória confirmou que
`Auth.env` usa outro valor; não houve autenticação com a senha antiga nem
verificação independente da revogação no servidor.

Por decisão do usuário, preservar o histórico e os SHAs citados no artigo.
A credencial antiga permanece legível no histórico; a proteção depende de sua
revogação e de não ser reutilizada. Arquivos de ambiente continuam ignorados.
Se houver evidência de uso ativo ou outro segredo, reavaliar rotação e limpeza
coordenada; não executar force-push como correção automática.

A barreira compartilhada pelo hook e CI passa a reconhecer também
`spring.datasource.password`, inclusive valores entre aspas. Os testes usam
Git descartável e canários fictícios, conferem os modos Staged/Repository e
recusam senha no índice mesmo quando a cópia de trabalho já foi corrigida.
Essa verificação não substitui uma varredura completa de segredos e do histórico.

**25/10 — corrupção:** objetos/packfiles ilegíveis e conteúdo estranho em
arquivos; clone remoto íntegro e checkpoints permitiram recuperação.
Causa raiz inconclusiva: armazenamento, interrupção de escrita ou operação
destrutiva são hipóteses. Não atribuir ao Git sem evidência.
Nunca sobrepor .git suspeito ao clone íntegro.

**Codificação PowerShell:** regravação alterou CSS. Usar UTF-8 explícito,
diff e comparação de conteúdo; tamanho/linhas não provam integridade.

**0.4.2 — HTML truncado:** primeira visita à galeria usava CSRF diferido só
depois do commit parcial da resposta. HTTP 200 podia terminar em
ERR_HTTP2_PROTOCOL_ERROR. PortalBibliotecasController materializa o token
antes da view. Preservar PortalRenderingHttpTest com servidor real/cliente
sem cookies; não resolver desativando CSRF ou aumentando buffer.

**0.5.0 — permissões dos volumes:** uploads pertenciam a identidades legadas
e o diário privado novo precisava escrever sem alterar os uploads.
PRs #55/#56 preservam UID/GID existente, adicionam grupo da raiz de uploads
e preparam somente raiz vazia dos logs. Volume-nocopy impede que a imagem
reescreva metadados; diário não vazio de outro dono bloqueia publicação.
Smokes novo/legado são obrigatórios; manter essa compatibilidade até migração
operacional comprovada. Não conceder capabilities ao Java para contornar.

### Ensaio automatizado de recuperação — 30/11/2026

`node scripts/ci/testar-recuperacao-postgres.mjs --executar --bin DIRETORIO`
é opt-in e só trabalha em cluster próprio, temporário, loopback, porta dinâmica,
com senha aleatória e ambiente PostgreSQL herdado removido. Nunca adaptar esse
executor para receber dump/URL de produção: a fronteira é exclusivamente sintética.
Usa SQL das migrations publicadas, não o motor Flyway/JPA, e não cria histórico
fictício. Compara dados de todas as tabelas, colunas, tipos/defaults, constraints,
índices e sequências. Reparse de CHECK em tabelas temporárias elimina diferenças
de representação do PostgreSQL sem ignorar expressões; testes negativos conferem
unicidade, CHECK e isolamento institucional. Dump truncado deve falhar com
transação única e sem tabelas parciais. Saída contém metadados/hashes, não credenciais.

A execução local passou no PostgreSQL 18.6/Windows (25 tabelas, 17 sequências).
Produção declara PostgreSQL 16: compatibilidade nessa versão/Linux ainda é
pendência explícita. Os oito testes de contrato entram no job existente; isso
não significa que o GitHub executou o restore real. Não repetir a suíte da
aplicação sem alteração/razão nova; o ensaio é evidência separada.

Remover somente o cluster criado pelo próprio executor após confirmar parada;
falha de parada preserva o temporário. Interrupção forçada pode deixar recursos,
que exigem conferência pelo caminho exato. Dumps reais são SQL potencialmente
executável: restore apenas de fonte confiável em ambiente isolado, com papéis
restritos e sem exposição de rede/destinos externos. Hash não substitui cifra,
autenticação ou teste de recuperação.

L02/L03 continuam abertos: faltam operação SSH, agenda periódica, destino externo
privado/cifrado, alertas de falha/atraso e restore representativo de PostgreSQL,
uploads, roles/grants e configurações seguras. Git/GHCR não substituem esses dados.
A etapa 3 de privilégios reais depende dessa capacidade de recuperação.
Critérios e decisões pendentes no
[checkpoint e pendências](contexto-e-arquitetura.md#checkpoint).

### Separação de papéis PostgreSQL — preparação da etapa 3

O Compose usa a mesma identidade de bootstrap no Java e no deploy; na instalação
nova, a imagem oficial cria POSTGRES_USER como superusuário. Estado de produção
é desconhecido até inventário. Trocar a variável em volume existente não muda
atributos/ownership de usuários. Não alterar papéis reais antes de restore
operacional validado. A etapa 3 permanece parcial, mesmo com ensaio aprovado.

`scripts/banco/diagnosticar-privilegios.sql` é somente leitura, sem senhas/dados,
com catálogo como search_path, flags/memberships, DB/schema/ownership, tabelas,
sequências e default privileges. Executar com a identidade avaliada, em conexão
autorizada; resultado é metadado operacional privado. Há limite de 200 tabelas e
200 sequências; conferir os totais. Não é auditoria completa dos outros bancos,
pg_hba.conf, certificados ou funções SECURITY DEFINER. Não confundir conexão
via Unix socket/trust com autenticação TCP por senha.

O módulo de papéis do ensaio é exclusivo de cluster descartável: três credenciais
aleatórias, migrador proprietário sem superusuário, runtime DML sem DDL e backup
SELECT sem grupos globais. Testa dez recusas SQLSTATE 42501, flags, memberships,
grants futuros e dump/restore com conexões distintas reais. O SQL das migrations
é aplicado sem motor Flyway/JPA; runtime Java/PG16/Linux não foram validados por
essa prova. Dumps sem ACL exigem reaplicar grants após restore.

Não entregar credencial do migrador ao mesmo Java para alegar isolamento contra
comprometimento da JVM. Planejar execução Flyway temporária separada, depois Java
com FLYWAY_ENABLED=false/ddl-auto=validate e somente credencial runtime. Revisar
gates e scripts juntos; não conceder DDL como correção emergencial de grants.
Não usar default DML amplo para runtime nem permitir escrita em flyway_schema_history;
novos objetos exigem revisão por release. Backup de leitura ainda contém dados
sensíveis: destino privado/cifrado e credencial fora do processo Java.
O ensaio não habilita RLS; isolamento institucional continua no backend.
Plano de transição, limites e fontes no
[checkpoint e pendências](contexto-e-arquitetura.md#checkpoint).


Diagnóstico extra de 30/11: a cópia histórica repositorio-original-com-git não
é fonte Git confiável de recuperação. Em metadados copiados para TEMP, criar refs
revelou sete objetos corrompidos e seis referências inválidas (fsck exit 3);
232 arquivos original/cópia têm hashes idênticos. Raiz ativa e clone alternativo
histórico passam no fsck. Original preservado; não criar refs, limpar objetos ou
copiar essa .git sobre o projeto para mascarar falhas. Reconstrução deve usar
fonte saudável em outro destino, preservando diferenças de trabalho e a política
separada de credenciais/dumps. Isso não prova corrupção do banco ou da aplicação.


Mitigação posterior, ainda em 30/11: repositório histórico bare c77e506 criado em
LOCALAPPDATA/Biblioteca/Recuperacao/historico-c77e506-20261130, sem checkout de
configurações antigas, hardlinks ou alternates. HEAD/árvore e fsck conferidos;
241 arquivos elegíveis/metadados originais tiveram hashes preservados. A diferença
package.json fica em diferencas-preservadas, sem aplicação automática. Isso não
reconstrói o HEAD exato perdido nem recupera dados do banco/uploads. O original
corrompido continua preservado e não é fonte de deploy; não confundir a cópia
histórica alternativa com backup atual ou cópia externa contra falha do disco.

### Procedimento de recuperação

1. Parar escritas afetadas e preservar originais/hashes.
2. Validar Git, fonte, banco e uploads separadamente.
3. Trabalhar sobre cópia/clone íntegro, reaplicando conteúdo com procedência.
4. Não copiar .git suspeito, executar prune/gc ou usar reset/clean como reparo.
5. Restaurar dados em ambiente isolado, testar migrations/fluxos e validar uploads.
6. Gerar checkpoint verificado; integrar/publicar somente com autorização.

Dangling objects em git fsck sem erro de leitura/hash não provam corrupção.
Git remoto, imagem, dump e uploads protegem estados diferentes.
Backup no mesmo volume não protege contra falha desse volume.
Aplicar cópia externa/3-2-1 e testar restauração; rollback de imagem não
desfaz schema. O diário operacional não é backup nem auditoria imutável.

DAST/Nikto/Gobuster/injeções só em alvo explicitamente autorizado, ambiente
isolado, dados sintéticos, taxa limitada e critério de parada. Cada achado vira
regressão. Executar JavaScript no console do próprio navegador não demonstra XSS.

## Engajamento — candidata 0.5.4

Coleta autorizada para sessões autenticadas e visualizações públicas agregadas.
Sem eventos identificáveis de visitantes públicos, IP, User-Agent, e-mail,
formulários, tokens, buscas ou caminhos com IDs. Catálogo fechado limita
cardinalidade; endpoint de consulta retorna somente agregados ao administrador
global. Cargo administrativo local não concede acesso. POST de atividade exige
sessão válida, CSRF e a conta esperada da página; contexto de navegação existente
continua protegido. O corpo não escolhe usuário, segundos, etapas ou biblioteca.
Antes da desserialização, o JSON de atividade aceita até 1 KiB, incluindo
fluxos sem Content-Length. O leitor limitado é compartilhado com suporte,
que mantém 32 KiB. A recusa usa 400/CORPO_INVALIDO, sem refletir o corpo.
Conta desativada perde consulta global e não continua creditando atividade.
Sinais repetidos evitam nova transação de coleta, mas não pulam a validação
da conta, da sessão e do CSRF. Logout simultâneo não deve virar 500.

Sessões vinculadas à conta expiram em 30 dias; agregados em 90. Exclusão global
da conta remove sessões identificáveis por FK cascade; totais sem identidade
permanecem até expirar. Não há coleta de consentimento por meio deste recurso
nem alegação de conformidade jurídica; o protótipo de Termos permanece separado.

A rotina limpa em lotes e sinaliza atraso (também em
`biblioteca.engajamento.limpeza.atrasada`). Exclusão física pode aguardar o
próximo ciclo ou o escoamento de backlog; monitorar essa condição. O painel
consulta sete dias, abaixo da retenção das sessões. Backups seguem sua política
própria: a expiração no banco ativo não apaga retroativamente backups.

Métricas são indicativas, não trilha de auditoria de atos jurídicos: heartbeat
pode ser suspenso/forjado pelo próprio titular e quedas podem perder medições.
Falhas de coleta têm contador `biblioteca.engajamento.falhas` por instância e
aviso sem dados pessoais; preservar a observabilidade externa. Falhas de
SQL ou de transação suspendem tentativas de gravação por 30 segundos, com
retomada automática e sem fila. Não há promessa de recuperar medições
perdidas. Consultas administrativas e expiração permanecem independentes.
A coleta ainda usa o pool do sistema: a pausa reduz novas tentativas depois
da falha, mas não remove a espera da primeira conexão nem substitui limites
de infraestrutura. Monitorar saturação e medir latência no ambiente real.
O interruptor
`ENGAJAMENTO_HABILITADO=false` impede nova coleta após reinício, mas mantém
limpeza. Nenhum segredo, serviço externo ou exposição adicional de Actuator.
