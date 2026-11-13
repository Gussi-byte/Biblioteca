# Segurança e recuperação

## Relatório global do portal

`/portal/administracao/**` verifica contas ativas explicitamente autorizadas
por `PORTAL_ADMIN_IDS`, sem herdar cargos institucionais. O padrão vazio é
fechado. A mesma regra controla o link compartilhado no desktop/mobile e é
revalidada no controller. Concessão/revogação exige alteração operacional da
configuração e reinício; não há endpoint de autopromoção. Não preencher IDs
reais em arquivos versionados nem transformar uma conta local em global
automaticamente. Um ID autorizado precisa ser conferido no banco correto.

Os atributos globais do template resolvem a conta uma vez e reutilizam a mesma
entidade para calcular `administradorPortal`. Não cachear identidade/permissões
entre requisições. O filtro e o controller continuam revalidando o acesso;
reduzir consultas redundantes não autoriza remover essas barreiras.

Em produção, `deploy.yml` lê `secrets.PORTAL_ADMIN_IDS`, encaminha pela lista
`envs` da ação SSH e injeta `PORTAL_ADMIN_IDS` na função `iniciar_aplicacao`.
O mesmo caminho atende a nova imagem e a restauração da anterior. Secret ausente
vira lista vazia, sem concessão implícita. Não imprimir seu conteúdo nos logs.
Mudança no secret exige novo deploy/recriação do contêiner; não altera o banco.

Carregamento ocorre na inicialização: editar `Auth.env` com o processo em
execução não atualiza a lista de IDs. Reiniciar a aplicação antes de validar
o acesso. Ausência do botão e HTTP 403 podem indicar configuração não recarregada;
não substituir a autorização global por cargo institucional para contornar isso.

Resposta do relatório usa `Cache-Control: no-store`, agrega dados da rede e
não lista contas, e-mails, empréstimos individuais, credenciais ou logs.
A identificação do próprio titular permanece no componente de perfil.
Consulta é somente leitura, exige autenticação/autorização e não altera
sessão institucional, vínculos ou schema. O filtro mensal é validado no servidor.

Os totais atuais não são snapshots históricos. Exclusões autorizadas de
histórico afetam as contagens; não utilizar este relatório como auditoria
imutável. Nenhum login mensal é estimado por quantidade de contas: a fonte
de eventos de autenticação ainda deve ser conectada ao monitoramento.

Grafana é uma etapa externa futura, com coleta, fontes, retenção, limites e
credenciais próprias. Não habilitar Actuator globalmente, montar socket Docker
no aplicativo ou publicar logs para viabilizar o painel. A regra legada de
Actuator por cargo institucional não foi ampliada neste lote e deve ser revista
no planejamento de uma coleta técnica restrita.

## Modelo de ameaça resumido

Superfícies principais:

- portal, cadastro, login local e OAuth;
- APIs autenticadas e administrativas;
- upload de capa, avatar e identidade visual;
- cookies de sessão e Remember-Me;
- PostgreSQL, Flyway, dumps e uploads persistentes;
- Open Library, Google OIDC, GHCR, GitHub Actions e SSH;
- navegador, templates e JavaScript.

Perfis institucionais: `LEITOR`, `BIBLIOTECARIO` e `ADMINISTRADOR`. Autoridade
é contextual à biblioteca. Um papel futuro do portal será separado.

## Controles confirmados

- Spring Security com CSRF e autorização por método/rota;
- BCrypt para senhas;
- Google OIDC com e-mail verificado e identificação por `sub`;
- sessão com troca de ID, cookie HttpOnly/SameSite e sem URL rewriting;
- Remember-Me JDBC revogável, chave externa e cookie configurável como Secure;
- rate limit local para falhas de login por conta/origem;
- eventos de autenticação pseudonimizados;
- JPA/JDBC parametrizado;
- Thymeleaf escapa texto e JavaScript prefere `textContent`;
- upload validado por conteúdo, dimensão e recodificação;
- CSRF também na seleção efetiva de biblioteca;
- Open Library sem URL arbitrária do usuário;
- GitHub Actions de terceiros fixadas por SHA;
- Actuator restrito a administrador;
- barreira local/CI para secrets, dumps, conflitos e corrupção textual.

Nunca registrar senha, token, cookie, segredo OAuth/CSRF, corpo completo ou dado
pessoal em claro. E-mail/telefone só aparecem em fluxo autorizado.

## Riscos residuais priorizados

### Diário operacional interno — 13/11/2026

- Rotas: `/portal/administracao/logs` e `/portal/administracao/logs/dados`.
  Proteção dupla: matcher global existente e `AcessoAdministrativoPortal` no
  controller. Cargo ADMINISTRADOR de uma biblioteca não concede acesso. Respostas
  técnicas não usam cache. Não criar bypass de autenticação durante falha do banco.
- Um evento por requisição síncrona: UUID gerado no servidor, instante, nível,
  código, descrição fixa, classe de origem, método, padrão de rota, status e
  duração. `X-Request-Id` e `eventoId` correlacionam o Problem Details.
  Trace ID do Grafana só aparece se já disponível no MDC; pode ser nulo.
- Não capturar corpo, query string, cabeçalhos de entrada, IP, e-mail, cookies,
  senha, mensagem técnica de exceção, SQL nem suas causas. Caminhos desconhecidos
  viram `/(não mapeada)`. Pilha interna: até dez referências a métodos da aplicação,
  sem mensagem, argumentos ou caminhos do sistema de arquivos.
- Autenticação reutiliza a correlação HTTP. Falha/bloqueio de login é WARN
  mesmo quando o formulário responde com redirecionamento 302.
- Erros usam Problem Details (RFC 9457) com extensão `mensagem` para compatibilidade.
  Ausência de recurso estático tem código `RECURSO_ESTATICO_NAO_ENCONTRADO` e
  classe técnica identificada, sem repassar a mensagem da exceção ou seu caminho
  bruto. Quando a rota é curinga, somente uma lista explícita de caminhos fixos
  do navegador (favicon, robots, manifest e Chrome DevTools) pode registrar o
  endereço exato; preservar o padrão nos demais casos e nunca registrar query.
  Falhas de favicon são registradas; seus sucessos permanecem fora das métricas.
  Registros antigos com `/**` não permitem recuperar o endereço original.
  Preservar 400/401/403/404/409 e usar 503 para falha de acesso a dados; inesperados
  retornam 500 com mensagem fixa. Detalhes de falhas externas não são repassados.
  Não converter todo erro de framework em 500. Fora do MVC, o contêiner permanece
  configurado sem mensagem técnica, exceção, binding errors ou stack trace público.
- Testes simulam recurso ausente, conflito, banco indisponível e erro inesperado
  usando controller restrito ao código de testes. Não há endpoint de simulação
  ou botão de provocar falhas no artefato de produção.
- Escrita em uma thread, fila de 512 eventos, nunca bloqueando requisição por
  fila cheia. Janela consultável: 10 mil eventos; página de 20; filtros de até
  100 caracteres e período de no máximo sete dias. Consulta não varre disco nem
  executa regex fornecida pelo usuário. Contadores de descarte/falha ficam visíveis.
- JSONL em diretório privado `LOG_DIR` (local: `logs`), fora de estáticos e uploads.
  Deploy preparado: volume Docker `biblioteca_logs` em `/app/logs`, separado de
  uploads e testado antes da parada. Não alterar ownership de uploads ou abrir
  permissões do host para viabilizar o diário.
  Runtime preserva o UID/GID do contêiner existente e adiciona o grupo da raiz
  de uploads; sem contêiner anterior, usa o dono do mount. Preparação isolada
  recebe CHOWN/FOWNER para a raiz vazia do volume de logs e DAC_READ_SEARCH
  somente para conferir que o diário privado de outro dono está vazio, com uploads
  somente leitura. Diário não vazio de outro proprietário bloqueia o deploy;
  nenhuma capability adicional é concedida ao Java.
  Todas as montagens do volume de logs usam `volume-nocopy`, preservando o
  proprietário e modo 700 mesmo quando o diário ainda não tem arquivos.
- Logback: rotação em 5 MB, histórico de sete dias e teto de 25 MB para arquivos
  rotacionados. Arquivo ativo e limpeza assíncrona tornam esse teto aproximado,
  não quota rígida. Retenção por data depende da rotação; não prometer sete dias
  completos sob alto volume. Sem atividade, o arquivo ativo pode conter eventos
  anteriores até a próxima rotação.
- Reinício recupera arquivos JSONL reconhecidos, limitando leitura a 30 MB/64
  arquivos e linhas de 8192 caracteres. Linhas inválidas são contadas e ignoradas;
  arquivos grandes ou fora do orçamento de leitura não entram na consulta.
  Validar também o conteúdo do evento: campos textuais obrigatórios, instante,
  nível, status HTTP entre 100 e 599, duração finita não negativa e Traceid nulo
  ou hexadecimal de 32 caracteres. JSON sintaticamente válido não basta.
  Regressão em `DiarioOperacionalTest` mistura linhas parciais, nulas, malformadas
  e válidas e confirma recuperação sem interrupção. Isso não atesta autenticidade
  dos arquivos nem permite confiar em diretório modificável por terceiros.
  `.gitignore` e `.dockerignore` excluem `logs`; não enviar o diário no contexto
  de build ou no repositório.
- Falha de armazenamento mantém janela em memória e expõe degradação. A fila pode
  perder dados sob sobrecarga, crash ou parada abrupta. Não tratar como auditoria
  imutável, mecanismo antiadulteração ou arquivo consolidado de várias instâncias.
- Métricas da janela no período: requisições, 5xx, taxa 5xx/total, sucesso HTTP
  (2xx+3xx)/total, média e p95 por nearest-rank. Sucesso HTTP não é taxa de login
  nem teste da conexão do banco. Latência é medida no servidor; exclui navegador,
  rede e arquivos estáticos. Não representar falta de amostras como serviço saudável.
- Alerta visual com mais de dez ERROR em cinco minutos da janela, independente
  dos filtros da lista. Sem alerta externo. Consultas bem sucedidas ao painel
  não entram nas contagens, evitando realimentação. Indicadores usam apenas o
  período; filtros textuais, nível e método HTTP refinam a lista. A interface
  mantém avisos de falha de consulta e indisponibilidade da persistência; os
  limites e contadores de truncamento permanecem na API e nesta documentação,
  sem o rodapé técnico extenso na tela.
- Reutilizar Logback/Jackson presentes, sem Pino, collector ou SDK adicional.
  Surefire desativa persistência dos testes gerais; testes de arquivo usam
  `@TempDir`. Não misturar eventos sintéticos com o diário local de uso.


### Preparação de hardening — 12/11/2026

O usuário confirmou que PostgreSQL não está exposto externamente. Não alterar
a porta/rede do banco neste lote; a confirmação operacional não é uma varredura
independente feita pelo Codex.

A revisão automática inicialmente rejeitou o patch conjunto por risco de
bloquear/interromper deploys. O usuário autorizou explicitamente as demais
restrições em 12/11/2026. Docker e gates SCA estão agora implementados no
workflow local; isso não executa deploy nem altera o servidor em funcionamento.

Uma alternativa reduzida de CSP foi aprovada pela revisão automática e aplicada
localmente: `base-uri 'self'; object-src 'none'; frame-ancestors 'none'`.
A busca estática não encontrou `<base>`, `<object>` ou `<embed>` nas telas e
scripts revisados. A política completa continua em Report-Only; scripts, estilos,
fontes e formulários não receberam novos bloqueios. Não houve deploy deste lote.

Escopo e limites:

1. **Próximo passo de CSP:** avaliar `form-action 'self'` após revisar formulários
   e autenticação externa. Não bloquear scripts/fontes ou remover estilos inline
   sem validação de navegador. As três diretivas já aplicadas não constituem
   bloqueio completo de XSS.
2. **Docker implementado no workflow:** raiz read-only, capabilities removidas, `no-new-privileges`,
   limite de 512 processos/threads, `/tmp` em tmpfs de 256 MiB e uploads no volume
   atual. Logs locais rotacionados em três arquivos de 10 MiB. Um preflight com
   arquivo temporário vazio verifica escrita em uploads ANTES de parar o
   contêiner atual, sem chown/chmod de conteúdo existente. CI deve testar o
   filesystem restrito usando `scripts/ci/testar-runtime-docker.sh` com PostgreSQL
   e volume descartáveis. O contêiner anterior fica parado e renomeado até validar
   o novo; falha restaura sua configuração original, sem impor a ele novas flags.
   Pode afetar bibliotecas que escrevam fora de uploads/tmp;
   limites precisam ser validados sob uso. Usuário não-root e limites CPU/RAM
   dependem de permissões/dimensionamento do servidor, fora desta aplicação inicial.
3. **Dependências/CI implementados:** npm audit e Trivy para o JAR empacotado e a imagem
   identificada por digest, bloqueando HIGH/CRITICAL antes do deploy, sem
   descartar automaticamente vulnerabilidades sem correção. Falha do scanner
   não equivale a análise aprovada. Relatórios JSON como artefatos por sete dias;
   scanners no CI, sem dependência de produção. Dependências antigas podem
   bloquear o primeiro pipeline e precisam de diagnóstico antes de nova tentativa.
   Referências verificadas: Trivy v0.76.2;
   trivy-action v0.36.0 no commit `ed142fd0673e97e23eac54620cfb913e5ce36c25`;
   upload-artifact v7.0.2 em `cf430e030ddbb5b0abf93d22962f4752f3646cd9`.

O CI executa Maven `verify` em push/PR para develop/main. PRs para `main` também
constroem uma imagem local, analisam SO/JAR e executam smoke com dados sintéticos,
sem publicar imagem ou usar secrets de produção. O smoke reutiliza a imagem
local quando disponível; caso contrário, faz pull da referência recebida.
Na publicação em `main`, os gates são repetidos: a imagem SHA é enviada ao GHCR para
análise por digest; falha pode deixar essa imagem candidata no registry, mas
não promove latest/versão nem libera deploy. O SSH usa o mesmo digest analisado.
Não afrouxar o gate por indisponibilidade do scanner ou por CVE sem correção.

Para JAR, usar Trivy `rootfs`: o modo `fs` ignora esse artefato. Exigir pacotes
Java no JSON e `list-all-pkgs: true` na action; relatório vazio não aprova o
pipeline. Para a imagem, confirmar também cobertura dos pacotes do sistema.

Validação local do hardening: Maven `clean verify` contabilizou 331 testes,
zero falhas/erros e um skip condicional PostgreSQL; 108 testes JavaScript e
14 bundles CSS passaram. npm audit: zero vulnerabilidades. Trivy 0.76.2 em
`rootfs target`: 121 pacotes Java, zero HIGH/CRITICAL na base consultada em
12/11/2026. Isso não é prova de ausência de vulnerabilidades de outras classes.
Actionlint, ShellCheck e sintaxe Bash passaram; barreira Repository verificou
731 arquivos. Simulação do trecho de rollback cobriu sucesso, falha de startup
e falha de rename, preservando o contêiner original nos cenários de falha.
`set -Ee` é necessário para herdar o trap ERR nas funções.

Docker não está disponível localmente. Smoke real do runtime, análise da imagem
e teste PostgreSQL condicionado permanecem obrigatórios no CI; não registrar
esses passos como executados nem como aprovação Verifly deste estado local.

Sem nova publicação nesta preparação. Tokens Grafana expostos precisam ter sua
rotação confirmada pelo titular; não manipular credenciais externas para testar.

### Cookies e sessão confirmados

Produção foi consultada passivamente em `/login`, sem registrar o valor do
cookie: `JSESSIONID` com Path=/, Secure, HttpOnly e SameSite=Lax. Domínio não
é declarado (host-only). Configuração local mantém Secure=false para HTTP;
o deploy fornece `SESSION_COOKIE_SECURE=true` e `REMEMBER_ME_SECURE_COOKIE=true`.

- Sessão: 30 minutos de inatividade por padrão, ID trocado no login,
  identificação somente por cookie e sem reescrita do ID em URLs.
- Remember-Me: opcional, `BIBLIOTECA_LEMBRAR`, HttpOnly/SameSite=Lax,
  Secure em produção, duração padrão de 14 dias (configurável entre 1 e 30),
  tokens JDBC e remoção no logout global. Não confundir a expiração da sessão
  com a duração do login persistente: ele pode autenticar uma nova sessão.
- Logout global invalida sessão; retornar de uma biblioteca ao portal mantém
  a conta autenticada por decisão funcional.
- Falhas de login têm limite por conta/origem e por origem, com estado local
  em memória; não constitui proteção distribuída nem defesa de DDoS.
- HttpOnly reduz leitura do cookie por JS, mas XSS ainda pode agir pela sessão.
  SameSite=Lax não substitui CSRF; manter ambos. O proxy precisa remover headers
  Forwarded/X-Forwarded-* enviados pelo cliente antes de definir os confiáveis.

`CookieSessaoProducaoHttpTest` verifica Set-Cookie de servidor servlet real com
flags de produção, em loopback/H2. Não é ensaio TLS do servidor remoto.
`CookieRememberMeSegurancaTest` verifica emissão segura e revogação com repositório
sintético. Testes existentes cobrem troca do ID, logout e tentativas de injeção.

Validação deste lote: 42 testes direcionados, zero falhas/erros/skips,
incluindo a CSP básica efetiva e os dois testes de cookies. `npm audit
--audit-level=high` não encontrou vulnerabilidades nas dependências npm;
isso não cobre dependências Java nem a imagem Docker. `git diff --check` passou.

### Pendências anteriores

1. CSP completa permanece `Report-Only` e permite estilo inline; somente
   base-uri, object-src e frame-ancestors têm bloqueio efetivo neste lote local;
2. rate limit é em memória, reinicia e não coordena múltiplas instâncias;
3. logs não possuem centralização, retenção, métricas e alertas completos;
4. usuário não-root e limites CPU/RAM ainda dependem de preparação operacional;
   novas restrições locais só passam a valer após CI e publicação autorizada;
5. PostgreSQL foi confirmado pelo responsável como não exposto externamente;
   preservar firewall/rede e revisar a proteção após mudanças de infraestrutura;
6. Dependabot, SBOM e attestation continuam fora deste lote; SCA Java/imagem
   estão preparados no workflow e precisam concluir a primeira execução real;
7. criptografia de volume, banco e dumps não foi comprovada pelo repositório;
8. rollback de imagem não reverte migration;
9. contexto ausente ainda possui fallbacks de compatibilidade a remover;
10. concorrência do primeiro vínculo precisa de teste dedicado;
11. minimização de DTOs e mensagens públicas exige revisão contínua;
12. monitoramento de CPU, memória, disco, latência e erros ainda é externo.

Não declarar ausência de SQLi, XSS, SSRF ou corrupção apenas porque os testes
atuais passaram. O correto é registrar controles testados e cobertura limitada.

## Diagnóstico do lote portal/galeria — 06/11/2026

Revisão estática de controllers, serviços, configuração HTTP, templates e ES
Modules novos: nenhum achado crítico confirmado nesse escopo. Isso não é
certificação de ausência de vulnerabilidades nem avaliação do servidor real.

Evidências específicas:

- `galeriaDeveListarPublicasSemExporBibliotecasPrivadasOuInativas`: catálogo
  público não revela instituições privadas/inativas ou tema institucional;
- `galeriaDeveEscaparMarcacaoPersistidaNosDadosPublicos`: payloads de imagem
  com handler e de script são escapados pelo Thymeleaf no HTML renderizado;
- `selecionarBibliotecaSemCsrfNaoDeveAlterarASessao`: POST sem token é recusado
  e não seleciona biblioteca;
- `cadastroCentralEEntradaPublicaDevemManterPerfilLeitor`: cadastro real,
  login e entrada mantêm autoridade LEITOR, mesmo com `perfil=ADMINISTRADOR`
  extra no JSON. Compatibilidade administrativa da biblioteca padrão permanece;
- testes existentes de SQLi, XSS no cadastro, limitação de login, uploads,
  autorização e isolamento institucional continuam no gate;
- `npm audit --json`: zero vulnerabilidades informadas pelo registro na data
  da consulta. Abrange dependências npm, não JARs, imagem ou CDNs.

Limites antes de publicação:

1. executar o teste PostgreSQL no CI; sem `TEST_POSTGRES_URL`, ele é ignorado
   localmente. Docker não foi encontrado no PATH desta sessão;
2. SCA Maven e scan da imagem ainda não executados neste diagnóstico;
3. ensaio em navegador real, DAST, OAuth externo e ambiente HTTPS de produção
   não foram executados. MockMvc valida servidor/HTML, não execução em browser;
4. manter revisão de CSP Report-Only, observabilidade, enumeração de contas no
   cadastro, container e exposição do banco descritas nos riscos residuais;
5. consulta de descoberta carrega toda a coleção pública e ainda conta obras
   por instituição no serviço, mesmo sem exibir essa contagem na galeria.
   A paginação de 12 cards é local; rever custo antes de ampliar a rede.

`git fsck` retornou sucesso, com objetos dangling. Objetos não referenciados,
sem erro de leitura/hash, não demonstram corrupção e não devem ser apagados
como parte desta auditoria. Banco real, uploads reais e servidor não foram
alterados nem certificados pelos testes isolados.

## Autenticação, convites e privacidade

### Incidente de renderização da galeria — 06/11/2026

Na release 0.4.1, uma primeira visita sem sessão a `/portal/bibliotecas`
interrompeu o HTML antes do formulário POST de entrada. A resposta já anunciava
200; curl HTTP/1.1 retornou erro 18 (transferência truncada) e o navegador
apresentou `ERR_HTTP2_PROTOCOL_ERROR`. Não era evidência de corrupção do Git,
defeito do SVG ou necessariamente falha de configuração do proxy HTTP/2.

Reprodução em servidor servlet real confirmou
`IllegalStateException: Cannot create a session after the response has been committed`.
O token CSRF é diferido; seu primeiro uso no formulário, após o envio parcial
do template grande, tentava criar uma sessão tarde demais.
Referência: [carregamento diferido de CSRF no Spring Security](https://docs.spring.io/spring-security/reference/servlet/exploits/csrf.html).

Correção local: `PortalBibliotecasController.exibirGaleria` materializa o
`CsrfToken` antes de retornar a view. Manter o repositório de sessão, o token
mascarado e a validação de POST; não desativar CSRF, trocar cookies de segurança
ou aumentar buffers para esconder a falha.

Regressão: `PortalRenderingHttpTest`, com servidor em loopback/porta aleatória,
banco H2 isolado e cliente HTTP inicialmente sem cookies. Verifica HTML até
`</html>`, formulário, script final, rodapé e cookie de sessão. Um segundo teste
confirma POST sem token recusado e POST com token/cookie redirecionando ao
cadastro. MockMvc isoladamente não reproduziu o commit parcial da resposta.

A publicação foi autorizada como hotfix 0.4.2. Commit, integração e deploy são
acompanhados no workflow; só declarar correção em produção depois de testar
uma primeira requisição pública sem cookies e conferir o HTML completo.

Validação local do patch: a regressão HTTP falhou antes da correção com
transferência chunked interrompida e passou depois. `clean verify` contabilizou
311 testes, zero falhas/erros e um skip PostgreSQL. CSS e barreira Repository
também aprovados. Nenhuma política de autenticação/CSRF foi flexibilizada.

Conta é global; vínculo é institucional. Suspender vínculo não deve desativar a
identidade central. Produção exige `REMEMBER_ME_KEY` estável com pelo menos 32
caracteres e cookies Secure sob HTTPS; rotação invalida logins lembrados.

Atualização local de 08/11/2026: autenticação local/OAuth e cadastro não criam
vínculos automaticamente. `ROLE_PORTAL` identifica a sessão central, sem cargo
institucional. Cargos vêm do POST explícito de entrada. Voltar ao portal usa
POST com CSRF e preserva autenticação/Remember-Me; `/logout` continua invalidando
a sessão, agora com retorno ao portal. Não transformar o botão de retorno em logout.

Administração institucional não pode excluir a identidade global. A remoção do
vínculo apaga somente histórico local encerrado, após confirmação e checagem de
pendências; deve revalidar no DELETE, não confiar no resultado prévio do GET.
Notificações globais e evidências em que o usuário operou sobre outros usuários
não são removidas. Testar rollback, preservação de outra biblioteca, conta/avatar,
contas sem vínculo ausentes da listagem e recusas por autorização/CSRF.

Foto central: o retorno das operações de foto deixou de consultar o perfil
institucional, evitando uma gravação seguida de erro para contas sem vínculo.
`FotoPerfilResponse` não contém perfil, e-mail, senha ou subject OAuth. A identidade
alvo vem da sessão, nunca de um `usuarioId` enviado pelo formulário. Foram
mantidas as validações de tamanho, formato real, dimensão, recodificação PNG
512 × 512 e caminhos seguros do `FotoPerfilService`. Ao remover o upload,
a imagem Google volta a ser fallback quando disponível. Não remover a imagem
Google remota nem criar vínculo como efeito colateral da alteração de foto.

`FotoContaPortalHttpTest` usa H2 e uploads em `@TempDir`: conta sem vínculo,
normalização do arquivo, tentativa de indicar outra conta, recusa sem CSRF,
remoção e fallback Google. Testes locais não certificam produção, OAuth externo
ou a interação visual do cropper no dispositivo do usuário.

Diagnóstico local após a transferência do editor (08/11/2026): `clean verify`
contabilizou 315 testes Java, zero falhas/erros e um skip condicional PostgreSQL.
Passaram 104 testes JavaScript, os 13 bundles CSS, `git diff --check`, a barreira
Repository (705 arquivos) e `git fsck --full`. Não houve alteração de migrations
nem operação sobre o banco de produção. A evidência não indica regressão do
backend no escopo exercitado; PostgreSQL real e revisão visual seguem pendentes.

Convite privado futuro:

- token aleatório de uso único; persistir somente hash;
- biblioteca, e-mail normalizado, perfil, criador, expiração e revogação;
- autenticação e correspondência de e-mail antes do consumo;
- consumo transacional e auditável;
- respostas que não enumerem contas;
- revogação e reenvio controlados.

Sintaxe, DNS e libphonenumber melhoram qualidade, mas não comprovam posse de
e-mail ou telefone.

## Teste ofensivo controlado

DAST, Nikto, Gobuster ou payloads de injeção somente com:

- ambiente local/efêmero e autorização explícita;
- dados sintéticos e backup descartável;
- alvo e taxa limitados;
- nenhuma infraestrutura de terceiros;
- logs e critério de interrupção;
- achado convertido em teste de regressão.

Console do navegador permite JavaScript por definição e não demonstra XSS. XSS
exige entrada controlada atravessando a aplicação e executando em outro contexto
ou sessão.

## Incidente de corrupção de 25/10/2026

Fatos preservados:

- o repositório original tinha objetos/packfiles ilegíveis;
- arquivos comuns continham trechos de outras linguagens;
- clone remoto limpo passou em `git fsck`;
- checkpoints e cópia externa permitiram reconstrução;
- `.git` suspeito não foi sobreposto ao clone íntegro;
- causa raiz permaneceu inconclusiva.

Hipóteses: armazenamento/filesystem, escrita interrompida, operação em massa ou
comando Git destrutivo. Não escolher uma causa sem evidência.

Quase incidente posterior: uma regravação PowerShell alterou codificação de CSS.
Regra permanente: UTF-8 explícito e comparação de conteúdo; tamanho e contagem
de linhas não provam integridade.

## Recuperação segura

1. parar escritas e preservar originais;
2. calcular hashes e trabalhar em cópia;
3. validar Git, fonte, banco e uploads separadamente;
4. usar clone íntegro como fundação;
5. nunca copiar `.git` suspeito;
6. reaplicar somente conteúdo com procedência;
7. validar uploads pelo formato real;
8. aplicar migrations em banco isolado;
9. testar fluxos críticos;
10. gerar novo checkpoint após a recuperação.

Evitar `reset --hard`, `clean`, `gc`, `prune`, rebase e force-push como método de
reparo. Operação destrutiva exige alvo exato e recuperação comprovada.

## Backups

Código, banco e uploads são estados diferentes:

- Git remoto protege histórico versionado;
- imagem GHCR protege artefato de aplicação;
- dump protege dados relacionais;
- cópia de uploads protege arquivos enviados.

Aplicar regra 3-2-1 ao material crítico. Duas letras de unidade no mesmo disco
não são dois meios. Backup no mesmo volume não protege contra falha do volume.
