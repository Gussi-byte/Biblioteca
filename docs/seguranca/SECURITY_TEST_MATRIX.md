# OS-SEC-001 — Matriz de testes de segurança

## Regras de execução

- Somente H2 em memória, MockMvc e arquivos temporários.
- Contas e e-mails usam o domínio sintético `biblioteca.test`.
- Máximo de 20 tentativas de login por cenário.
- Nenhuma lista externa de senhas.
- Nenhuma chamada ao Google OAuth ou a hosts da aplicação.
- Nenhuma tentativa de persistência, exfiltração ou alteração destrutiva.
- Testes de carga interrompidos antes da execução por falta de isolamento
  comprovado.

## Evidências executadas

Estas evidências sustentam o commit `f13ad7a`, integrado pelo PR #36 no merge
`a4c7c0c` de `feature/multibiblioteca`.

- `InjectionSecurityTest` e testes da política de login: aprovados, incluindo
  bloqueio temporário, expiração e ausência de PII nos eventos.
- Suíte dirigida de controles e negócio: 80 testes, 0 falhas e 0 erros.
- Regressão Maven completa: 277 testes, 0 falhas, 0 erros e 1 teste de
  PostgreSQL opcional ignorado.
- Regressão JavaScript: 71 testes aprovados.
- Lightning CSS: 9 bundles reproduzidos e aprovados.
- `npm audit`: 0 vulnerabilidades em 13 dependências avaliadas.
- OWASP Dependency-Check 13.0.0: bloqueado antes da análise pela ausência de
  uma chave NVD válida e de cache local.

## Matriz consolidada

| ID | Cenário | Resultado | Severidade | Evidência | Recomendação |
|---|---|---|---|---|---|
| AUTH-01 | tentativas repetidas para a mesma conta/origem | MITIGADO | — | política local limita conta+origem e origem, responde 429 e expira sem bloqueio permanente | usar armazenamento distribuído antes de múltiplas instâncias e monitorar falsos positivos |
| AUTH-02 | enumeração por login | APROVADO | — | e-mail existente e inexistente usam `/login?erro=true` | manter mensagem e tempo equivalentes |
| AUTH-03 | enumeração por cadastro | VULNERÁVEL | Baixa | respostas distinguem e-mail e nome existentes | resposta pública genérica e fluxo de recuperação separado |
| SESS-01 | fixação de sessão | APROVADO | — | ID muda após login legítimo | manter teste de regressão |
| SESS-02 | logout e Remember-Me | APROVADO | — | sessão, cookie e token persistente são invalidados | manter rotação e limpeza |
| INJ-01 | SQLi no login | APROVADO | — | payload não autenticou | manter consultas parametrizadas |
| INJ-02 | SQLi na pesquisa | APROVADO | — | payload retornou 0 e não ampliou dados | manter JPQL parametrizada |
| INJ-03 | texto contendo `DROP TABLE` | APROVADO | — | persistido como texto; tabela permaneceu íntegra | manter parâmetros e testes |
| XSS-01 | HTML em nome de usuário | APROVADO | — | contrato, serviço e domínio rejeitam marcação | manter validação e escape de saída |
| XSS-02 | mensagens/notificações | APROVADO | — | renderização usa `textContent` | acrescentar teste DOM quando houver ambiente de navegador |
| CSRF-01 | operação administrativa sem token | APROVADO | — | resposta 403 | manter CSRF habilitado |
| CSRF-02 | chamadas JavaScript mutáveis | APROVADO | — | helper injeta header/token e suíte preexistente passa | manter cobertura por endpoint |
| RBAC-01 | Leitor altera acervo | APROVADO | — | resposta 403 | manter matcher e teste direto |
| RBAC-02 | Leitor aprova/rejeita reserva | APROVADO | — | resposta 403 | manter matcher e teste direto |
| RBAC-03 | Bibliotecário altera papel | APROVADO | — | resposta 403 | manter exclusividade do Administrador |
| IDOR-01 | cancelar reserva de outro usuário | APROVADO | — | serviço não retorna registro alheio | manter filtro por usuário+biblioteca |
| IDOR-02 | notificação de outro usuário | APROVADO | — | consulta e mutação filtram proprietário | manter filtro composto |
| IDOR-03 | recurso de outra biblioteca | APROVADO | — | empréstimo/reserva/renovação ficam ocultos | manter `bibliotecaId` em queries críticas |
| FILE-01 | `../../capa.png` | APROVADO | — | UUID e normalização impedem controlar o destino | manter resolução segura |
| FILE-02 | bytes inválidos declarados `image/png` | MITIGADO | — | bytes falsos são rejeitados; PNG/JPEG legítimos são decodificados, limitados e reencodados | manter regressão e revisar leitores de imagem ao atualizar o JDK |
| BIZ-01 | reserva duplicada | APROVADO | — | regra e lock pessimista bloqueiam fluxo sequencial | adicionar disputa real em PostgreSQL |
| BIZ-02 | renovação duplicada/indevida | APROVADO | — | regras rejeitam duplicada, atraso e reserva ativa | manter lock e testes |
| BIZ-03 | concorrência real | INCONCLUSIVO | Média | não houve PostgreSQL descartável nem duas transações simultâneas | criar Testcontainers/ambiente efêmero autorizado |
| DOS-01 | 1, 5 e 10 VUs, até 10 RPS | BLOQUEADO | — | sem app isolada, Docker, k6 ou JMeter | executar depois em container local com limites |
| SCA-01 | dependências npm | APROVADO | — | `npm audit`: 0 vulnerabilidades | automatizar no CI |
| SCA-02 | dependências Maven | BLOQUEADO | Média | NVD rejeitou consulta sem API key/cache | configurar SCA autenticada e SBOM |
| CICD-01 | integridade das Actions | MITIGADO | — | todas as Actions usadas nos workflows estão fixadas por SHA completo | atualizar SHAs somente por PR revisado e evoluir para attestations/SBOM |
| CONT-01 | isolamento do container | VULNERÁVEL | Média | sem usuário não-root ou redução de capacidades | endurecer imagem e comando de execução |
| NET-01 | exposição de 8080/5433 | INCONCLUSIVO | Média | binds são amplos; firewall remoto não foi auditado | limitar bind e validar firewall/reverse proxy |
| LOG-01 | registro de eventos de segurança | PARCIAL | Média | login local registra sucesso, falha e limitação com correlação e pseudônimos; faltam 403 e ações administrativas | centralizar retenção/alertas e ampliar a taxonomia sem registrar PII |

## Critérios de interrupção aplicados

- Carga não começou porque o alvo local isolado não pôde ser confirmado.
- OAuth real não começou porque envolveria infraestrutura de terceiro.
- SCA Maven parou após a falha da base NVD; nenhum CVE foi inferido.
- Nenhum teste foi direcionado à produção ou a IP externo.
