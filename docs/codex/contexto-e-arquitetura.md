# Contexto, arquitetura e estado

## Checkpoint

**Referência: 23/11/2026.** Repositório ativo: `C:\Pasta_programador\Biblioteca`.
Confirmar branch, SHA, worktree e remoto ao retomar.

**Base:** `619ab8d134e0d75613699b2d110358d22a9fdbec`, merge da PR #59.
`main`, `develop` e `feature/multibiblioteca` remotas estavam nessa base na
conferência desta entrega. Branch de trabalho: `fix/expiracao-multibiblioteca`.
Código 0.5.2, Spring Boot 4.1.3, schema V16; este lote não muda versão,
migrations, dependências, CSS/HTML ou workflows.

O [pipeline de main 45096650158](https://github.com/Gussi-byte/Biblioteca/actions/runs/45096650158)
concluiu testes, build, deploy e promoção com sucesso na base acima.
Isso substitui o antigo checkpoint de hotfix pendente; não é inspeção ao vivo
do servidor nem aprovação das alterações posteriores desta branch.

**Escopo autorizado desta entrega:** commits, checkpoint e push da branch de
correções. PR, merge em develop/main, nova release e deploy exigem continuidade
do fluxo de revisão. O relatório acadêmico local não integra estes commits.

| Commit | Alteração e contrato preservado |
| --- | --- |
| `5f95d99` | Expiração em bibliotecas ativas públicas e privadas, transação independente por biblioteca; ordem de bloqueios de criação e cancelamento/retirada |
| `b751a78` | Contagens agrupadas da galeria e carregamento das relações necessárias à fila de empréstimos; isolamento institucional preservado |
| `188755e` | Paginação e filtros da gestão de usuários no servidor; consulta separada dos comandos, DTO e autorização compartilhados |
| `b940a85` | Remove configuração duplicada da política de rotação do diário; persistência e tratamento de falhas preservados |

**API de usuários:** GET `/api/gestao/usuarios` recebe `pagina` iniciada em zero,
`tamanho` (padrão 10, máximo 15), `busca`, `perfil` e `status`.
Retorna `{itens, pagina, tamanho, totalItens, totalPaginas, resumo}`.
Backend e consumidor ES devem ser publicados juntos: a resposta deixou de ser
um array. Filtros precedem o limite SQL; resumo cobre todos os vínculos locais,
independentemente da página/filtros. Biblioteca é resolvida no servidor.
Busca até 120 caracteres, parâmetros validados, curingas literais escapados,
ordenação por nome/ID e reajuste após remover o último item de uma página.
O cliente cancela consultas antigas e impede respostas atrasadas de substituir
a pesquisa atual. A função SQL translate usa cast explícito para String,
preservando busca com acentos e evitando a sintaxe rejeitada pelo editor.

**Evidências locais:** cópias temporárias e dados sintéticos, sem Auth.env, banco
real ou uploads. JDK local Oracle 27.0.1.1; bytecode permanece 26.

- `mvnw.cmd -B -ntp clean verify`: 424 testes Java, zero falhas/erros/ignorados;
  paginação, concorrência e Flyway exercitados em PostgreSQL descartável 18.6.
- Após o ajuste sintático final do HQL/import: 22 testes dirigidos em H2 e
  16 em PostgreSQL aprovados. Parser HQL do Spring Data JPA também aceitou a consulta.
- `npm.cmd run test:js`: 144 aprovados; 14 bundles CSS compilados e verificados.
- Paginação: 23 usuários em páginas 10/10/3, ordenação, acentos, filtros,
  curingas, exclusão, isolamento, credenciais ausentes do DTO e parâmetros inválidos.
- PostgreSQL revelou deadlock entre cancelamento e retirada. O cancelamento
  passou a bloquear a reserva antes de alterá-la. O teste repete a disputa cinco
  vezes e não aceita deadlocks/timeouts como conflitos de negócio normais.
- SQL em amostras equivalentes: galeria 8 → 2 consultas; fila de empréstimos
  31 → 3. Aumentar a amostra não fez o número de consultas crescer por item.
  São contagens de SQL, não comparação de latência, CPU ou carga de produção.
- Barreira Repository: 823 arquivos aprovados; Staged aprovado em cada commit.
  PostgreSQL de teste desligado e credenciais temporárias removidas.

**Verifly/publicação:** inspecionar o SHA final em checkout limpo, preservar o
resultado JSON do adaptador fora do Git e conferir o mesmo SHA após o push.
Usar checkout isolado quando houver documentos locais não versionados; não
ocultar arquivos, relaxar gates ou gerar backup para liberar a inspeção.
Aprovação do adaptador não equivale a uma aprovação persistida pelo dashboard.

**Retomada:** revisar visualmente a gestão paginada e preparar PR para develop
quando autorizado. A galeria e as filas que combinam reservas/renovações ainda
precisam de paginação no servidor; avaliar tamanho de dados, ordenação e contadores.
Continuam pendentes a confirmação do primeiro vínculo concorrente, revisão dos
fallbacks de contexto e testes mais amplos de bloqueios/carga no PostgreSQL.
A correção de uma disputa não certifica ausência de todas as disputas.

**Limites mantidos:** sessões, proteção de tentativas e diário dependem da
instância; abas compartilham seleção institucional, com proteção de página antiga.
O pentest de acesso direto à origem depende da infraestrutura. Pinning SSH
foi retirado por decisão do usuário; o risco de identidade do host permanece.
Grafana comprovou ingestão local, não integração de produção. Confirmação de
e-mail, convites privados e criação/aprovação de bibliotecas seguem planejados.
Contratos e riscos permanentes ficam em [segurança](seguranca-e-recuperacao.md)
e [workflow](workflow-qualidade-git.md).

## Produto e limites de entrega

| Contexto | Implementado | Em planejamento |
| --- | --- | --- |
| Portal público | Início, FAQ, acesso recente, galeria pública, perfil, edição de foto e autenticação central | Transparência completa, convites e criação/aprovação de bibliotecas |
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
