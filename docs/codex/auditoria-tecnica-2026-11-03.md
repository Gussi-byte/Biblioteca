# Auditoria técnica — Biblioteca Digital

**Data:** 03/11/2026
**Escopo:** estado Git, backup e restauração, build, testes, banco, segurança, concorrência, arquitetura, empacotamento e CI/CD.
**Regra de execução:** nenhuma alteração foi feita no código-fonte ou na branch auditada. Build e testes foram executados na restauração isolada do checkpoint.

## 1. Conclusão executiva

O repositório não apresenta evidência de corrupção. O histórico Git passou em `git fsck --full --strict`, os 675 arquivos do checkpoint passaram pela barreira de integridade, o conteúdo restaurado coincidiu por SHA-256 com a origem e a distinção entre índice, worktree e arquivos novos foi preservada.

A linha de base funcional é forte:

- 300 testes Java únicos passaram, incluindo o teste PostgreSQL executado separadamente;
- 86 testes JavaScript passaram;
- os 12 bundles CSS foram compilados e reproduzidos sem divergência;
- o JAR iniciou com PostgreSQL vazio, aplicou V1–V15 e respondeu HTTP 200;
- `npm audit` não encontrou vulnerabilidades nos quatro pacotes analisados;
- a cobertura JaCoCo é de 83,00% em linhas e 55,88% em branches.

Na fotografia inicial da auditoria, o incremento local ainda **não deveria ser publicado como versão final** antes de corrigir o achado A-01: uma requisição `GET` criava vínculo institucional e trocava o contexto do usuário. A-02 e A-03 também afetavam o novo fluxo de autenticação centralizada. As mitigações aplicadas depois dessa fotografia estão registradas na seção seguinte.

Não foi confirmada corrupção, SQL Injection, execução de arquivo enviado, segredo real versionado ou quebra de isolamento entre empréstimos/reservas de bibliotecas distintas. Isso não equivale a uma garantia absoluta de ausência de vulnerabilidades; as lacunas de SCA, análise estática contínua e testes concorrentes estão registradas abaixo.

### Mitigações aplicadas após a fotografia inicial

Em 03/11/2026, ainda na branch `feature/autenticacao-central-portal`, foram aplicadas e verificadas as seguintes correções:

- **A-01 corrigido:** o acesso efetivo à biblioteca passou para `POST /bibliotecas/{slug}/acessar`, protegido por CSRF. Os `GET` legados apenas validam e redirecionam, sem alterar a sessão institucional ou persistir vínculos.
- **A-02 corrigido:** credenciais sentinela permitem inicialização sem Google; login/cadastro locais ocultam a opção OAuth quando a integração está desativada. Um contexto Spring exclusivo comprova esse modo.
- **A-03 mitigado:** a conta é bloqueada com `PESSIMISTIC_WRITE` antes da consulta/criação do vínculo, serializando tentativas concorrentes para o mesmo usuário e preservando a unicidade do banco.
- **A-07 mitigado preventivamente:** os 14 uploads históricos permanecem por compatibilidade, mas foram congelados em manifesto SHA-256. A barreira rejeita novos caminhos em `static/uploads` e alterações silenciosas dos legados; a migração definitiva ao volume externo continua pendente.
- **A-08 corrigido:** o teste PostgreSQL exige V1–V15 e verifica `visibilidade`, `descricao`, `localizacao`, `cidade` e `pais` em `bibliotecas`.
- **Logs de produção endurecidos:** `debug=false` foi definido na configuração e explicitamente no contêiner do deploy, evitando colisão com a variável genérica `DEBUG` do host.

Validação posterior: 301 testes Java foram exercitados sem falhas (incluindo OAuth desativado e PostgreSQL temporário V1–V15), 86 testes JavaScript passaram, os 12 bundles Lightning CSS ficaram sincronizados e a barreira aprovou 678 arquivos.

## 2. Checkpoint e recuperação

### 2.1 Estado preservado

| Item | Valor |
|---|---|
| Repositório | `C:\Pasta_programador\Biblioteca` |
| Branch | `feature/autenticacao-central-portal` |
| HEAD | `ddd3c00fa2e4f41e514f9a82780237afe9f425ab` |
| Upstream | `origin/feature/autenticacao-central-portal` |
| Alterações no índice | 0 |
| Alterações rastreadas fora do índice | 18 |
| Arquivos novos relevantes | 9 |
| Arquivos incluídos no checkpoint | 675 |

A branch e o upstream estavam sincronizados. `origin/develop` e `origin/main` são ancestrais da branch atual. A branch local `main` está 21 commits atrás de `origin/main`; isso é apenas uma referência local desatualizada, não corrupção.

### 2.2 Local do backup

`C:\Pasta_programador\_backups_auditoria\Biblioteca\auditoria-20261103-084628-feature-autenticacao-central-portal-ddd3c00`

Conteúdo principal:

- `repository.bundle`: histórico Git completo disponível (`--all`);
- `worktree.tar.gz`: 675 arquivos rastreados e novos relevantes;
- `staged.patch`: vazio, coerente com o índice limpo;
- `unstaged.patch`: alterações rastreadas fora do índice;
- manifestos separados de staged, unstaged e untracked;
- `worktree-sha256.txt` e `CHECKSUMS.sha256`;
- `CHECKPOINT.md` e `restore-verification.txt`.

Foram excluídos deliberadamente segredos e dados/runtime: `Auth.env`, `.env*` não exemplares, `uploads` externo, backups anteriores, `target`, `node_modules`, bundles CSS gerados e `.vscode`.

**Importante:** este é o backup primário do projeto. Banco PostgreSQL e uploads persistentes reais não fazem parte dele e exigem backups operacionais próprios.

### 2.3 Validação da restauração

- bundle Git: válido, com 16 referências verificadas;
- checksum dos 14 artefatos de backup: 14 válidos, 0 falhas;
- conteúdo restaurado: 0 diferenças em SHA-256;
- estado Git restaurado: 0 diferenças entre staged, unstaged e untracked;
- worktree original: permaneceu inalterada.

### 2.4 Recuperação

```powershell
git clone repository.bundle Biblioteca-restaurada
tar -xzf worktree.tar.gz -C Biblioteca-restaurada
Set-Location Biblioteca-restaurada
git status --porcelain=v2 --branch
```

Depois, comparar o resultado com `status-porcelain-v2.txt` e os arquivos com `worktree-sha256.txt`. O índice do checkpoint é limpo; as 18 modificações pertencem à worktree e os nove arquivos continuam não rastreados.

## 3. Mapa técnico verificado

- Backend: Java 26, Spring Boot 4.1.2, Spring MVC, Security, Data JPA, Validation, OAuth2 Client e Actuator.
- Banco: PostgreSQL; Flyway com migrations comuns e específicas por fornecedor; `ddl-auto=validate`.
- Frontend: Thymeleaf, JavaScript ES Modules e CSS modular compilado com Lightning CSS 1.33.
- Persistência de imagens: diretório externo configurável em `UPLOAD_DIR`; fallback atual para recursos de classpath.
- Integrações: Google OAuth2 e Open Library, esta última com timeouts, limitação de frequência e validação de identificadores.
- Build: Maven Wrapper + npm; Docker multi-stage com Node 24 e Temurin 26.
- CI/CD: GitHub Actions, PostgreSQL 16 no job de testes, imagem no GHCR, deploy Docker via SSH, backup anterior a migrations e retenção de 30 dias.
- Módulos de negócio: `acervo`, `biblioteca`, `catalogo`, `emprestimo`, `integracao`, `notificacao`, `preferencia`, `reserva` e `usuario`, além de `compartilhado` e `configuracao`.

As convenções de pacotes, `package-info.java`, direção entre camadas internas, recursos frontend e bundles são protegidas por testes arquiteturais. Os módulos são pacotes lógicos dentro de um único artefato; não são módulos Java ou serviços implantáveis independentes.

## 4. Linha de base executada

| Verificação | Resultado |
|---|---|
| `git fsck --full --strict` | aprovado, sem saída de corrupção |
| `git diff --check` | aprovado |
| barreira `verificar-integridade.ps1 -Mode Repository` | aprovado, 675 arquivos |
| `npm ci` | aprovado, 4 pacotes, 0 vulnerabilidades reportadas |
| `npm run build:css` | aprovado, 12 bundles |
| `npm run check:css` | aprovado, 12 bundles reproduzíveis |
| `npm run test:js` | 86/86 aprovados |
| Maven `clean verify` | 300 testes, 0 falhas, 0 erros; teste PostgreSQL inicialmente ignorado por falta de variável |
| Teste PostgreSQL isolado | 1/1 aprovado posteriormente, 0 ignorados |
| JAR | `library-demo-0.3.1.jar`, 75,32 MiB |
| Inicialização isolada | HTTP 200; 25 tabelas; migrations V1–V15 aplicadas |
| Limpeza dos testes | processos encerrados e bancos temporários removidos |

O teste de artefato usou banco e diretório de uploads temporários. Uma primeira execução sem credenciais Google falhou e originou o achado A-02. A segunda, com valores fictícios, iniciou em 15,193 segundos e ficou pronta para tráfego.

### Cobertura

| Métrica | Cobertura |
|---|---:|
| Linhas | 83,00% |
| Instruções | 82,04% |
| Métodos | 82,17% |
| Branches | 55,88% |
| Complexidade | 57,12% |

Branches e decisões de erro/concorrência são o principal espaço para ampliar testes. O número de linhas, isoladamente, não foi usado como prova de defeito.

## 5. Achados priorizados

### A-01 — `GET` autenticado cria vínculo e muda contexto

- **Severidade:** alta para o incremento atual; bloqueia a publicação da autenticação central.
- **Evidência:** confirmada por inspeção e pelo teste existente.
- **Arquivos:** `PortalBibliotecasController.java:47-64`, `ConfiguracaoSeguranca.java:125-147` e `ApplicationContextTest.java:471-512`.
- **Cenário:** um usuário autenticado navega para `/bibliotecas/{slug}/login`. O endpoint público `GET` seleciona a biblioteca na sessão, cria o vínculo ausente e recalcula a autoridade como `LEITOR`.
- **Impacto:** uma navegação, inclusive iniciada por link externo, pode associar a conta e trocar seu contexto sem confirmação nem proteção CSRF. Não foi observada elevação para administrador, mas há mutação persistente e mudança de escopo por método considerado seguro/cacheável.
- **Menor correção:** manter `GET` somente para consulta/tela de confirmação e mover seleção persistente/criação do vínculo para `POST` autenticado com CSRF. Para anônimos, redirecionar ao cadastro sem gravar estado persistente.
- **Aceite:** `GET` não altera sessão institucional nem tabela `usuario_biblioteca`; `POST` sem CSRF recebe 403; `POST` válido cria no máximo um vínculo e redireciona ao contexto escolhido.

### A-02 — aplicação não inicia sem credenciais Google, apesar de OAuth declarado opcional

- **Severidade:** média; bloqueia instalação limpa/recuperação sem Google, mas não o deploy oficial atual.
- **Evidência:** reproduzida no JAR.
- **Arquivos:** `application.properties:71-73` define valores vazios; `ConfiguracaoSeguranca.java:77-95` tenta substituir vazios por valores fictícios apenas dentro de um bean criado tarde demais; `Guia_Dev.md:60-61` apresenta variáveis vazias no exemplo.
- **Cenário:** banco válido e nenhuma variável `GOOGLE_CLIENT_ID/SECRET`.
- **Resultado:** Spring encerra com `Client id of registration 'google' must not be empty` antes de criar o bean personalizado.
- **Menor correção:** tornar a configuração OAuth condicional ou fornecer defaults não vazios nas próprias propriedades; ocultar/desabilitar o botão Google quando a integração estiver inativa.
- **Aceite:** o JAR sobe e responde 200 sem variáveis Google; login local continua funcional; OAuth só é oferecido quando configurado.

### A-03 — corrida na criação do primeiro vínculo institucional

- **Severidade:** média; tratar antes de liberar acesso central sob carga.
- **Evidência:** identificada por inspeção; ainda não reproduzida em teste paralelo.
- **Arquivos:** `ServicoVinculoBiblioteca.java:31-41` faz `find` seguido de `save`; `V2__cria_bibliotecas_e_vinculos.sql:28-42` impõe unicidade `(usuario_id, biblioteca_id)`; `ServicoDetalhesUsuario.java:46` também chama a criação durante autenticação.
- **Cenário:** duas primeiras requisições simultâneas para a mesma conta e biblioteca leem ausência antes de qualquer commit.
- **Impacto provável:** uma transação vence e a outra recebe violação de unicidade/erro 500, embora o estado final contenha um vínculo válido.
- **Menor correção:** operação idempotente no banco (`INSERT ... ON CONFLICT`) ou tratamento transacional explícito que, após conflito, recarregue o vínculo sem deixar a transação marcada para rollback.
- **Aceite:** 20 acessos paralelos retornam sucesso coerente e a consulta confirma exatamente uma linha.

### A-04 — contexto institucional ausente cai silenciosamente na biblioteca padrão

- **Severidade:** média na evolução multibiblioteca.
- **Evidência:** inspeção.
- **Arquivo:** `ServicoBibliotecaAtual.java:27-33`.
- **Cenário:** conta central autenticada acessa caso de uso institucional sem slug selecionado na sessão.
- **Impacto:** operações podem ocorrer na Biblioteca Municipal por compatibilidade, em vez de exigir escolha explícita. Isso aumenta o risco de gravação no acervo errado conforme o portal passa a ser a identidade principal.
- **Menor correção:** manter fallback apenas em fluxos legados explicitamente identificados; para endpoints institucionais autenticados, exigir contexto e redirecionar/retornar conflito quando ausente.
- **Aceite:** requisição institucional sem contexto não consulta nem grava a biblioteca padrão; após escolha explícita, todas as consultas incluem o ID correto.

### A-05 — CSP apenas relata e não bloqueia

- **Severidade:** média como defesa em profundidade.
- **Evidência:** confirmada por código e teste.
- **Arquivo:** `ConfiguracaoSeguranca.java:119-121`; teste confirma apenas `Content-Security-Policy-Report-Only` em `ApplicationContextTest.java:162-179`.
- **Impacto:** se uma falha de escape XSS escapar das validações existentes, o navegador não aplicará a política. A auditoria não reproduziu XSS armazenado/refletido nos fluxos testados; há testes de escape e os principais templates dinâmicos usam `escaparHtml`.
- **Menor correção:** coletar violações reais, eliminar dependências incompatíveis e promover a política para enforcement; manter uma política report-only mais restrita durante transição se necessário.
- **Aceite:** cabeçalho `Content-Security-Policy` presente, aplicação funcional e zero violações esperadas nos fluxos principais.

### A-06 — monitoramento de dependências, código e segredos está desabilitado no GitHub

- **Severidade:** média de processo; não prova vulnerabilidade atual.
- **Evidência:** consulta somente leitura à API GitHub em 03/11/2026.
- **Resultado:** Dependabot alerts desabilitado; Code Scanning não habilitado; Secret Scanning desabilitado/indisponível. Não há workflow equivalente no repositório.
- **Impacto:** CVEs, padrões perigosos e novos segredos podem permanecer sem alerta. `npm audit` cobriu apenas o pequeno conjunto npm; não há SCA/SBOM Maven verificado nesta auditoria.
- **Menor correção:** habilitar recursos disponíveis no plano ou adicionar alternativas no CI: atualização automatizada, OWASP Dependency-Check/OSV-Scanner, CodeQL/Semgrep e scanner de segredos. Gerar SBOM do JAR/imagem.
- **Aceite:** pipeline falha conforme política de severidade, publica SBOM e apresenta execução periódica documentada.

### A-07 — uploads históricos estão versionados e entram no JAR

- **Severidade:** média de empacotamento e governança de dados.
- **Evidência:** confirmada no Git e no JAR.
- **Arquivos:** 14 itens em `src/main/resources/static/uploads`; 2,24 MiB. `ConfiguracaoWeb.java:20-28` serve o diretório externo e depois o fallback de classpath.
- **Observação:** não foram encontradas referências diretas aos nomes desses 14 arquivos no código. Podem existir referências históricas no banco, portanto remoção imediata seria arriscada.
- **Impacto:** dados de runtime e nomes timestampados tornam-se imutáveis em todas as releases, aumentam o artefato e podem preservar conteúdo que deveria obedecer a política de retenção. A barreira atual só proíbe `uploads/` na raiz (`verificar-integridade.ps1:62-74`) e não detecta esse caminho.
- **Menor correção:** inventariar URLs realmente referenciadas no banco; mover somente ativos seed necessários para diretório de assets com nomes estáveis; migrar o restante ao volume externo e proibir novos arquivos em `static/uploads`.
- **Aceite:** teste de empacotamento rejeita runtime uploads; aplicação restaurada resolve todas as imagens necessárias pelo armazenamento externo ou assets seed explícitos.

### A-08 — teste PostgreSQL não acompanha V14 e V15

- **Severidade:** média de cobertura de migração.
- **Evidência:** confirmada.
- **Arquivo:** `FlywayPostgresIntegrationTest.java:55-125` conta explicitamente apenas V1–V13 e espera 13.
- **Impacto:** o teste passa mesmo sem validar efeitos específicos de V14/V15. Nesta auditoria o arranque real confirmou que as 15 migrations foram aplicadas, e `ResourceIntegrityTest` sincroniza `EXPECTED_FLYWAY_VERSION`, reduzindo o risco imediato.
- **Menor correção:** derivar a última versão ou declarar 15 em um único contrato compartilhado; verificar as colunas/dados introduzidos por V14/V15 no PostgreSQL.
- **Aceite:** remover V14 ou V15 da execução faz o teste falhar; banco vazio e upgrade legado continuam cobertos.

### A-09 — rollback de aplicação não restaura banco migrado e o dump não é testado

- **Severidade:** média; alta antes de qualquer migration destrutiva.
- **Evidência:** inspeção do workflow.
- **Arquivo:** `.github/workflows/deploy.yml:255-276` apenas confirma dump não vazio; `310-325` reinicia a imagem anterior sem reverter o banco.
- **Impacto:** uma imagem anterior pode ser incompatível com schema já migrado. O dump local do servidor existe, mas o workflow não calcula checksum, não executa `pg_restore --list` e não comprova restauração. A retenção remove arquivos com mais de 30 dias no mesmo servidor.
- **Menor correção:** validar cada dump, registrar checksum e testar restauração periódica em banco isolado; classificar migrations quanto à compatibilidade regressiva e impedir rollback automático de imagem quando o schema não for compatível.
- **Aceite:** exercício automatizado restaura o último dump, valida schema/dados essenciais e documenta RPO/RTO; falha pós-migration segue playbook determinístico.

### A-10 — ciclos entre módulos lógicos não são detectados

- **Severidade:** média de manutenibilidade; não bloqueia release.
- **Evidência:** inspeção das importações de produção.
- **Exemplos:** `biblioteca -> usuario` e `usuario -> biblioteca`; `emprestimo -> notificacao` e `notificacao -> emprestimo`; `acervo -> compartilhado` e `compartilhado -> acervo`; `usuario` também depende de empréstimo, reserva e notificação.
- **Impacto:** os testes atuais protegem camadas dentro de módulos, nomes e pacotes legados, mas não proíbem ciclos entre contextos. A maior parte dos módulos pertence a um mesmo componente fortemente conectado, o que limita mudanças e testes independentes.
- **Menor correção:** não reorganizar pastas em massa. Começar por contratos/ports nos pontos comprovadamente bidirecionais e adicionar teste arquitetural de ciclos com exceções temporárias documentadas.
- **Aceite:** grafo arquitetural e regra automatizada permitem somente dependências aprovadas; cada ciclo removido reduz a lista de exceções.

### A-11 — Maven Wrapper falha no Windows atual

- **Severidade:** baixa a média para produtividade local.
- **Evidência:** reproduzida com `mvnw.cmd --version`.
- **Arquivo:** `mvnw.cmd:82-95`; a expressão `(Get-Item $MAVEN_M2_PATH).Target[0]` tenta indexar `Target` nulo.
- **Impacto:** desenvolvedor recebe “Não é possível indexar em uma matriz nula / Cannot start maven from wrapper” e precisa conhecer o Maven armazenado no cache. Linux/CI não usa essa ramificação e não foi afetado.
- **Menor correção:** regenerar o wrapper em versão corrigida ou tornar a leitura de `Target` nula-segura; adicionar smoke test do wrapper no Windows.
- **Aceite:** `mvnw.cmd --version` e `mvnw.cmd test` funcionam em Windows PowerShell sem Maven global.

### A-12 — serviços concentrados e integração externa extensa

- **Severidade:** baixa; dívida planejável.
- **Evidência:** `GestaoUsuarioService` tem 549 linhas e reúne listagem, histórico, alteração de perfil, suspensão, mensagem, exclusão e reversão; `OpenLibraryClient` tem 575 linhas e reúne HTTP, limitação de frequência, parsing, normalização e mapeamento.
- **Impacto:** maior custo de revisão e testes, sem defeito funcional confirmado. Ambos possuem cobertura e nomes razoáveis.
- **Menor correção:** extrair apenas responsabilidades estáveis: política/exclusão/histórico na gestão; transporte, mapper e parser na Open Library. Evitar abstrações genéricas sem segundo caso real.
- **Aceite:** classes menores com mesmos contratos e testes; nenhuma nova dependência circular.

## 6. Segurança: controles que funcionam

- CSRF permanece habilitado e testes exigem token nas mutações principais.
- Fixação de sessão troca o ID após login; URL rewriting de sessão está desabilitado.
- cookies de sessão são HttpOnly e SameSite=Lax; deploy oficial força cookies seguros.
- remember-me usa tokens persistentes, cookie HttpOnly e chave obrigatória de 32+ caracteres no deploy.
- rate limiting/bloqueio de login local existe e possui limite de memória.
- autorização de gestão é validada no servidor por vínculo institucional e papel.
- empréstimos, reservas e acervo usam consultas por `bibliotecaId`; operações críticas usam transações e locks pessimistas.
- uploads validam tamanho, dimensões, conteúdo real da imagem, nomes aleatórios e caminho normalizado antes da gravação.
- consultas Spring Data usam parâmetros; não foi encontrada concatenação SQL controlada pelo usuário.
- IDs e capas da Open Library são validados, as URLs-base vêm da configuração e há timeouts/rate limit.
- cabeçalhos X-Frame-Options, nosniff, referrer policy, permissions policy e HSTS em HTTPS possuem testes.
- ações do GitHub estão fixadas por SHA.

## 7. Arquitetura, Clean Code e princípios

### Preservar

- organização por contexto de negócio e subcamadas `dominio`, `aplicacao`, `persistencia` e `web`;
- DTOs com papel explícito Request/Response;
- ES Modules e componentes frontend separados;
- CSS com entradas declaradas e bundles reproduzíveis;
- `ddl-auto=validate` e Flyway como fonte do schema;
- locks e filtros por biblioteca nos fluxos de circulação;
- testes de arquitetura e integridade como barreira de regressão.

### Melhorar com evidência

- **KISS:** substituir o `GET` mutável por confirmação + `POST`, em vez de esconder efeitos colaterais no redirecionamento.
- **DRY:** centralizar a versão Flyway esperada; hoje o workflow, o teste PostgreSQL e os recursos têm fontes diferentes.
- **SOLID/coesão:** dividir `GestaoUsuarioService` e `OpenLibraryClient` por responsabilidades reais, mantendo fachadas existentes.
- **YAGNI:** não há evidência suficiente para converter o monólito em microserviços ou criar sete camadas rígidas; isso não é recomendado.
- **KEEP:** nenhuma definição própria da sigla foi encontrada em README, docs ou código. Portanto, não foi atribuída uma interpretação inventada. Simplicidade e facilidade de manutenção foram avaliadas separadamente.

## 8. CI/CD e operação

Pontos positivos:

- testes Java, JavaScript, CSS e integridade executam antes do build da imagem;
- PostgreSQL real é fornecido no CI;
- a imagem só é criada após o job de testes;
- deploy valida chave remember-me, faz backup antes de migration e confirma V1–V15 no banco remoto;
- falha de inicialização tenta restaurar a imagem anterior;
- secrets são injetados pelo GitHub, não pelo repositório.

Lacunas:

- workflow dispara em `push` para `main/develop` e PR para `develop`; a branch de feature sem PR não possui execução remota;
- proteção de branch/rulesets não pôde ser habilitada/verificada no repositório privado pelo plano atual da conta;
- o deploy considera o log “Started AplicacaoBiblioteca”, mas não faz uma requisição HTTP funcional autenticada ou pública;
- backup de migration permanece no mesmo servidor e não tem restore drill automatizado;
- scanners de dependência, código e segredos estão ausentes/desabilitados.

## 9. Ordem de correção

1. **A-01:** tornar a entrada/vinculação uma mutação `POST` com CSRF.
2. **A-03:** tornar criação do vínculo idempotente sob concorrência.
3. **A-02:** permitir inicialização sem Google e alinhar documentação/UI.
4. **A-04:** exigir seleção explícita de biblioteca nos fluxos institucionais centrais.
5. Atualizar testes de portal, concorrência e PostgreSQL (A-08).
6. Ativar CSP de bloqueio gradualmente (A-05) e scanners (A-06).
7. Auditar/migrar uploads empacotados (A-07).
8. Endurecer backup/rollback e health check do deploy (A-09).
9. Corrigir wrapper Windows (A-11).
10. Reduzir ciclos e concentração somente em refatorações isoladas (A-10/A-12).

## 10. Decisão de publicação

### Bloqueadores do incremento central

- A-01 é bloqueador obrigatório.
- A-03 e A-02 devem entrar no mesmo ciclo para que o novo fluxo seja confiável em simultaneidade e em recuperação/instalação limpa.
- A-04 deve ser resolvido antes de considerar concluída a identidade central multibiblioteca.

### Podem ser planejados depois

- CSP enforcement, scanners GitHub/SCA, empacotamento de uploads, arquitetura cíclica, wrapper Windows e decomposição de classes.
- A-09 pode ficar para o próximo ciclo apenas enquanto migrations forem retrocompatíveis; torna-se bloqueador antes de migration destrutiva.

## 11. Limitações da auditoria

- não foram usados dados reais nem o banco de produção;
- o backup primário não contém banco/volume de uploads de produção;
- não houve pentest externo com scanner DAST contra servidor público;
- ausência de alertas de dependência não pôde ser confirmada porque os scanners GitHub estão desabilitados;
- não houve teste de carga prolongado; o risco A-03 foi deduzido da sequência transacional e da constraint;
- build local usou Java 27 por indisponibilidade do JDK 26; o projeto e CI declaram Java 26;
- a variável genérica de ambiente `DEBUG=release` deste terminal ativou logs DEBUG do Spring durante os testes. Recomenda-se fixar `debug=false`/níveis no perfil de produção para evitar colisões com variáveis de outras ferramentas.

## 12. Estado ao encerrar a auditoria inicial

A branch de trabalho continuou com o mesmo HEAD, zero alterações staged, 18 alterações unstaged e nove arquivos untracked. Nenhum arquivo de relatório ou checkpoint foi adicionado ao repositório. Os bancos PostgreSQL temporários foram removidos e os processos Java encerrados. O diretório temporário de auditoria pode ser descartado depois que este relatório for aceito; o backup primário deve ser preservado.

## 13. Continuação: limpeza verificável de código morto

Em 03/11/2026, a auditoria foi retomada na mesma branch e sem preparar commit. Foram aplicadas somente remoções comprovadas por busca de referências e testes:

- removida a busca antiga do portal: os atributos `data-library-search`, `data-library-search-form`, `data-visible-count` e `data-filter-empty` já não existiam no HTML;
- preservados o carrossel e o comportamento `Expandir/Recolher` dos cartões;
- removidas as regras sem consumidor `.portal-button--secondary` e `.portal-search__hint`;
- removidos 286 trechos/linhas de CSS legado das famílias `brand-live-preview`, `preferences-logo-*` e `preferences-text-button`, substituídas na interface atual por componentes `branding-*`;
- removidos metadados XML vazios do `pom.xml`, sem alteração de coordenadas, plugins ou dependências;
- removido o SVG antigo `portal-hero-waves.svg`, sem referências;
- removidos os assets rastreados e sem uso `libraria.png`, `logo.png` e `logo_digital.png`. Os nomes das duas logos aparecem apenas em testes de compatibilidade que confirmam sua substituição por `logo_generica.png`.

Efeito mensurável:

- aproximadamente 2,47 MB de assets órfãos retirados do código-fonte;
- bundle `sidebar.min.css` reduzido de 50.717 para 44.322 bytes, uma redução de aproximadamente 12,6%;
- nenhuma dependência Maven ou npm foi removida sem confirmação operacional.

Validações após a limpeza:

- JavaScript: 84 testes aprovados, zero falhas; a redução de 86 para 84 corresponde aos dois testes exclusivos da busca removida;
- CSS: 12 entradas compiladas e 12 bundles verificados pelo Lightning CSS;
- testes focados: 36 aprovados, incluindo arquitetura frontend, integridade de recursos, migration V6 e identidade visual;
- suíte Java completa: 301 testes executados, zero falhas, zero erros e um skip condicional do PostgreSQL;
- PostgreSQL real: o teste condicional já havia sido aprovado separadamente contra banco temporário durante a auditoria inicial;
- barreira de integridade em modo `Repository`: 679 arquivos aprovados, incluindo `git fsck`;
- `git diff --check`: aprovado.

Itens mantidos por cautela:

- `spring-boot-starter-actuator`: não há consumidor interno comprovado, mas um monitor externo pode depender de `/actuator/health`;
- `spring-boot-devtools`: conveniência local observável nos logs; não deve ser removido sem decisão sobre hot reload;
- duplicatas em uploads e capas: nomes distintos podem estar referenciados pelo banco e exigem migração, não exclusão direta;
- `backups/`: contém checkpoint completo, não simples logs; a retenção deve ser decidida antes de qualquer remoção.

Ao final desta continuação, a worktree possuía 36 caminhos rastreados modificados/removidos e 13 caminhos novos, todos ainda sem staging. Esses totais abrangem o portal, as mitigações de segurança e os relatórios anteriores, não apenas a limpeza descrita nesta seção.
