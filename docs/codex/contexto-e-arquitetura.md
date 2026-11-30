# Contexto, arquitetura e estado

## Checkpoint

**30/11/2026 — preparação da PR de integridade para develop; deploy adiado.**
As nove etapas têm resultado e risco residual registrados. Isso não significa
que todas estejam concluídas operacionalmente ou que o deploy esteja aprovado.
Etapa extra 10 corrigida localmente: a barreira distingue generics/literais Java de markup. Etapa 11 mitigada com repositório histórico bare independente e diferença preservada; o HEAD exato da cópia danificada não foi recuperado. Termos de uso permanecem planejados.

### Git, versão e publicação

| Estado | Referência conferida |
| --- | --- |
| Clone ativo | `C:\Pasta_programador\Biblioteca`, uma worktree |
| Patch local | `patch/integridade-2026-11-30`, HEAD `fb68429fb9577f0b58bec850a42b47e55492ba52` |
| Commits anteriores da patch | `f229e46` gate SQL; `7f2fa89` ensaio de recuperação/papéis; `fb68429` retenção |
| Mudanças locais ainda não commitadas | Build/imagens, escala/testes e consolidação dos guias; preservar import removido pelo usuário em ReversaoGestaoUsuarioServiceTest |
| develop e feature/multibiblioteca | Refs locais em `155456af5621d970ad171415da6106576422441e`, PR #65 |
| main remota | `ae16a491eacbf5668222334d73e2fa58e60dcf62`, PR #63; conferida pelo conector GitHub em 30/11 |
| Versão do código | POM 0.5.3, Spring Boot 4.1.3, bytecode Java 26; CI/imagem exigem Temurin 27.0.1.1+4 |
| Produção | Última versão confirmada no histórico: 0.5.2; implantação saudável da 0.5.3 não comprovada nesta auditoria |

O repositório foi confirmado público em 30/11. Não copiar Auth.env, logs,
backups, dados pessoais ou evidências privadas para os guias. Main conter a
PR de release não comprova deploy/tag estável. O workflow remoto ainda não
contém DOCKER_BUILD_RECORD_UPLOAD=false; a proteção está na patch.
A retomada autoriza organizar commits, publicar a patch e abrir PR para develop.
A decisão mais recente adia merge, deploy, tag/release 0.5.3 e limpeza de branches.
A disponibilidade do SSH foi informada pela infraestrutura; não foi testada nesta retomada.
Ngrok permanece encerrado conforme o histórico; não foi iniciado para validar.

### Retomada para revisão em develop

Lote de publicação: build/contexto Docker, cinco imagens sem perda, processamento
em lotes com regressões de escala, correção da barreira Java e guias consolidados.
O import sem uso removido pelo usuário e a exclusão do relatório histórico são
preservados. O documento de acompanhamento continua local/ignorado.

GitHub autenticado; main/develop/feature e patch remotas conferidas. Na abertura
desta retomada não havia PR aberta nem tag/release v0.5.3. A versão pública mais
recente continuava v0.5.2. Integridade Repository: 900 arquivos; 15 bundles CSS
conferidos. A inspeção Verifly deve identificar o SHA consolidado; resultados
anteriores não equivalem a aprovação deste commit. CI e revisão da PR devem ser
conferidos antes de qualquer integração. Nenhuma permissão SSH ou gate foi reduzido.

Próximo passo: revisar a PR para develop; depois retomar main/deploy com CI,
scanners, runtime Docker, prontidão e rollback. Somente após comprovar a entrega,
publicar v0.5.3 e sincronizar/limpar branches temporárias já integradas.

### Resultado das etapas e pendências

| Etapa / achado | Resultado local | O que falta |
| --- | --- | --- |
| 1 · L01/L13 | Gate SQL falha de forma segura; valida saída, timeout, schema e prontidão, com rollback único | CI e prova operacional antes de publicar |
| 2 · L02/L03 | Dump/restore sintético PostgreSQL 18.6/Windows: 25 tabelas, 17 sequências, constraints e dados conferidos | SSH, backup periódico externo, alertas e restore representativo PostgreSQL 16/Linux + uploads/configuração |
| 3 · L04 | Modelo de migrador/runtime/backup testado em cluster próprio; dez recusas SQLSTATE 42501 | Inventário real e execução Flyway separada do Java; não trocar papéis antes de recuperação validada |
| 4 · L05/L09 | Expiração do diário após sete dias, limites e falhas visíveis; override de logs Docker do banco opt-in | Operação real, políticas remotas/cache/GHCR e janela para eventual recriação do DB |
| 5 · L06 | Target 253,32 → 122,84 MiB, com evidências preservadas e build limpo | Manter procedência; resultado antigo da raiz não é a suíte nova |
| 6 · L07 | Cinco PNGs sem perda: −299.131 bytes; pixels/chunks/URLs e 14 uploads legados preservados | Conferir referências no banco e revisão visual final antes de deduplicar |
| 7 · L08/L09 | Contexto CSS reduzido 98,84%; COPY Java produtivo; Maven sem falha mascarada; JARs equivalentes | Docker/Trivy, smokes novo/legado e três pares frios/quentes por revisão; não há ganho de tempo demonstrado |
| 8 · L11/L12 | Jobs com Top100, cursor por biblioteca; listagens ampliadas sem N+1; candidatos grandes/dependências avaliados e mantidos | Paginação conjunta API/interface, EXPLAIN/carga PostgreSQL e concorrência multirréplica |
| 9 · L10 | Guias e referências consolidados; verificação final do lote e decisão de estabilidade local | Integração e liberação condicionadas aos gates abaixo; não aceitar risco em nome do responsável |

Expiração do diário depende de processo ativo e I/O: falha/parada pode atrasar
exclusão; rotação por tamanho pode encurtar histórico. Não é backup nem trilha
imutável. Retenção de dumps não cria backup. O ensaio usa SQL publicado,
**não o motor Flyway/JPA**; a separação real de credenciais segue pendente.
A instalação nova do Compose compartilha identidade com poderes elevados;
atributos do banco já existente só podem ser afirmados após inventário.

Os oito arquivos maiores têm consumidores e responsabilidades avaliados; não
foram divididos por tamanho. Actuator tem auto-configuração/health/métricas e
rotas restritas a ROLE_ADMINISTRADOR; não foi desativado. Devtools está ausente
no JAR inspecionado. Nenhuma dependência foi adicionada/removida neste fluxo.

### Evidências de teste e comparação

| Evidência | Resultado / alcance |
| --- | --- |
| Java completo, etapa 8 | clean verify isolado: 548 casos/100 suítes; 546 aprovados, zero falhas/erros; dois ignorados (PostgreSQL opt-in e symlink Windows); parede 242,143 s |
| Fontes finais | 878 arquivos comparados por SHA-256 com a cópia validada; zero divergências ao iniciar a etapa 9; import/Javadoc finais recompilados |
| Lembretes, 250 por tipo | Primeiro ciclo: SQL 1.002 → 402, entidades 1.250 → 500; restante confirmado nos ciclos seguintes; não é redução do trabalho total |
| Expiração | 225 reservas de uma biblioteca + uma de outra: 101/201/226 expiradas por ciclo; rollback por unidade preservado |
| Listagens | Galeria 128 instituições/2 SQL; fila 127 empréstimos/3 SQL; opções 126 obras/4 SQL; históricos com limite SQL de 20 |
| Assets | Cinco pares ImageIO e quatro capturas sintéticas Edge (claro/escuro, 1366/390 px) sem diferença; não é E2E completo |
| Build da etapa 7 | 15 bundles iguais em nove compilações; seis empacotamentos; 998 entradas equivalentes; mediana Maven sem ganho demonstrado |

Java/SQL acima usam H2 e mocks conforme a suíte. O ensaio PostgreSQL é evidência
separada. Não transformar tempos isolados ou delta de heap sujeito ao GC em
benchmark de produção, pico RSS ou capacidade suportada. Regressões de
segurança/HTTP aprovadas não certificam ausência de vulnerabilidades.
Resultados novos de Node/CSS/objetos Git da etapa 9 constam do workflow técnico;
a suíte Java não é repetida por alteração exclusivamente documental.

`target/` da raiz continua com Surefire/JAR/JaCoCo da etapa 5: 541 casos/99 suítes,
539 aprovados/dois ignorados. Não sobrescrever relatórios acadêmicos nem somar
execuções. Seu JAR precisa ser regenerado para incorporar os lotes seguintes;
não usar esse artefato antigo como release atualizada.

Evidências privadas fora do Git, em `%LOCALAPPDATA%\Biblioteca\Evidencias`:
`limpeza-20261130-4182caae`, `imagens-20261130-e8f27b85`,
`docker-20261130-f1a18eee`, `escala-20261130-1ca52330` e fechamento da etapa 9.
Snapshots Maven e fixtures temporárias foram removidos após conferência de
hashes. Logs reais, uploads, bancos, backups e stash foram preservados.
As avaliações acadêmicas de 26/11 e a auditoria histórica de 28/11
são históricas; não atribuir seus totais ao estado atual.

### Decisão e próximo passo

**Lote estável no escopo local verificado; liberação ainda condicionada.**
Antes de produção: commit autorizado e árvore adequada à inspeção Verifly do
SHA, CI PostgreSQL 16/Linux, Trivy JAR/imagem com cobertura, smokes Docker
novo/legado, revisão, recuperação comprovada e gates operacionais atendidos.
Não disparar main para testar. Verifly anterior/Doctor não aprova esta árvore.

| Pendência | Responsável / confirmação necessária |
| --- | --- |
| Acesso, backup externo e restauração operacional | Infraestrutura + equipe; ensaio real, duração e alertas de atraso/falha |
| Papéis PostgreSQL e migração separada | Infraestrutura + backend; inventário/grants, fluxos e restore sem privilégio elevado no Java |
| Docker/CI/artefatos de publicação | Equipe; digest aprovado, scans e dois smokes; verificar flag Docker na revisão integrada |
| Compatibilidade de uploads/imagens | Backend + revisão visual; referências do banco antes de excluir qualquer arquivo |
| L14 · etapa extra 10 | Corrigido localmente: generics/literais Java aceitos, SVG real e JavaScript bloqueados nos dois modos, com compilação das fixtures válidas |
| L15 · etapa extra 11 | Mitigado: repositório bare c77e506 independente com fsck aprovado em LOCALAPPDATA/Biblioteca/Recuperacao/historico-c77e506-20261130; package.json divergente preservado separado; original intocado |

A auditoria detalhada de acompanhamento continua **local e ignorada** neste
clone; os guias versionados contêm os contratos e pendências para quem clonar.
Novos achados ordinários recebem etapa posterior; risco significativo deve ser
registrado e priorizado no lote corrente. Próximo ID L16; nove etapas principais
e duas extras. L14 foi corrigido com regressões; L15 tem reconstrução histórica alternativa verificada, sem recuperar o HEAD exato ou aplicar a diferença local. Termo de uso não iniciado.
## Produto e limites de entrega

| Contexto | Implementado | Em planejamento |
| --- | --- | --- |
| Portal público | Início, FAQ, acesso recente, galeria pública, perfil, edição de foto, suporte por e-mail e autenticação central | Transparência completa, convites e criação/aprovação de bibliotecas |
| Galeria | Busca local por nome/cidade/endereço, ordenação, 12 cards/página, modal de detalhes | Distância, agenda de funcionamento e aberto/fechado calculado |
| Administração global | Visão geral, relatórios e logs | Gestão nas abas Usuários, Bibliotecas e Feedback; são placeholders |
| Biblioteca | Catálogo, acervo, circulação, gestão de vínculos, notificações e white label | Evolução da separação institucional e eliminação dos fallbacks legados |

A aba privada não enumera bibliotecas privadas reais. Recursos indisponíveis
não devem simular autorização, horários, localização ou ações concluídas.
“Autenticado” não significa que o e-mail local foi confirmado.

## Mapa do backend

Raiz: [com.library.demo](../../src/main/java/com/library/demo).
Organização por feature; camadas usuais `dominio/aplicacao/persistencia/web`.

| Módulo | Escopo |
| --- | --- |
| `biblioteca` | Instituição, visibilidade, contexto, vínculo e relatório da rede |
| `usuario` | Identidade global, autenticação, foto e gestão |
| `catalogo` | Obra/edição e importação Open Library |
| `acervo` | Registro, exemplar, capa e compatibilidade legada |
| `emprestimo` | Empréstimo, renovação, devolução e atendimento de reserva |
| `reserva` | Solicitação e decisão administrativa |
| `notificacao` | Mensagens, eventos e lembretes agendados |
| `preferencia` | Tema e identidade institucional |
| `integracao` | Referências externas |
| `suporte` | Contato público do portal, validação, limites e adaptador SMTP |
| `observabilidade` | Metadados HTTP, diário privado e consulta |
| `compartilhado` | Exceções e contratos sem importar negócio |
| `configuracao` | Segurança, propriedades, relógio e recursos web |

Referências de classes e suas funções:
[arquitetura para desenvolvedores](../desenvolvedor/arquitetura.md).
Persistência operacional PostgreSQL; `open-in-view=false`;
Flyway comum + variante por vendor; Hibernate apenas valida.

### Limites reais da arquitetura

Entidades usam JPA, alguns serviços dependem diretamente de persistência,
e existem dependências cruzadas. A auditoria por imports explícitos encontrou
o mesmo componente cíclico de sete módulos antes/depois da atualização:
acervo, biblioteca, configuracao, emprestimo, notificacao, reserva e usuario.
Relatórios acrescentaram dependências de biblioteca para circulação.
Observabilidade depende de segurança do usuário e contratos compartilhados,
sem introduzir novo ciclo nesse levantamento.

Isso não mede reflexão nem toda dependência dinâmica. Não afirmar modularidade
somente por existir camadas. Refatorar por caso concreto, com portas/eventos
quando houver benefício; não redesenhar todo o domínio.
`GraficosRelatorioPortal` ainda calcula coordenadas SVG em DTO de aplicação:
candidato a separação futura, sem prioridade sobre correções de segurança.

## Identidade e contexto institucional

- `Usuario`: conta global.
- `VinculoUsuarioBiblioteca`: perfil e estado na instituição.
- `ContextoBibliotecaSessao`: biblioteca selecionada e validada pelo servidor.
- `Usuario.perfil` e biblioteca padrão mantêm compatibilidade; não são a
  arquitetura final desejada.

Cadastro local sempre atribui LEITOR, ignorando papel extra do cliente.
Login/cadastro local ou Google retorna ao portal com `ROLE_PORTAL`, sem
criar vínculo. Google OIDC exige identidade/e-mail verificado; login Google
não equivale a cadastro implícito.

A seleção efetiva usa POST `/bibliotecas/{slug}/acessar`, com CSRF, para
instituição pública/ativa. Visitante passa pelo cadastro/login e volta ao
portal para escolher novamente. GET legado valida/redireciona sem mutar estado.

Primeiro vínculo é LEITOR. Exceção: `ServicoVinculoBiblioteca.perfilInicial`
preserva cargo administrativo legado na biblioteca padrão quando ainda não
há vínculo. Entrar novamente não promove, rebaixa nem reativa vínculo.
Remover essa ponte exige migração/teste, não troca simples de condição.

POST `/bibliotecas/sair` preserva login/Remember-Me, troca cargos por
`ROLE_PORTAL` e conserva o último slug. POST `/logout` encerra a conta global.
Não trocar esses destinos. Administração global usa conta ativa + IDs
operacionais em `PORTAL_ADMIN_IDS`, sem herdar ADMINISTRADOR institucional.

## Gestão, circulação e dados

A gestão institucional lista apenas vínculos daquela biblioteca, inclusive
suspensos. Bibliotecário consulta histórico, envia mensagem e suspende/reativa
vínculos permitidos. Administrador pode alterar perfis, remover vínculo e
reverter alterações permitidas; preservar proteção administrativa e autoalteração.

Remoção é transacional e restrita a usuário + biblioteca: renovações,
empréstimos/reservas encerrados, histórico do alvo e vínculo.
Empréstimo ativo ou reserva pendente/aprovada bloqueia remoção.
Conta, avatar, credenciais, tokens, outras bibliotecas, notificações globais
e registros em que a pessoa atuou sobre outra são preservados.
Revalidar no DELETE; GET prévio não garante ausência de corrida.
Remoção e operações de circulação compartilham bloqueio da conta.

Suspensão local preserva login global, mas impede nova reserva, empréstimo e
renovação. Empréstimo direto ou atendimento de reserva usa disponibilidade
institucional/transação/locks; devolução preserva histórico.
A aba de devoluções filtra `[início do mês, início do próximo)` pela data
real da devolução. Não existe tarefa de apagar histórico todo mês.

Catálogo descreve obra/edição; acervo representa registro e exemplar da
instituição. Não confundir obra compartilhável com autorização sobre exemplar.
`ObraService` em compatibilidade não é sobra removível sem mapa de consumidores.

Foto é da conta global, editada somente pelo portal. Remover upload restaura
Google ou iniciais. Notificações ainda são globais, sem biblioteca_id.


Agendamentos de escala: lembretes selecionam os primeiros 100 elegíveis de cada
tipo por prazo/ID; marcador e notificação confirmam juntos. Não usar offset
sobre fila que encolhe. Expiração busca IDs de instituições por cursor crescente,
100 por consulta, e no máximo 100 reservas por transação REQUIRES_NEW por unidade;
falha não bloqueia o commit das seguintes. A chamada síncrona mantém seu contrato
integral. Limites distribuem trabalho entre ciclos; observar fila/idade dos itens.
Não confundir teste sequencial sem reenvio com garantia multirréplica.
Listagens integrais não podem ser truncadas sem adaptar filtros, totais e
paginação da interface; fetch de coleção deve usar IDs paginados antes do fetch.

## Integrações e prioridades posteriores

Open Library usa hosts fixos, timeout de conexão 3 s/leitura 8 s e intervalo
mínimo padrão 1 s. Google OIDC, fontes e recursos externos têm requisitos
próprios de privacidade e disponibilidade. Libphonenumber não verifica posse.

Grafana Cloud recebeu telemetria **local** pelo Java Agent/Alloy fora do POM.
Isso não confirma integração de produção. Não confundir relatórios de negócio,
diário técnico e observabilidade de infraestrutura.

Após mitigações: teste concorrente do primeiro vínculo, redução dos fallbacks
de contexto, confirmação de e-mail, convites privados, aprovação de bibliotecas,
E2E e avaliação de consultas da galeria (carrega coleção pública; paginação
local não limita a consulta no servidor). Novas features exigem escopo próprio.
