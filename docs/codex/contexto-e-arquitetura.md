# Contexto, arquitetura e estado

## Checkpoint

**04/12/2026 — produção 0.5.3; PR #69 integrada em develop; pacote candidato 0.5.4 em preparação para main.**
A liberação anterior foi concluída. A coleta real de Engajamento foi autorizada
para desenvolvimento local. Termos de Uso continuam como protótipo visual,
sem persistência/validação do aceite ou notificação automática de versão.
PR #69 revisada pelo usuário e integrada em develop em 04/12. Preparação da
release 0.5.4 autorizada; main exige uma aprovação registrada de colaborador
na PR de release, além do CI. Tag e GitHub Release só após deploy aprovado.

### Git, versão e publicação

| Estado | Referência conferida |
| --- | --- |
| Clone ativo | `C:\Pasta_programador\Biblioteca` |
| Integração atual | PR #69, oito commits da feature; merge em develop `b9ebe35c053b222a02eb98d9efcecc9810b41b71` |
| Preparação da release | Branch `release/0.5.4` a partir de develop; POM 0.5.4, Flyway V18; main/produção ainda na 0.5.3 |
| Branches após a liberação | main, develop e feature/multibiblioteca sincronizadas no SHA acima; consultar refs antes de operar |
| Produção e release | 0.5.3, PR #68 integrada; tag/release `v0.5.3` no mesmo commit |
| Runtime | Spring Boot 4.1.3; bytecode Java 26; imagem/CI Temurin 27.0.1.1+4 |
| Correção de OpenSSL | `a31303a`: libcrypto3, libssl3 e openssl no mínimo 3.5.9-r2, conforme gate Docker documentado no workflow; a candidata 0.5.4 eleva OpenSSL para 3.5.10-r0 e BusyBox para 1.37.0-r32 após o scan da PR #70 |
| CI e deploy anteriores | CI `46689738821`, diagnóstico SSH `46686697027`, implantação `46692033005` aprovados |
| Imagem liberada | `ghcr.io/gussi-byte/biblioteca@sha256:0da598e0a46956d307d0c7e0e5ebdd50798bea97350c2976c728b72a05f8bd40` |

Na liberação anterior, scan SO/JAR sem HIGH/CRITICAL e resposta HTTP completa
em /portal, /portal/bibliotecas e /portal/suporte. Essas evidências não aprovam
a árvore atual. Último Verifly da release: `20261201T161509Z-69b2d8fa`, para
a31303a; 548 casos Java, 546 aprovados/dois ignorados, 200 JavaScript.
Repositório tornado privado pelo usuário. Não mudar visibilidade ou regras.
Ngrok encerrado. Auth.env não deve ser aberto, analisado ou versionado.

### Incremento atual: Termos de Uso

- Cadastro: checkbox demonstrativo desmarcado entre confirmar senha e criar
  conta; não obrigatório, sem name e sem envio no payload.
- FAQ: acesso à mesma minuta na pergunta sobre proteção de dados.
- Metadados: fontes de 1rem; UEG somente como vínculo acadêmico; vigência
  “Em análise para 2027”. Demais dados indefinidos marcados “Em análise”.
  Box de rascunho removido pelo usuário; descrição acessível ligada à versão.
- Fragmento compartilhado com vinte tópicos do texto fornecido; versão 0.1,
  data da minuta e pendências visíveis. Revisão textual: 90 cláusulas principais, treze definições e nove referências com
  numeração 1.1, 1.2 etc., sem marcadores entre chaves. A introdução explica
  a manifestação de aceite e distingue a demonstração de assinatura contratual.
  Não é termo oficial nem certificação.
- Dialog nativo com foco, Escape, leitura por tópicos e temas claro/escuro.
  Sem JS, o documento continua na página. Nenhuma biblioteca recebe white label
  novo ou alteração de permissões.
- Nenhuma migration, rota/API ou dependência adicionada. Cadastro Google e
  local preservados; nenhum aceite é persistido em banco ou navegador.
- Futuro: revisão institucional/jurídica, dados do responsável, canais,
  privacidade/retenção, publicação versionada, aceites local/OAuth/contas
  existentes e distinção entre aviso editorial e novo aceite material.

Contrato completo no [guia frontend](frontend-e-pipeline.md#termos-de-uso-escopo-visual-de-01122026).
O plano de validação fornecido é referência de evolução, não prova de recursos
já entregues. A minuta descreve condições propostas; não afirmar que todos
os seus procedimentos já são executados pelo sistema.

### Incremento atual: Engajamento — refinamento de 03/12/2026

- Escopo: contas autenticadas, com ou sem vínculo institucional; visualizações
  públicas somente agregadas. Detalhes por 30 dias, totais por 90 dias;
  logs técnicos permanecem separados, com retenção de sete dias.
- Pacote próprio por feature, com domínio, aplicação, persistência, web e
  configuração. ColetaEngajamentoService concentra habilitação, pausa e
  tratamento de indisponibilidade; o adaptador HTTP mantém identidade e
  deduplicação, sem importar persistência. Reserva/empréstimo não importam
  Engajamento. O interceptor observa a reserva própria concluída; essa
  integração unilateral permanece explícita e coberta por teste de arquitetura.
- V17/V18 aditivas e imutáveis neste refinamento. JDBC com escrita atômica,
  índices, seis SELECTs por consulta de sete dias e descarte em lotes de até
  mil visitas e mil agregados por tabela a cada cinco minutos/inicialização.
  Atrasos têm indicador; o lote limita trabalho, não garante teto absoluto de
  espaço quando a entrada supera a capacidade de limpeza.
- Fuso America/Sao_Paulo; semana de cadastros domingo–sábado. Abas da mesma
  sessão compartilham visita; sinais aceitos em menos de 25 segundos não
  repetem a transação de atividade. Conta esperada, autenticação e CSRF
  continuam validados. Duração usa relógio do servidor e atividade com foco,
  sem somar abas inativas; o mapa usa picos amostrados a cada 30 segundos.
- Funil começa em visita autenticada, inclusive sessão existente/remember-me,
  e exige galeria → biblioteca → reserva própria concluída em ordem. Não
  apresenta recarregamento como login novo. Entradas gerais independem da
  galeria; retorno mede contas com mais de uma visita, não pessoas únicas ou
  satisfação. Faixas de referência continuam provisórias.
- Painel exige autorização global e no-store; atividade exige conta ativa,
  CSRF e conta esperada. Corpo de atividade limitado a 1 KiB antes do JSON,
  inclusive sem Content-Length. CorpoHttpLimitado também é usado pelo suporte,
  preservando seus 32 KiB e resposta 400. Sem IP, e-mail, conteúdo de formulário,
  token, query string ou URL livre nos agregados; catálogo de páginas fechado.
- Falhas DAO/transacionais pausam novas gravações por 30 segundos, sem quebrar
  página ou reserva já concluída. Atividade indisponível responde 503 sanitizado
  para o backoff do cliente; desativação/conflito responde 409. Logout simultâneo
  não gera 500. Não há fila durável: medições podem ser perdidas. Consulta e
  limpeza não dependem dessa pausa. Amostragem recria controle ausente sem
  sobrescrever o início original nem executar INSERT em cada ciclo saudável.
- JDBC tem timeout de três segundos; gravações, quatro segundos. Isso não
  limita a primeira espera por conexão nem isola o pool compartilhado. Há
  redução de tentativas repetidas, não garantia de latência sob indisponibilidade
  ou carga. Pausa/deduplicação em memória são locais à instância/sessão;
  expansão para múltiplas réplicas exige avaliação específica.
- Removido accessor sem consumidores e substituídos SELECTs integrais por
  colunas explícitas. Nenhuma dependência Maven/npm adicionada; regras de negócio,
  migrations e visual aprovado preservados neste refinamento.
- UI consulta dados reais; exemplos ficam em fixtures. Sincronizar atualiza a
  seção ativa, preserva janela/rolagem e repete a animação compartilhada;
  filtros/setas não repetem o efeito. Respeita movimento reduzido. Mobile até
  40rem usa textos curtos e mapa rolável com coluna Dia fixa. Sem medições:
  aviso claro centralizado e células visuais zero; null continua distinguível
  no contrato/dica acessível. Início/fuso não aparecem como aviso permanente.
- ENGAJAMENTO_HABILITADO, padrão true, desliga coleta após reinício, mantendo
  descarte. Workflow local preparado para V18 e backup pré-migration.
  POM da candidata atualizado para 0.5.4. CI da PR #69 aprovado; nenhum
  acesso/migration operacional ou deploy foi realizado neste incremento.

Validação local do refinamento:

| Verificação | Evidência e limite |
| --- | --- |
| Java, consolidação final | 597 casos em 106 classes: 595 aprovados, dois ignorados, zero falhas/erros nos XML finais por classe |
| Procedimento Java | Suíte completa em cópia isolada; ResourceIntegrityTest repetido (8/8) após copiar o Dockerfile omitido no preparo do ensaio. Não foi uma única execução integral verde |
| Casos ignorados | FlywayPostgresIntegrationTest e RetencaoDiarioOperacionalTest condicionais; nenhum caso novo de Engajamento ignorado na matriz PostgreSQL dirigida |
| Ensaios dirigidos | 66 casos de integração/arquitetura/suporte, 17 unitários do refinamento e última execução HTTP com dez casos; sobrepõem a suíte, não somar |
| JavaScript | 256 testes aprovados; contratos e UI existentes, sem medir navegador ou cobertura acadêmica |
| Banco | H2 e PostgreSQL 18.6 efêmero: upgrade V16→V18, transações/rollback, concorrência, retenção, lotes e fuso; PostgreSQL 16 operacional ainda depende de CI/runtime |
| Visual aprovado, etapa anterior | Chrome isolado: nove larguras de 320 a 1366 px nos dois temas, repetição dirigida e impressão; API sintética. Nenhuma nova alteração visual neste refinamento |
| Integridade | Evidência fora do Git; Auth.env e banco operacional não consultados, JaCoCo acadêmico preservado; PostgreSQL efêmero encerrado |

Evidência atual: %TEMP%\biblioteca-refino-engajamento-b94cf6ae,
com logs, cópia de fontes, Surefire e resumo-surefire-final.json. O resumo
explica a consolidação após a repetição de ResourceIntegrityTest.
Evidência anterior de UI/SQL: %TEMP%\biblioteca-engajamento-real-5779aa32.

Ensaio SQL anterior ao refinamento: 100 mil contas sintéticas, dez mil visitas
e 36.720 linhas agregadas (90 dias); seis SELECTs somaram 3,989 ms em uma
execução local. Cinco tabelas com índices: 6.438.912 bytes (~6,14 MiB), sem
índice de usuarios, WAL ou backups. Fonte: medicao-sintetica.sql/log da
evidência anterior. Não é comparação antes/depois, teste HTTP/carga ou
validação de capacidade da nova coleta em produção.

Consolidação local autorizada em 03/12: commits separados de Termos/identidade
(fc5c0b4), componentes administrativos (4c9e39a), coleta e schema (898525e),
painel real (adea951) e controle operacional de deploy (8af038c), seguidos
deste checkpoint em commit documental próprio. Hooks de integridade ativos.
Edições manuais de README.md e package-info.java da raiz e exclusão local de
CHANGELOG.md preservadas no clone original; não são parte do lote. O erro
local de .gitattributes foi corrigido para voltar ao conteúdo já versionado.
Versão e changelog da release são preparados em clone separado.

Correção de 04/12: 02980b5 troca Long::sum por computeIfPresent na soma de
páginas, removendo a origem dos dois avisos de nulabilidade do editor.
Compilação e dez testes HTTP aprovados em cópia isolada, sem alterar o JaCoCo
acadêmico. Evidência: warning-null-safety-20261204.log na pasta do refinamento.

Validação final da PR #69 no SHA b799315: adaptador oficial Verifly aprovado
em clone limpo, sem backup; 597 casos Java, 586 aprovados e 11 condicionais
ignorados (nove variantes PostgreSQL de Engajamento, um PostgreSQL opt-in e
um teste de retenção condicionado ao ambiente). JavaScript: 256 aprovados.
CI [47374916768](https://github.com/Gussi-byte/Biblioteca/actions/runs/47374916768)
aprovado, incluindo PostgreSQL 16/Linux, proteções, npm e scan do JAR.
Evidência local: %TEMP%\biblioteca-pr-054-b14488ff/verifly-result.json.

Próximo checkpoint: PR da release para main com CI, scan e smokes Docker
novo/legado. A proteção de main exige uma revisão registrada; a aprovação da
PR #69 não dispensa esse gate. Depois do merge aprovado, acompanhar deploy e
promoção do digest. Criar v0.5.4 e GitHub Release somente no SHA implantado;
preservar v0.5.3 e evitar publicar antecipadamente como versão estável.
Persistência de aceite dos Termos de Uso permanece em lote futuro separado.

### Validação do protótipo de Termos de Uso

| Verificação | Resultado e limite |
| --- | --- |
| Lightning CSS | build e check dos quinze bundles aprovados; somente portal/cadastro incorporam o componente |
| JavaScript | 205 testes aprovados, incluindo cinco novos do componente de leitura; Node não é navegador |
| Java | 50 testes aprovados em PortalRenderingHttpTest, FrontendArchitectureTest, ResourceIntegrityTest e PackageArchitectureTest; H2 isolado, sem importar Auth.env; não é a suíte Java completa |
| Navegador | Chrome headless, 320/375/390/768/1024/1366 px, claro/escuro; 12 combinações sem corte lateral; fechar/Escape e retorno do foco conferidos |
| Limite visual | Página sintética com fragmento/CSS/JS reais; não certifica leitor de tela, Safari/iOS ou cadastro E2E; revisão visual do usuário pendente |

Revisão de metadados em 02/12: seis testes HTTP e cinco JS do modal aprovados;
CSS recompilado/verificado e doze combinações no Chrome conferidas, incluindo
fontes de 16px e referência ARIA existente. Evidência em
`%TEMP%\biblioteca-termos-metadados-7de48ac4`, fora do Git.

Os relatórios acadêmicos anteriores não devem ser substituídos nem somados
a esta execução dirigida. Evidência temporária desta etapa em
`%TEMP%\biblioteca-termos-redacao-4250c6a0` (revisão textual) e
`%TEMP%\biblioteca-termos-da90ca1a` (protótipo inicial), fora do Git. Evidências da release anterior
em `%LOCALAPPDATA%\Biblioteca\Evidencias\release-053-20261201-849a49fc`.

### Próximo passo e riscos preservados

Revisão humana da integração de Engajamento; persistência/validação dos aceites
somente em lote posterior definido. PR #69 aprovada e integrada; preparação da release autorizada. A PR de main
ainda exige revisão registrada e todos os gates de publicação. Preservar stash e arquivos acadêmicos.

A auditoria anterior concluiu os lotes locais principais e duas extras:
barreira Java corrigida; reconstrução histórica bare independente verificada,
sem recuperar o HEAD exato da cópia danificada nem aplicar sua diferença local.
O original permanece intocado. Auditoria de acompanhamento continua local e
ignorada, não adicionar ao índice.

Backup externo/restore operacional e papéis PostgreSQL separados ainda exigem
infraestrutura e evidência real; deploy aprovado não encerra essas pendências.
Os ensaios anteriores de escala, SQL, imagens e build são evidências históricas
de 30/11, não medições de capacidade ou benchmark de produção deste incremento.

## Produto e limites de entrega

| Contexto | Implementado | Em planejamento |
| --- | --- | --- |
| Portal público | Início, FAQ, acesso recente, galeria pública, perfil, edição de foto, suporte por e-mail e autenticação central | Transparência completa, convites e criação/aprovação de bibliotecas |
| Galeria | Busca local por nome/cidade/endereço, ordenação, 12 cards/página, modal de detalhes | Distância, agenda de funcionamento e aberto/fechado calculado |
| Administração global | Visão geral, relatórios e logs; Engajamento real em validação local | Gestão nas abas Usuários/Bibliotecas |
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
| `engajamento` | Coleta limitada, agregados de uso, retenção e painel global |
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
