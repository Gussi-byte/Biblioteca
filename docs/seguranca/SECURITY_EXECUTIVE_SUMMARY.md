# OS-SEC-001 — Resumo executivo

## Parecer

A Biblioteca Digital possui controles sólidos de base para SQL Injection, CSRF,
sessão, autorização por perfil e isolamento de registros por usuário/biblioteca.
Os testes controlados não demonstraram bypass desses controles.

Entretanto, a aplicação **não deve ser declarada segura**. O primeiro lote
mitigou limitação de login, upload falso e referências mutáveis das Actions, e
iniciou a trilha de autenticação. Permanecem lacunas de runtime, rede,
monitoramento central e análise de dependências Java.

## Resultado da primeira execução

- 7 ataques de injection/autenticação executados sem falha de infraestrutura.
- 80 testes dirigidos de CSRF, RBAC, IDOR e regras de negócio aprovados.
- Regressão completa posterior às correções: 277 testes Java, 71 JavaScript e
  9 bundles CSS aprovados;
  1 teste PostgreSQL opcional foi ignorado.
- 0 vulnerabilidades encontradas pelo `npm audit` em 13 dependências.
- Teste de carga, DAST e concorrência PostgreSQL não executados por falta de
  ambiente local comprovadamente isolado.
- SCA Maven bloqueada pela ausência de chave NVD/cache local.
- Correções do primeiro lote foram validadas no commit `f13ad7a` e integradas em
  `feature/multibiblioteca` pelo PR #36 (`a4c7c0c`).

## Vulnerabilidades e lacunas prioritárias

| Estado | Achado | Severidade residual |
|---|---|---|
| Mitigado | Actions fixadas por SHA | Baixa |
| Mitigado para uma instância | limitação de tentativas de login | Baixa/Média |
| Parcial | eventos de autenticação sem monitoramento central | Média |
| Mitigado | validação e reencodificação de capas | Baixa |
| Aberto | container sem menor privilégio e limites | Média |
| Aberto | SCA Java ausente/inconclusiva | Média |
| Aberto | cadastro permite enumeração de conta | Baixa |

## Controles comprovados

- SQL e JDBC parametrizados nos caminhos testados.
- CSRF rejeita mutações administrativas sem token.
- Leitor e Bibliotecário não obtêm privilégios de Administrador.
- Registros de outro usuário ou outra biblioteca são filtrados.
- Sessão muda no login; logout invalida sessão e Remember-Me.
- Renderização testada usa escape/texto, sem execução de XSS confirmada.
- Upload usa UUID e não permite controlar o caminho de destino.
- Segredos locais não estão rastreados no estado atual.

## Riscos residuais

- O rate limiter é local e reinicia com a instância; múltiplas réplicas exigem
  estado distribuído.
- A organização ainda pode não perceber rapidamente acessos negados ou ações
  administrativas anormais.
- Exposição real das portas 8080/5433 depende de infraestrutura não auditada.
- Vulnerabilidades transitivas Java permanecem desconhecidas.

## Próxima decisão recomendada

O primeiro lote foi concluído. O próximo deve endurecer container e exposição
de rede, tornar a SCA reproduzível e ampliar auditoria/alertas. DAST,
concorrência e carga devem aguardar ambiente efêmero isolado.
