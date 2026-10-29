# OS-SEC-001 — Achados de segurança

## Critério de classificação

- **Confirmado:** comportamento reproduzido ou configuração efetiva observada.
- **Risco potencial:** condição presente, mas exploração/impacto não comprovados.
- **Inconclusivo:** o ambiente necessário não estava disponível.

Não foi identificado achado crítico nesta execução. Isso não equivale a afirmar
que o sistema esteja seguro.

## SEC-001 — Autenticação sem limitação de tentativas

- Estado: **Mitigado em 29/10/2026**.
- Gravidade: **Média**.
- Local: `POST /login`; `ConfiguracaoSeguranca.cadeiaFiltrosSeguranca`.
- Referências: OWASP WSTG-ATHN-03; OWASP ASVS V2; CWE-307.
- Pré-condição: conhecer ou estimar um e-mail cadastrado.
- Evidência: `InjectionSecurityTest` enviou 20 senhas incorretas da mesma origem
  para a mesma conta. Todas foram processadas; a senha correta logo em seguida
  autenticou normalmente.
- Esperado: limitação gradual por conta e origem, sem bloqueio permanente
  explorável contra a vítima.
- Correção: política limitada em memória por conta+origem e por origem, com
  janela, bloqueio curto, resposta 429 para clientes JSON e expiração
  automática. O bloqueio não é prolongado por simples verificações.
- Impacto: aumento da viabilidade de credential stuffing e adivinhação de
  senhas; pressão de CPU pelo BCrypt.
- CIA: confidencialidade e disponibilidade.
- Risco residual: o contador reinicia com a instância e não é compartilhado
  entre réplicas. Antes de escalar horizontalmente, adotar armazenamento
  distribuído e confirmar a origem recebida do proxy confiável.

## SEC-002 — Enumeração de conta pelo cadastro público

- Estado: **Confirmado**.
- Gravidade: **Baixa**.
- Local: `POST /api/usuarios`; `UsuarioService.validarDisponibilidade`.
- Referências: OWASP WSTG-IDNT-04; CWE-203/CWE-204.
- Evidência: uma colisão de e-mail retorna “Já existe uma conta... com este
  e-mail”; uma colisão de nome retorna “Este nome de usuário já está em uso”.
- Esperado: resposta pública indistinguível quando revelar o cadastro não é uma
  necessidade de negócio.
- Observado: status 409 e textos diferentes confirmam qual atributo existe.
- Impacto: descoberta de usuários e apoio a phishing/credential stuffing.
- CIA: confidencialidade.
- Recomendação: mensagem pública genérica; detalhes somente em evento interno.
  Preservar um fluxo seguro de login/recuperação para o titular.

## SEC-003 — Ausência de trilha central de eventos de segurança

- Estado: **Parcialmente mitigado em 29/10/2026**.
- Gravidade: **Média**.
- Local: autenticação local, autorização e operações administrativas.
- Referências: OWASP Top 10:2025 A09; OWASP ASVS V7; CWE-778.
- Evidência: não há listener/handler para sucesso e falha do login local, evento
  de 403, correlação, agregação ou alerta. O histórico existente cobre mudanças
  institucionais, não incidentes de segurança.
- Esperado: eventos estruturados, minimizados e correlacionáveis.
- Correção parcial: sucesso, falha e limitação do login local agora geram
  eventos estruturados com correlação e HMAC truncado para identidade/origem,
  sem e-mail ou IP em texto.
- Impacto: detecção tardia, baixa capacidade de resposta e auditoria incompleta.
- CIA: confidencialidade, integridade e disponibilidade.
- Risco residual: faltam eventos de acesso negado e ações administrativas,
  além de armazenamento central, retenção, métricas e alertas por limiar.

## SEC-004 — Upload de capa confia em MIME e extensão declarados

- Estado: **Mitigado em 29/10/2026**.
- Gravidade: **Média**.
- Local: `ArmazenamentoCapaService.validarImagem` e `salvar`.
- Referências: OWASP File Upload Cheat Sheet; CWE-434.
- Evidência: `ObraServiceUploadTest` envia os bytes `{1,2,3}` como `image/png`
  e o serviço grava o arquivo. O nome externo e path traversal são neutralizados.
- Esperado: decodificação real, limites de dimensão/pixels e reencodificação.
- Correção: capas novas aceitam apenas PNG/JPEG compatíveis com MIME e
  extensão, são decodificadas, limitadas por dimensão/pixels e reencodadas
  antes da gravação. Capas externas JPEG passam pela mesma normalização.
- Impacto: armazenamento e publicação de conteúdo que não é uma imagem; risco
  residual de polyglot, abuso de espaço e exploração de consumidores futuros.
- CIA: integridade e disponibilidade.
- Redutores: UUID, extensão controlada, `nosniff`, acesso administrativo e
  limite multipart global.
- Evidência de regressão: bytes `{1,2,3}` declarados como PNG são rejeitados;
  imagem PNG válida continua sendo armazenada com nome UUID normalizado.

## SEC-005 — GitHub Action de deploy usa referência mutável

- Estado: **Mitigado em 29/10/2026**.
- Gravidade: **Alta**.
- Local original: `.github/workflows/deploy.yml`, anteriormente com
  `appleboy/scp-action@master`.
- Referências: OWASP Top 10:2025 A08; CWE-829/CWE-494.
- Evidência original: `master` poderia apontar para código diferente sem
  mudança no commit auditado. O job utiliza host, chave SSH e dados do deploy.
- Esperado: Action fixada por SHA completo e atualizada por PR controlado.
- Correção: Actions dos dois workflows foram fixadas por SHA completo; tags e
  `@master` não participam mais da resolução executável.
- Impacto: comprometimento da pipeline, secrets, servidor e artefatos.
- CIA: confidencialidade, integridade e disponibilidade.
- Risco residual: ainda faltam environment protection, attestations/SBOM e
  uma política automatizada para atualização revisada dos SHAs.

## SEC-006 — Container sem baseline de menor privilégio

- Estado: **Confirmado como lacuna de configuração**.
- Gravidade: **Média**.
- Local: `Dockerfile` e `docker run` do workflow.
- Referências: OWASP Docker Security Cheat Sheet; CWE-250.
- Evidência: estágio final não declara `USER`; execução não usa `--read-only`,
  `--cap-drop`, `--security-opt no-new-privileges`, limites de CPU/memória ou
  healthcheck.
- Impacto: uma falha da aplicação possui raio de impacto maior e pode consumir
  recursos do host.
- CIA: integridade e disponibilidade.
- Recomendação: usuário numérico não-root, filesystem read-only com volumes/tmp
  explícitos, capacidades removidas, no-new-privileges e limites medidos.

## SEC-007 — Publicação ampla de portas

- Estado: **Risco potencial / inconclusivo**.
- Gravidade: **Média**.
- Local: `docker-compose-db.yml` e deploy.
- Evidência: `5433:5432` e `${APP_PORT}:8080` vinculam todas as interfaces por
  padrão. O firewall e o reverse proxy do servidor não foram inspecionados.
- Impacto potencial: acesso direto ao PostgreSQL ou bypass da camada TLS/proxy.
- Recomendação: não publicar o banco; quando necessário, bind em `127.0.0.1`.
  Expor a aplicação somente à rede/proxy necessários e validar firewall.

## SEC-008 — SCA Java não reproduzível no pipeline

- Estado: **Confirmado como lacuna; CVEs atuais inconclusivos**.
- Gravidade: **Média**.
- Referências: OWASP Top 10:2025 A03/A08; CWE-1104.
- Evidência: CI não executa SCA nem gera SBOM. Dependency-Check 13.0.0 foi
  bloqueado porque a API NVD recusou chave vazia e não havia cache.
- Observado no frontend: `npm audit` não encontrou vulnerabilidades.
- Impacto: dependências Maven vulneráveis podem permanecer sem alerta.
- Recomendação: SBOM CycloneDX, SCA autenticada no CI, política de severidade,
  cache protegido e processo de exceção com prazo.

## SEC-009 — Minimização parcial de dados pessoais

- Estado: **Risco potencial**.
- Gravidade: **Baixa**.
- Local: `UsuarioGestaoResponse` e `/api/gestao/usuarios`.
- Evidência: telefone continua no DTO administrativo embora a interface atual
  não o exiba. Bibliotecários podem listar esse DTO.
- Impacto: exposição interna além do necessário para a tarefa atual.
- CIA: confidencialidade.
- Recomendação: remover do contrato ou separar uma visão detalhada com
  autorização e finalidade explícitas.

## Controles comprovadamente eficazes

- SQL parametrizado resistiu aos payloads de login, pesquisa e persistência.
- CSRF ausente em operação administrativa retorna 403.
- Leitor não altera acervo/reservas administrativas; Bibliotecário não altera
  papéis; Administrador mantém operações exclusivas.
- Reservas, notificações e renovações filtram usuário e biblioteca.
- Sessão é rotacionada no login e invalidada no logout.
- XSS nos caminhos testados é contido por validação e codificação de saída.
- Path traversal de capa não controla o destino final.
- Segredos reais e `Auth.env` não estão rastreados no estado atual.

## Testes inconclusivos ou não executados

- DAST com ZAP/Nikto/Gobuster: ferramentas ausentes e app isolada não iniciada.
- carga/DoS: bloqueado pelas mesmas condições.
- concorrência real PostgreSQL: locks observados, mas sem duas transações reais.
- Google OAuth: não executado por depender de terceiro.
- CVEs Maven: SCA bloqueada pela NVD.
