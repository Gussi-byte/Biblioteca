# Segurança e recuperação

Contratos atuais e riscos conhecidos. Estado de publicação/testes:
[checkpoint](contexto-e-arquitetura.md#checkpoint). Controles abaixo não
constituem certificação de ausência de vulnerabilidades.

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
- CSP efetiva básica: base-uri self, object-src none, frame-ancestors none.
  **CSP completa continua Report-Only**, com permissões legadas como estilo
  inline. Não afirmar bloqueio completo de XSS.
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
X-Request-Id/eventoId correlacionam resposta; Traceid é o MDC válido de 32
hexadecimais, opcional. Não inventar trace quando o agente está ausente.

Rotas desconhecidas usam padrão seguro; só lista explícita de caminhos fixos
(favicon, robots, manifest e Chrome DevTools) pode substituir curinga por
caminho exato, sem query. Registros antigos com /** não permitem reconstruir
o endereço. Não passar a registrar caminho bruto para resolver essa lacuna.

Sucessos de consultas aos próprios logs e estáticos selecionados não entram
nos totais, evitando realimentação. Falhas relevantes permanecem registradas.
Endpoints dados/serie são administrativos, no-store, com datas validadas.

### Armazenamento e métricas

| Limite | Comportamento |
| --- | --- |
| Janela | Últimos 10.000 eventos disponíveis em memória |
| Fila / escrita | 512 eventos; um escritor; fila cheia não bloqueia a request |
| Consulta | Até sete dias; página de 20; sem regex arbitrária ou varredura de disco |
| Disco | JSONL privado; rotação 5 MB, sete dias, teto 25 MB rotacionados + ativo |
| Replay | Até 64 arquivos/30 MB e linhas de 8192 caracteres |

Retenção depende de rotação/tamanho; não promete sete dias completos.
Arquivo ativo pode conter eventos antigos até próxima rotação.
Replay reconhece arquivos/limites e valida campos obrigatórios, instante,
nível, HTTP 100–599, duração finita não negativa e trace nulo/32 hex.
Linhas inválidas são contadas e ignoradas. Isso não comprova autenticidade.

LOG_DIR fica fora de uploads/static, sem links simbólicos; Git e contexto
Docker excluem logs. Tests gerais desativam persistência; testes de arquivo
usam @TempDir. Não criar endpoints de provocar falha no runtime.

A mitigação local restringe status de erro à árvore do próprio
appender/encoder/política/fluxo de saída; erro externo não marca diário inválido.
Falha real fica retida até reinício/revalidação: isStarted sozinho não prova
recuperação. Replay inválido tem contador próprio. UI informa persistência
degradada, descartes e janela parcial, mesmo com appender saudável.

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
| P1 · A04 | Host SSH sem identidade confirmada permite interceptação | Fingerprint confiável em SSH/SCP; testar ausência/divergência sem acessar servidor errado |
| P1 · A05 | Retenção sem backups periódicos pode deixar recuperação insuficiente | Mínimo de três preparado; definir cópia externa e restaurar em banco isolado |
| P2 · A11 | Legado pode continuar como UID 0; faltam limites CPU/RAM | Migrar ownership de forma planejada, medir antes de limitar; não chmod/chown geral |
| P2 · A12 | Compose publica porta em todas as interfaces; alcance depende do firewall | Usuário confirmou bloqueio externo; verificar consumidores antes de bind loopback |
| P2 · A20 | CVE posterior ao deploy não dispara scan | Planejar scan periódico do inventário publicado, sem deploy automático |
| P2 | Tokens Grafana apareceram em material compartilhado | Titular deve confirmar revogação/rotação; nunca copiar valor para docs/testes |
| P2 | CSP parcial, rate limit local, dados/dumps sem criptografia comprovada | Revisões específicas e evidência de infraestrutura; não declarar resolvido |
| P2 | Galeria consulta coleção inteira, contexto legado e primeiro vínculo concorrente | Medir consulta; testar corrida; migrar compatibilidade por lote |

PostgreSQL não foi detectado publicamente acessível nesta tarefa; informação
do responsável não equivale a varredura independente.
Cookies seguros observados anteriormente em /login são evidência pontual,
não auditoria contínua. Grafana local não comprova produção monitorada.

## Incidentes e recuperação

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
