# OS-SEC-001 — Plano de mitigação

O plano registra tanto o primeiro diagnóstico quanto o estado das correções em
29/10/2026. Itens parciais não devem ser tratados como encerrados.

Checkpoint de integração: o primeiro lote foi validado no commit `f13ad7a` e
integrado em `feature/multibiblioteca` pelo PR #36, merge `a4c7c0c`. Não houve
promoção para `develop` ou `main` nem deploy.

## P0 — Antes de ampliar exposição

### 1. Fixar a cadeia de entrega

Estado: **aplicado no primeiro lote**. Todas as Actions estão fixadas por SHA;
environment protection, attestations e SBOM permanecem pendentes.

- Substituir `appleboy/scp-action@master` e demais tags por SHAs completos.
- Restringir `permissions` em todos os jobs.
- Usar environment protegido para deploy e revisão obrigatória.
- Gerar atestação/SBOM vinculada ao SHA da imagem.

Aceite: workflow não contém `@master`; todas as Actions de terceiros estão
fixadas e documentadas; testes continuam verdes.

### 2. Introduzir limitação de autenticação

Estado: **aplicado para uma instância**. A política possui janela, expiração,
limite de memória e chaves conta+origem/origem. Backend distribuído permanece
pendente antes de escalar horizontalmente.

- Criar componente isolado de política de tentativas, sem acoplar controller.
- Chavear por combinação de conta normalizada e origem confiável.
- Aplicar janela curta, atraso progressivo e expiração automática.
- Evitar bloqueio permanente que permita DoS contra uma vítima.
- Preparar backend compartilhado antes de múltiplas instâncias.

Aceite: cenário de 5 falhas continua utilizável; abuso de 20 tentativas é
limitado; login correto recupera após janela; mensagens não enumeram usuários.

### 3. Criar eventos de segurança mínimos

Estado: **parcial**. `AUTH_SUCCESS`, `AUTH_FAILURE` e `AUTH_THROTTLED` foram
implementados com correlação e pseudonimização. Os demais eventos, retenção e
alertas continuam pendentes.

Eventos iniciais: `AUTH_SUCCESS`, `AUTH_FAILURE`, `AUTH_THROTTLED`,
`ACCESS_DENIED`, `ROLE_CHANGED`, `ACCOUNT_STATUS_CHANGED`, `ACCOUNT_DELETED`,
`UPLOAD_REJECTED` e `REMEMBER_ME_REJECTED`.

Campos: instante UTC, código, resultado, ID de correlação, papel, rota normalizada
e identidade pseudonimizada. Não registrar senha, token, cookie, CSRF, conteúdo
de arquivo, corpo completo ou PII desnecessária.

Aceite: 20 falhas geram eventos agregáveis e alerta sem expor segredo/PII.

## P1 — Endurecimento de entrada e runtime

### 4. Validar e normalizar capas

Estado: **aplicado para capas novas PNG/JPEG**. Arquivos são decodificados,
limitados e reencodados; o fluxo externo JPEG usa a mesma política.

- Reutilizar uma abstração comum de imagem com políticas por finalidade.
- Limitar tamanho, largura, altura e total de pixels.
- Decodificar com leitor conhecido e rejeitar formato divergente.
- Reencodar para JPG/PNG/WebP, removendo metadados e payload adicional.
- Manter UUID, diretório normalizado e limpeza transacional.

Aceite: bytes falsos com MIME `image/png` são rejeitados; imagens legítimas e
covers externas continuam funcionais.

### 5. Endurecer container e rede

- Criar usuário numérico não-root no estágio final.
- Usar `--read-only`, tmpfs e volume gravável apenas para uploads.
- Aplicar `--cap-drop=ALL` e `no-new-privileges` após teste de compatibilidade.
- Definir limites iniciais medidos de CPU/memória/PIDs.
- Não publicar PostgreSQL fora da rede Docker.
- Colocar aplicação atrás de proxy TLS e restringir bind/firewall.

Aceite: processo não roda como root; upload e JVM funcionam; banco não responde
fora da rede autorizada; rollback continua funcional.

### 6. Automatizar SCA e SBOM

- Gerar CycloneDX para Maven e npm.
- Configurar Dependency-Check com chave NVD em secret ou usar scanner OSV
  compatível com SBOM.
- Cachear a base sem publicá-la como artefato.
- Falhar inicialmente apenas em Crítica/Alta com política de exceção temporal.

Aceite: relatório reproduzível no PR, sem segredos e com versões rastreáveis.

## P2 — Privacidade e defesa em profundidade

### 7. Reduzir enumeração

- Padronizar a resposta pública de conflito no cadastro.
- Manter o detalhe somente no log seguro e no suporte autorizado.
- Medir tempo de respostas para reduzir diferenças observáveis.

### 8. Minimizar contratos de dados

- Remover telefone de `UsuarioGestaoResponse` se não houver finalidade atual.
- Separar listagem e detalhe, aplicando autorização específica.
- Revisar se fotos de perfil precisam estar públicas em `/uploads/**`.

### 9. Evoluir CSP

- Coletar violações em `Report-Only` sem dados sensíveis.
- Remover dependências inline quando possível.
- Promover para bloqueante somente após período sem regressões legítimas.

## Plano de regressão

1. Manter `InjectionSecurityTest` e transformar os dois testes de baseline
   vulnerável em expectativas de bloqueio/resposta genérica após correção.
2. Acrescentar testes de evento sem conteúdo sensível.
3. Acrescentar teste de imagem falsa e imagem válida reencodada.
4. Rodar suíte Maven, JavaScript, Lightning CSS e PostgreSQL real.
5. Executar concorrência real para reserva, empréstimo e renovação.
6. Somente então iniciar ZAP baseline autenticado em container local.
7. Executar carga conservadora com critérios automáticos de interrupção.

## Gates para correção

- Nenhuma mudança de banco edita migration aplicada.
- Nenhuma correção enfraquece CSRF, RBAC ou isolamento multibiblioteca.
- Nenhuma dependência nova entra sem necessidade, licença e SCA avaliadas.
- Nenhum log contém segredo, token, cookie ou PII em texto puro.
- Nenhum scanner é apontado para produção ou serviço externo.
