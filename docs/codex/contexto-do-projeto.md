# Contexto atual do projeto

> Checkpoint técnico de 29 de outubro de 2026. Este documento orienta retomadas
> do Codex e deve registrar somente fatos confirmados. Branch, worktree, remoto,
> banco e infraestrutura são voláteis e precisam ser consultados novamente antes
> de qualquer operação.

## Leitura rápida

- Projeto: Biblioteca Digital whitelabel e multibiblioteca.
- Versão Maven: `0.2.0`.
- Schema atual: Flyway V1–V13.
- Branch ativa: `security/baseline-hardening`.
- Checkpoint-base: `0e25c1bb5dd4e24e3c38002df30a5fd814724866`.
- Commit: `feat: torna autenticacao persistente e valida telefones`.
- Objetivo da branch: estabelecer uma baseline de segurança mensurável, de baixo
  impacto operacional e coberta por testes.
- Nenhum push, PR, merge, release ou deploy deste checkpoint foi realizado.

## Estado Git confirmado

- `feature/autenticacao-confiavel` foi removida localmente depois de preservar
  seu commit.
- `refinement/usuarios-auth-mobile` aponta localmente para `0e25c1b` e está um
  commit à frente de `origin/refinement/usuarios-auth-mobile`.
- `security/baseline-hardening` nasceu de `0e25c1b` e ainda não possui upstream.
- Existe um arquivo não rastreado fora do escopo desta documentação:
  `docs/desenvolvedor/teste-gestao-usuarios.md`. Preservá-lo até que o usuário
  decida seu destino; não incluí-lo automaticamente em commits de segurança.
- Antes de editar, sempre executar `git status --short --branch` e confirmar que
  não surgiram mudanças do usuário.

## Evidências do checkpoint-base

O commit `0e25c1b` foi criado somente depois das seguintes verificações:

- barreira de integridade do repositório: 590 arquivos aprovados;
- barreira staged: 27 arquivos aprovados;
- `git diff --check`: aprovado;
- Maven `clean verify`: 265 testes, 0 falhas, 0 erros e 1 ignorado;
- o teste ignorado foi `FlywayPostgresIntegrationTest`, condicionado a um
  PostgreSQL externo por `TEST_POSTGRES_URL`;
- JavaScript: 70 testes aprovados;
- todos os bundles Lightning CSS foram reproduzidos e comparados com sucesso;
- JAR Spring Boot empacotado com sucesso.

Esses resultados comprovam o checkpoint, mas não dispensam nova validação após
qualquer mudança.

## Situação do Verifly

A inspeção do SHA `0e25c1b` não chegou ao pipeline do projeto. O Verifly registrou
`infrastructure-error` com `failureKind: configuration` porque projeto e destino
de backup estão no mesmo volume `C:`. O próprio repositório do Verifly também
possui uma alteração local preexistente em `AGENTS.md`.

Consequências:

- a falha não representa reprovação do código da Biblioteca;
- o SHA ainda não possui aprovação formal do Verifly;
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
- Open Library usa bases configuradas, timeouts e redirecionamento desabilitado;
  não aceita uma URL arbitrária fornecida pelo usuário.
- Actuator exige perfil administrativo.

### Lacunas prioritárias confirmadas

1. **Logs e alertas de segurança:** não há trilha central de autenticação,
   negação de acesso, limitação, upload suspeito e eventos administrativos.
2. **Abuso e força bruta:** login, cadastro, upload e endpoints custosos não
   possuem rate limiting explícito.
3. **Cookies e headers:** atributos de sessão não estão uniformemente explícitos
   em produção e não existe Content Security Policy controlada.
4. **Upload de capas:** valida apenas tipo declarado e extensão e preserva os
   bytes originais em área pública; falta decodificar, limitar pixels, remover
   metadados e recodificar.
5. **Container e exposição:** imagem não declara usuário não-root; faltam limites
   de CPU, memória e PIDs, redução de capabilities, filesystem somente leitura e
   rotação explícita de logs. Publicação de portas pode alcançar todas as
   interfaces dependendo do host.
6. **Supply chain:** Dependabot/SBOM não estão operacionais, ações e imagens não
   estão presas a SHA/digest e `appleboy/scp-action@master` é referência mutável.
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

O código de autenticação está commitado e validado no SHA `0e25c1b`. A branch
ativa contém um primeiro lote de segurança ainda não commitado: política
explícita de sessão e cookies, headers de segurança, CSP em `Report-Only`,
rotação de sessão, endurecimento do Remember-Me, validação defensiva do nome de
usuário e respostas genéricas para identificadores de URL inválidos. O arquivo
`InjectionSecurityTest` executa payloads reais contra Spring Security,
controllers, JPA e banco H2 descartável, sem atingir produção.

Validação mais recente deste lote:

- SQL Injection em login, busca, persistência e path variable: bloqueada ou
  tratada como texto, sem execução;
- XSS persistente em nome de usuário: o teste revelou aceitação inicial; a
  entrada agora é rejeitada pelo contrato, serviço e domínio;
- path traversal no upload de capa: nome externo não controla o destino final;
- detalhes internos de conversão de URL: não são mais devolvidos ao cliente;
- Maven: `274` testes, `0` falhas, `0` erros e `1` teste de PostgreSQL ignorado
  por depender de infraestrutura opcional;
- JavaScript: `70` testes aprovados;
- Lightning CSS: `9` bundles aprovados;
- `git diff --check`: aprovado.

Ordem recomendada para a próxima sessão:

1. revisar o diff do primeiro lote e confirmar seu escopo;
2. decidir com o usuário o destino de
   `docs/desenvolvedor/teste-gestao-usuarios.md` sem apagá-lo automaticamente;
3. avaliar a telemetria da CSP em `Report-Only` antes de torná-la bloqueante;
4. iniciar o formato de eventos de segurança e a política de retenção;
5. planejar rate limiting por risco, começando por login e recuperação;
6. preparar DAST autenticado somente em ambiente local isolado, com escopo e
   limites explícitos, antes de considerar ZAP, Nikto ou enumeração de rotas.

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
