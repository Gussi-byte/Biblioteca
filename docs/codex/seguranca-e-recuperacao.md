# Segurança e recuperação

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

1. CSP permanece `Report-Only` e permite estilo inline;
2. rate limit é em memória, reinicia e não coordena múltiplas instâncias;
3. logs não possuem centralização, retenção, métricas e alertas completos;
4. container runtime ainda não declara usuário não-root, filesystem read-only,
   capabilities ou limites de recurso;
5. porta PostgreSQL é publicada no host e depende de firewall/rede do servidor;
6. SCA Maven, Dependabot, SBOM, attestation e scan de imagem não estão no CI;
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
