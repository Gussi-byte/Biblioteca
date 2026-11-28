# Contexto, arquitetura e estado

## Checkpoint

**Referência: 28/11/2026 — três lotes da auditoria commitados localmente na release 0.5.3.**

Repositório principal preservado: `C:\Pasta_programador\Biblioteca` (branch
`teste/testes`, `6641e4f`, com alterações anteriores). As correções desta auditoria
estão na branch `release/0.5.3`, sobre a base
`ae16a491eacbf5668222334d73e2fa58e60dcf62` (main/PR #63, candidata 0.5.3).

As worktrees `Biblioteca-auditoria-qualidade` e
`Biblioteca-release-0.5.3` são cópias temporárias. Sua remoção foi autorizada
após conferir os commits, árvore limpa e arquivos ignorados regeneráveis.
Confirmar a lista com `git worktree list` ao retomar. Não forçar checkout ou
descartar mudanças da pasta principal para acessar a release.

- Produção: última referência confirmada 0.5.2; a candidata 0.5.3 não teve deploy
  comprovado. SSH permanece pendente da infraestrutura; ngrok foi encerrado pelo usuário.
- Primeiro lote: consulta N+1 das opções de empréstimo, CSS sem consumidor,
  normalização/avatares JS duplicados e versão do README.
- Segundo lote: histórico de usuários separado dos comandos, regra de reversão
  compartilhada, testes de recusas e consultas limitadas. Contratos HTTP,
  transações de escrita, migrations e dependências preservados.
- Terceiro lote: apresentação/polling de notificações separados, inicialização única,
  proteção contra respostas obsoletas e destinos normalizados para outra origem.
- Regressão completa da segunda etapa: 529 Java aprovados/98 suítes, sem falhas ou ignorados; 58 casos de
  cinco suítes opt-in no PostgreSQL descartável 18.6, demais em H2/mocks.
  Terceiro lote: 199 Node, 44 Java de arquitetura/recursos, 15 bundles e 14
  execuções Edge em fixture sintética. DOM/estilos equivalentes em 4 combinações.
- JaCoCo: linhas 5.548/6.289 (88,22%); ramos 1.646/2.543 (64,73%).
  Resultados locais não equivalem ao CI, Verifly ou produção.
- POM 0.5.3; Boot 4.1.3; migrations publicadas inalteradas. Não ler `Auth.env`.
  Não copiar credenciais nem modificar arquivos acadêmicos/árvore principal.

**Autorização atual:** commits locais na `release/0.5.3` e remoção das duas
worktrees temporárias após verificação. Não houve push, PR, merge, publicação
de tag/release ou deploy desta auditoria. Para revisar commits, achados,
evidências, limites e reversão, ler a [auditoria](auditoria-tecnica-2026-11-28.md).

**Próximo passo:** revisar os commits locais da `release/0.5.3`, sem misturá-los
com as alterações preexistentes da pasta principal. Continuam pendentes as fronteiras entre
features, composição/caixa no backend de notificações, OpenLibrary, componentes
JS de empréstimos/avatar e paginação integral de outras
listagens. Tratamento de proxy/origem exige coordenação com infraestrutura.
Não aceitar cabeçalhos encaminhados arbitrários nem reduzir as proteções.

O conteúdo abaixo preserva os contratos e evidências da preparação anterior da
candidata; suas contagens históricas não substituem a regressão desta auditoria.
### Conteúdo e diagnóstico da candidata

- Suporte público em GET `/portal/suporte` e POST `/api/portal/suporte`.
  Remetente/destinatário fixos, Reply-To informado pelo visitante, texto simples,
  protocolo somente após aceitação SMTP. Não grava mensagens no banco.
- Validação de campos, mensagem 40–3000 caracteres, corpo JSON até 32 KiB,
  CSRF, limites locais por origem/global, dois envios simultâneos e timeouts.
  Destino não é escolhido pelo formulário; não há anexos nem URL remota arbitrária.
- Ajuste de privacidade: `SuporteRequest.toString()` omite os dados do contato,
  inclusive quando o conversor HTTP é registrado em DEBUG.
- Workflow repassa SUPORTE_* por ambiente; configuração incompleta ou TLS inválido
  interrompe o deploy antes da troca. O smoke inclui a página de suporte.
- Tema consistente em suporte/início/galeria/login/cadastro. Preferência da conta
  chega pelo servidor; visitante relê armazenamento ao restaurar histórico.
  O ícone de tema é desenhado desde o bootstrap, inerte até os handlers prontos,
  preservando espaço e comportamento sem JS.
- SMACSS/ITCSS/BEM, módulos ES e separação Java por feature preservados.
  SMTP é adaptador de uma porta da aplicação; não há dependência do compartilhado
  para suporte. Nenhuma migration ou alteração de cargos foi necessária.
- Dependência nova de produção: `spring-boot-starter-mail`, gerenciada pelo Boot.
  Frontend continua só com Lightning CSS como dependência de build.

### Evidências e limites

SMTP real: resposta 200, protocolo
`3c211541-882a-478c-a8b7-063de158eb18`; **recebimento confirmado pelo usuário**.
Os quatro secrets de suporte foram conferidos apenas pelos nomes no GitHub.
Valores e autenticação SMTP de produção não foram consultados/testados.

Resultados finais de CI e inspeção Verifly pertencem ao SHA da PR.
Uma validação antes do commit ou de outra revisão não constitui aprovação.
Os números acadêmicos de 26/11 (485 Java/168 Node) são históricos, anteriores
à feature de suporte, e não devem ser substituídos por estes resultados.

### Validação local anterior da candidata

Execução limpa `mvnw.cmd -B -ntp clean verify`: **505 testes Java em 96 suítes,
zero falhas/erros/ignorados**, em 1 min 45 s no ambiente desta tarefa.
PostgreSQL descartável local **18**, H2 conforme a suíte; CI usa PostgreSQL **16**
e precisa comprovar esse ambiente separadamente. Java local Oracle 27.0.1.1;
não substitui a conferência Temurin do CI/imagem.

- Node: **176 testes aprovados**, sem ignorados.
- CSS: **15 bundles** compilados/verificados; `npm audit --audit-level=high`
  sem achados na consulta desta preparação.
- Scripts de workflow/integridade: 23 aprovados e um caso de symlink condicionado
  à permissão no Windows; esse caso deve executar no CI Linux.
- JaCoCo: linhas 5496/6280 (**87,52%**), ramificações 1622/2549 (**63,63%**).
  Cobertura não comprova ausência de vulnerabilidades, carga ou todos os fluxos.
- JAR local: **81.574.641 bytes**; seis bibliotecas do transporte/integração de
  correio inventariadas (~1,03 MB no total). Sem nova dependência JS de runtime.
  Não há benchmark equivalente para atribuir mudança de CPU/RAM/latência.
- Edge com módulo de tema atrasado: **24 combinações** de quatro páginas e seis
  larguras (360, 390, 768, 1024, 1366, 1920), sem deslocamento dos controles,
  ícone inicial inerte e ativação posterior; sem erros JavaScript.
  Revisões anteriores de suporte cobriram 34 combinações de largura/tema;
  não equivalem a dispositivos físicos ou teste de produção.

**Fluxo de publicação da candidata, após autorização específica:** revisar os commits e a PR de release → develop; depois preparar
develop → main, verificar imagem/digest, smokes e aprovação de deploy. Publicar
`v0.5.3`/GitHub Release somente no SHA de main aprovado e implantado; preservar
`v0.5.2`. Nenhuma tag estável foi movida nesta preparação.

**Pendências conhecidas, fora deste deploy:** identidade SSH sem pinning por
decisão anterior; restrição da origem/Cloudflare depende da infraestrutura;
limites de sessão, tentativas e diário são por instância; sem coleta Grafana de
produção comprovada. Limite SMTP pelo peer pode agrupar visitantes de um mesmo
proxy. Convites, confirmação de e-mail local, criação/aprovação de bibliotecas,
paginação remota da galeria e carga/concorrência mais ampla continuam planejados.
Não declarar esses riscos sanados pela aprovação de testes.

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
