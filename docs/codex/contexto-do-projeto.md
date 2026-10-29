# Contexto atual do projeto

> Checkpoint técnico de 29 de outubro de 2026. Este documento orienta retomadas
> do Codex e deve registrar somente fatos confirmados. Branch, worktree, remoto,
> banco e infraestrutura são voláteis e precisam ser consultados novamente antes
> de qualquer operação.

## Leitura rápida

- Projeto: Biblioteca Digital whitelabel e multibiblioteca.
- Versão Maven em preparação: `0.3.0`.
- Schema do incremento em homologação: Flyway V1–V15.
- Branch ativa: `feature/multibiblioteca`.
- Checkpoint atual: `a4c7c0c4f792657834270204ad67cfaee0d55bec`.
- Commit: merge do PR #36, `feat: estabelece baseline de seguranca`.
- A branch local acompanha `origin/feature/multibiblioteca` e a worktree estava
  limpa no encerramento deste checkpoint.
- O lote foi integrado somente em `feature/multibiblioteca`; não houve promoção
  para `develop` ou `main`, release nem deploy.
- A worktree contém um protótipo funcional ainda não commitado do portal global,
  com V14–V15, visibilidade segura por padrão, listagem pública, ficha expansível
  e atalhos validados para login/cadastro da Biblioteca Municipal.
- A preparação da release `0.3.0` atualizou Maven, changelog, User-Agent,
  expectativa do Flyway e tag versionada da imagem. Ainda não houve commit,
  push, PR, tag nem deploy desse lote.
- Os secrets exigidos pelo workflow, incluindo `REMEMBER_ME_KEY`, foram
  confirmados no repositório em 29 de outubro de 2026, sem leitura de valores.

## Estado Git confirmado

- O commit temático de segurança é
  `f13ad7a7dee6259062ceb8f74982b030946f6e09`.
- O PR #36 foi integrado em `feature/multibiblioteca` pelo merge
  `a4c7c0c4f792657834270204ad67cfaee0d55bec`.
- A presença de `f13ad7a` no histórico remoto de destino foi comprovada com
  `git merge-base --is-ancestor` antes da limpeza.
- `security/baseline-hardening` foi excluída localmente e no remoto somente após
  essa comprovação.
- `feature/multibiblioteca` local recebeu fast-forward até o mesmo SHA remoto.
- Antes de editar, sempre executar `git status --short --branch` e confirmar que
  não surgiram mudanças do usuário.

## Evidências do checkpoint integrado

O lote de autenticação e segurança foi integrado somente depois das seguintes
verificações:

- barreira de integridade do repositório: 605 arquivos aprovados;
- barreira staged: 37 arquivos aprovados;
- `git diff --check`: aprovado;
- Maven `verify`: 277 testes, 0 falhas, 0 erros e 1 ignorado;
- o teste ignorado foi `FlywayPostgresIntegrationTest`, condicionado a um
  PostgreSQL externo por `TEST_POSTGRES_URL`;
- JavaScript: 71 testes aprovados;
- Lightning CSS: 9 bundles reproduzidos e aprovados;
- suíte dirigida de segurança, arquitetura e contexto Spring aprovada;
- JaCoCo: 82,68% de linhas, 81,91% de instruções e 55,89% de branches;
- varredura local não encontrou segredo real no conteúdo integrado.

Esses resultados comprovam o checkpoint, mas não dispensam nova validação após
qualquer mudança.

## Situação do Verifly

A inspeção anterior do SHA `0e25c1b` não chegou ao pipeline do projeto. O Verifly registrou
`infrastructure-error` com `failureKind: configuration` porque projeto e destino
de backup estão no mesmo volume `C:`. O próprio repositório do Verifly também
possui uma alteração local preexistente em `AGENTS.md`.

Consequências:

- a falha não representa reprovação do código da Biblioteca;
- o checkpoint integrado `a4c7c0c` ainda não possui aprovação formal do Verifly;
- nenhum backup foi criado;
- o servidor local iniciado durante a tentativa foi encerrado;
- não alterar silenciosamente a política de volume nem o arquivo do usuário no
  Verifly. O modo de inspeção sem backup deve ser corrigido naquele projeto em
  tarefa própria.

## Arquitetura que deve ser preservada

### Backend e dados

- Spring Boot, Spring Security, Spring Data JPA, Thymeleaf e Flyway.
- PostgreSQL é o banco de produção; H2 apoia testes isolados.
- Migrations aplicadas são imutáveis. Toda evolução usa uma nova versão Flyway.
- Migrations comuns usam `db/migration`; divergências reais de dialeto usam
  `db/migration-{vendor}`. A V15 PostgreSQL preserva o checksum aplicado
  `-1716825469`, enquanto testes H2 carregam uma variante sintaticamente
  equivalente em `src/test/resources/db/migration-h2`.
- Consultas devem permanecer parametrizadas por JPA ou APIs JDBC equivalentes.
- Usuário é identidade global; papel, estado e acesso institucional pertencem a
  `VinculoUsuarioBiblioteca`.
- Acervo, empréstimos, reservas, preferências e gestão administrativa precisam
  respeitar a biblioteca ativa em todas as consultas e mutações.

### Frontend e estilos

- Lightning CSS é a ferramenta oficial de bundling, minificação e
  compatibilidade.
- BEM orienta novos componentes sem exigir renomeação imediata do legado.
- SMACSS separa base, layout, módulos, estados e identidade institucional.
- ITCSS orienta a ordem da cascata sem impor camadas sem benefício concreto.
- CSS Modules permanece desabilitado.
- Bundles são gerados e ignorados pelo Git; arquivos gerados não devem ser
  editados manualmente.
- `theme.css` permanece depois dos bundles para aplicar tokens whitelabel.
- Alteração visual exige build reproduzível, testes arquiteturais e validação
  visual proporcional ao risco.

### Compatibilidade de domínio

- O modelo novo usa
  `ObraBibliografica -> Edicao -> RegistroAcervo -> Exemplar`.
- `Obra`, `ObraService` e `SincronizadorAcervoLegado` ainda atendem consumidores
  não migrados e não podem ser removidos prematuramente.
- A biblioteca ativa ainda depende de `BIBLIOTECA_SLUG_PADRAO`; não ativar uma
  segunda instituição real até existir resolução institucional por requisição,
  sessão ou domínio e autoridades coerentes com esse contexto.

## Autenticação consolidada no checkpoint

- Spring Security continua responsável por autenticação, autorização e CSRF.
- Senhas locais usam BCrypt.
- Google OIDC exige e-mail verificado e identifica a conta pelo `sub` do Google.
- `Lembrar-me` usa tokens persistentes armazenados pela tabela Flyway V13
  `persistent_logins`.
- O cookie `BIBLIOTECA_LEMBRAR` é `HttpOnly`, dura 14 dias por padrão e possui
  limite de 30 dias.
- Produção exige `REMEMBER_ME_KEY` estável e cookie `Secure`; rotação da chave
  invalida logins persistentes existentes.
- Sem chave configurada no desenvolvimento, uma chave temporária é criada e os
  logins lembrados expiram após reinício.
- Tokens expirados são removidos por tarefa diária.
- Telefones brasileiros são validados por libphonenumber e persistidos em E.164.
- Validação de sintaxe de e-mail não comprova posse. Confirmação de e-mail e
  convites institucionais continuam planejados, não implementados.

## Baseline de segurança observada

A revisão estática anterior não confirmou exploração crítica ativa, SQL
Injection, XSS explorável, SSRF ou path traversal. Isso não equivale a prova de
ausência. Foram confirmadas lacunas de defesa, detecção e configuração.

### Proteções já existentes

- CSRF do Spring Security permanece habilitado.
- Chamadas mutáveis do frontend enviam o token CSRF.
- APIs de persistência observadas usam parâmetros, sem concatenação direta de
  entrada do usuário em SQL.
- Thymeleaf escapa texto por padrão; fluxos frontend principais usam
  `textContent`, criação de DOM ou escape explícito.
- Escopo institucional é aplicado nos principais fluxos de circulação, acervo
  e gestão de usuários.
- Avatar passa por limite, decodificação real, dimensões, recorte e
  recodificação PNG antes do armazenamento.
- Capas novas aceitam somente PNG/JPEG coerentes, são decodificadas, limitadas
  por dimensão e pixels e reencodadas antes do armazenamento.
- Login local possui limitação conservadora em memória por conta/origem e
  origem, com resposta `429`, expiração e testes de recuperação.
- Sucesso, falha e limitação do login geram eventos pseudonimizados e
  correlacionáveis, sem e-mail, IP, senha ou token em texto.
- Cookies de sessão possuem atributos explícitos; a política de headers inclui
  CSP em `Report-Only`, proteção de framing e `nosniff`.
- GitHub Actions dos workflows versionados estão fixadas por SHA completo.
- Open Library usa bases configuradas, timeouts e redirecionamento desabilitado;
  não aceita uma URL arbitrária fornecida pelo usuário.
- Actuator exige perfil administrativo.

### Lacunas prioritárias confirmadas

1. **Logs e alertas de segurança:** autenticação local possui eventos mínimos,
   mas faltam acesso negado, ações administrativas, armazenamento central,
   retenção, métricas e alertas.
2. **Abuso e força bruta:** o login está limitado em uma única instância;
   cadastro, upload e endpoints custosos ainda não possuem política equivalente,
   e múltiplas réplicas exigem estado distribuído.
3. **Cookies e headers:** a baseline está explícita e a CSP está em
   `Report-Only`; falta observar violações legítimas antes de promover o bloqueio
   e confirmar a configuração HTTPS do ambiente real.
4. **Upload de capas:** o fluxo PNG/JPEG novo foi mitigado; arquivos legados,
   retenção, consumo de armazenamento e publicação pública ainda exigem revisão
   operacional.
5. **Container e exposição:** imagem não declara usuário não-root; faltam limites
   de CPU, memória e PIDs, redução de capabilities, filesystem somente leitura e
   rotação explícita de logs. Publicação de portas pode alcançar todas as
   interfaces dependendo do host.
6. **Supply chain:** Actions estão fixadas por SHA, mas Dependabot/SBOM, SCA Java,
   attestations, atualização controlada dos SHAs e imagens por digest ainda não
   estão operacionais.
7. **Monitoramento:** faltam métricas e alertas para CPU, memória, reinícios,
   latência, erros, tentativas de login e espaço em disco.
8. **Exceções:** algumas respostas propagam `getMessage()` e precisam de contrato
   seguro, correlação e registro interno sem revelar detalhes técnicos.
9. **Dados em repouso:** criptografia do banco e dos dumps não está demonstrada;
   backups usam permissões restritas, mas não há evidência de criptografia.
10. **Dependências externas no navegador:** Google Fonts e Font Awesome/CDN
    exigem decisão entre auto-hospedagem, SRI e allowlist de CSP.

## Referencial de segurança

- OWASP Top 10:2025 classifica os riscos; não deve ser tratado como checklist
  completo.
- OWASP ASVS 5.0.0 fornece requisitos verificáveis. Ao citar um controle, usar
  identificador versionado no formato `v5.0.0-x.y.z`.
- A meta inicial é uma baseline compatível com ASVS nível 1, registrando de
  forma explícita o que ainda exige nível 2 ou decisão de infraestrutura.
- Referências oficiais:
  - <https://top10.owasp.org/2025/0x00_2025-Introduction/>
  - <https://asvs.owasp.org/>
  - <https://cheatsheetseries.owasp.org/cheatsheets/Logging_Cheat_Sheet.html>
  - <https://cheatsheetseries.owasp.org/cheatsheets/File_Upload_Cheat_Sheet.html>

## Princípios para esta branch

- Controles devem ser proporcionais ao risco e mensuráveis por teste ou
  evidência operacional.
- Segurança não pode depender somente do frontend.
- Não registrar senha, cookie, token, segredo OAuth, CSRF, conteúdo de mensagem,
  e-mail ou telefone completos.
- Não registrar corpo completo de requisição ou resposta por padrão.
- Identificadores em logs devem ser internos ou pseudonimizados.
- CSP começa em `Report-Only`; bloqueio só ocorre depois de observar e corrigir
  violações legítimas.
- Rate limiting começa conservador, responde `429` e não revela se uma conta
  existe.
- Validação de upload usa allowlist, conteúdo real, limites e recodificação;
  extensão e `Content-Type` do cliente nunca são prova isolada.
- Monitoramento não deve coletar conteúdo pessoal desnecessário.
- Mudança de segurança que degrada login, circulação ou acessibilidade deve ser
  revista antes de avançar.
- Nenhum scanner ofensivo aponta para produção sem autorização, escopo e janela
  formalmente definidos.

## Plano incremental de hardening

### Fase 0 — baseline e contratos

1. Inventariar endpoints, perfis, dados sensíveis, integrações e fronteiras de
   confiança.
2. Criar uma matriz enxuta de ameaças, controles atuais, evidências e lacunas.
3. Fixar testes de regressão para CSRF, autorização e isolamento institucional.
4. Definir formato de evento de segurança, correlação e política de retenção.

### Fase 1 — sessão, cookies e headers

1. Tornar explícitos `Secure`, `HttpOnly` e `SameSite` para cookies de sessão e
   Remember-Me conforme ambiente.
2. Confirmar proteção contra session fixation e invalidar sessão corretamente
   no logout.
3. Aplicar `nosniff`, política de referrer, política de permissões, proteção de
   framing e HSTS somente quando HTTPS for garantido.
4. Introduzir CSP em modo `Report-Only`, mapeando dependências e scripts atuais.
5. Cobrir headers e cookies por testes de integração.

### Fase 2 — auditoria e tratamento de erros

1. Registrar sucesso/falha de autenticação, logout, acesso negado, alterações
   administrativas, rejeições de upload e falhas inesperadas.
2. Adicionar correlation ID confiável por requisição.
3. Sanitizar campos para impedir log injection e limitar tamanho de mensagens.
4. Retornar erros públicos estáveis e manter detalhes somente no log interno.
5. Definir retenção, rotação, acesso e alertas mínimos.

### Fase 3 — resistência a abuso

1. Aplicar limites conservadores em login, cadastro, recuperação futura de
   conta, uploads e integrações custosas.
2. Para a instância única atual, preferir Bucket4j com armazenamento em memória;
   migrar para Redis somente quando houver múltiplas réplicas.
3. Testar sucesso normal, estouro, recuperação da janela e resposta `429`.

### Fase 4 — upload seguro

1. Unificar o pipeline de capas com o rigor já usado por avatares.
2. Limitar bytes, dimensões e total de pixels antes do processamento completo.
3. Decodificar a imagem real, remover metadados e recodificar em formato aceito.
4. Gerar nome UUID, MIME pelo servidor e armazenar fora do classpath.
5. Rejeitar inicialmente SVG, GIF e AVIF onde não houver necessidade comprovada.
6. Testar arquivos truncados, polyglots conhecidos, dimensões abusivas, MIME
   falso, extensão dupla e path traversal.

### Fase 5 — container, deploy e supply chain

1. Executar container como usuário não-root e reduzir capabilities.
2. Usar `no-new-privileges`, filesystem somente leitura e volumes graváveis
   estritamente necessários.
3. Definir limites de CPU, memória, PIDs e rotação de logs.
4. Não publicar PostgreSQL externamente; restringir aplicação ao proxy ou
   interface esperada.
5. Fixar GitHub Actions por commit SHA e imagens por digest quando viável.
6. Adicionar checksum do Maven Wrapper, SBOM CycloneDX, auditoria Maven/npm,
   Gitleaks, análise estática e scan de imagem.
7. Remover tolerâncias como `dependency:go-offline || true` quando mascararem
   falhas do pipeline.

### Fase 6 — observabilidade e resposta

1. Expor métricas autenticadas para JVM, CPU, memória, threads, GC, latência,
   `4xx`, `5xx`, `429`, falhas de login, acessos negados e armazenamento.
2. Alertar sobre consumo sustentado, reinícios, erro elevado, autenticação
   anômala, disco baixo e ausência inesperada de logs.
3. Documentar triagem, contenção, preservação de evidência e recuperação.

### Fase 7 — testes dinâmicos controlados

1. Criar ambiente descartável com banco, credenciais e uploads sintéticos.
2. Executar OWASP ZAP, Nikto, Gobuster e Nmap somente contra esse ambiente.
3. Limitar taxa, registrar escopo e preservar evidências reproduzíveis.
4. Converter toda vulnerabilidade confirmada em teste automatizado na Biblioteca
   e, quando aplicável, em incidente/check do Verifly.
5. Nunca usar Maltego, ZGrab ou varredura ampla como substituto de modelagem e
   autorização formal.

## Gates de aceitação

Cada incremento de segurança deve cumprir, conforme o escopo:

1. teste unitário ou de integração que falha sem o controle;
2. teste do caminho legítimo para evitar bloqueio de usuário real;
3. Maven `clean verify` e testes JavaScript;
4. bundles CSS reproduzíveis quando houver alteração de frontend;
5. `git diff --check` e barreira de integridade;
6. ausência de segredos e dados pessoais em diff, logs e artefatos;
7. revisão de desempenho quando o controle atua em toda requisição;
8. validação manual proporcional ao risco;
9. commit temático, worktree limpa e inspeção do SHA pelo Verifly quando sua
   configuração estiver apta.

## Fora do escopo imediato

- MFA obrigatória para todos os leitores.
- WAF agressivo antes de conhecer tráfego e falsos positivos.
- antivírus síncrono pesado em cada imagem sem infraestrutura dedicada;
- criptografia campo a campo sem desenho de chaves, consultas e recuperação;
- regras complexas de senha que reduzam usabilidade sem ganho demonstrado;
- CSP bloqueante antes do período `Report-Only`;
- testes ofensivos em produção;
- alteração simultânea do modelo multibiblioteca ou remoção do legado.

## Ponto exato de continuação

### Incremento urgente em homologação local

O portal neutro passou a responder em `/`, e a página institucional existente
foi preservada em `/inicio`. A listagem é alimentada pelo banco e inclui somente
bibliotecas `PUBLICA` e ativas. V14 publica a Biblioteca Municipal e deixa novas
instituições privadas por padrão. V15 acrescenta descrição, localização, cidade
e país. Os cards exibem uma ficha expansível e calculam a quantidade de registros
ativos do acervo, além de encaminhar para login ou cadastro por rotas validadas;
um slug privado, inativo ou inexistente recebe 404.

O parâmetro `biblioteca` ainda não altera `ServicoBibliotecaAtual`, que continua
usando `BIBLIOTECA_SLUG_PADRAO`. Portanto, o protótipo atende a instituição
Municipal atual, mas a seleção multibiblioteca persistida por sessão/domínio e o
fluxo de convites privados permanecem pendentes.

Validação focada já concluída:

- 43 testes Java de migration, portal, contexto e arquitetura aprovados;
- 74 testes JavaScript aprovados;
- 10 bundles Lightning CSS gerados, incluindo `portal.min.css`;
- biblioteca privada ausente da listagem e rejeitada com 404 nos atalhos;
- login local e Google redirecionados para `/inicio` após autenticação.

Regressão completa posterior: 283 testes Java, 0 falhas, 0 erros e 1 integração
PostgreSQL opcional ignorada; JAR empacotado e os 10 bundles CSS reproduzidos.
A rodada de release abaixo repetiu a barreira e incorporou a validação visual
confirmada pelo usuário.

Preparação da release `0.3.0` validada em 29 de outubro de 2026:

- validação visual do portal confirmada pelo usuário;
- 285 testes Java, 0 falhas, 0 erros e 1 integração PostgreSQL opcional
  ignorada;
- 74 testes JavaScript aprovados;
- 10 bundles Lightning CSS gerados e reproduzidos;
- barreira de integridade aprovada para 629 arquivos;
- `git diff --check` aprovado;
- JAR `library-demo-0.3.0.jar` gerado;
- build local da imagem não executado porque Docker/Podman não estão
  instalados no PATH; o build permanece coberto pelo GitHub Actions antes do
  deploy.

### Checkpoint integrado anterior

O refinamento de autenticação e o primeiro baseline de segurança estão
commitados, publicados e integrados em `feature/multibiblioteca` pelo PR #36.
O lote inclui Remember-Me persistente, validação de telefone, limitação local de
tentativas de login, eventos mínimos de autenticação, validação defensiva de
entradas, endurecimento do upload de capas e GitHub Actions fixadas por SHA.
`InjectionSecurityTest` executa payloads controlados contra Spring Security,
controllers, JPA e H2 descartável, sem atingir produção.

Validação mais recente deste lote:

- SQL Injection em login, busca, persistência e path variable: bloqueada ou
  tratada como texto, sem execução;
- XSS persistente em nome de usuário: o teste revelou aceitação inicial; a
  entrada agora é rejeitada pelo contrato, serviço e domínio;
- path traversal no upload de capa: nome externo não controla o destino final;
- detalhes internos de conversão de URL: não são mais devolvidos ao cliente;
- Maven: `277` testes, `0` falhas, `0` erros e `1` teste de PostgreSQL ignorado
  por depender de infraestrutura opcional;
- JavaScript: `71` testes aprovados;
- Lightning CSS: `9` bundles aprovados;
- barreira staged: `37` arquivos aprovados;
- `git diff --check`: aprovado;
- PR #36: integrado, com absorção do SHA `f13ad7a` comprovada no destino;
- branch temporária de segurança: removida localmente e no remoto;
- worktree: limpa no merge `a4c7c0c`.

Ordem recomendada para a próxima sessão:

1. reconfirmar branch, remoto e worktree antes de criar novo incremento;
2. escolher com o usuário uma responsabilidade única para a próxima branch;
3. priorizar entre container/rede, SCA/SBOM e ampliação dos eventos e alertas;
4. manter o rate limiter local enquanto houver uma única instância e planejar
   estado distribuído antes de escalar horizontalmente;
5. avaliar CSP `Report-Only`, enumeração no cadastro e minimização dos contratos
   de dados sem misturar esses temas em um único commit;
6. preparar DAST autenticado somente em ambiente efêmero isolado, com escopo,
   taxa e critérios de interrupção explícitos;
7. submeter o novo SHA ao Verifly quando o modo de inspeção sem backup estiver
   operacional, sem enfraquecer a política de separação de volumes.

## Limites de operação

- Não fazer push, PR, merge, release ou deploy sem autorização explícita.
- Não modificar ou excluir trabalho não rastreado do usuário.
- Não editar migrations já aplicadas; criar uma nova migration quando necessário.
- Não alterar segredos reais nem imprimir `Auth.env` em ferramentas ou logs.
- Não enfraquecer CSRF, autenticação ou autorização para facilitar testes.
- Não expor Actuator, PostgreSQL, uploads privados ou dashboard administrativo.
- Não alterar a política do Verifly dentro desta branch da Biblioteca.
- Não executar scanners contra hosts externos ou produção sem autorização formal.
- Não confundir ausência de achado estático com ausência de vulnerabilidade.
