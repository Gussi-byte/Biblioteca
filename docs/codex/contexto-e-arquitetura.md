# Contexto, arquitetura e estado

## Checkpoint

**Referência: 16/11/2026.** Conferir Git e infraestrutura antes de retomar.

| Dimensão | Estado comprovado |
| --- | --- |
| Versão / schema | `pom.xml`: 0.5.0; Flyway V15; nenhuma migration nova neste lote |
| Base local | `a5dee65311639b41fd544fda5f56f86131dfba9d`, merge da PR #56 |
| Branch de trabalho | `fix/mitigacoes-auditoria`, commits preparados para PR de develop |
| Último deploy comprovado | [Actions 43523022587](https://github.com/Gussi-byte/Biblioteca/actions/runs/43523022587), 13/11, release 0.5.0 |
| Imagem desse deploy | `ghcr.io/gussi-byte/biblioteca@sha256:b4458432ce46b437104f6c784392ff315944ca095120b53e7b39de2b39a034b4` |
| Escopo atual | Fechar mitigações/documentação, commitar e preparar PR para develop; sem merge em main ou release nesta etapa |

**Publicado na 0.5.0:** central administrativa global, relatórios agregados,
diário técnico interno, autorização global e compatibilidade dos volumes
corrigida nas PRs #55/#56.

**Lote validado localmente, em preparação para integração; ainda não publicado:**

- Serialização de produção/retenção, cancelamento de validações de PR
  substituídas, verificação do SHA de main e fingerprint SSH obrigatória.
- Retenção preservando os três dumps não vazios mais recentes.
- HTTP de prontidão com documento completo; tags estáveis promovidas em job
  posterior ao deploy saudável.
- Saúde do diário limitada ao próprio appender, avisos de perda/janela parcial.
- Endpoint leve de série e teste de orquestração dos logs.
- Identidade reutilizada somente durante leitura administrativa na mesma
  requisição, sem cache de sessão ou de permissões.
- Correção dos warnings de varargs Mockito no teste de identidade.
- Consolidação documental em cinco guias por público.

O lote está dividido em commits: `3936944` (CI/deploy/retenção), `6fbace8`
(saúde e consultas dos logs), `012faba` (identidade por requisição) e um commit
documental. Nenhuma versão, tag ou migration nova. O PR também reintegra em
develop o fechamento da 0.5.0 e os patches operacionais já presentes em main;
isso não autoriza publicar novamente ou avançar para main.

**Evidências locais de 15/11, anteriores à consolidação documental:**

| Verificação | Resultado |
| --- | --- |
| Maven `clean verify` | 369 testes contabilizados; zero falhas/erros; um skip PostgreSQL |
| Reexecução após ajuste dos warnings | 9 testes de `IdentidadePorRequisicaoTest` aprovados |
| JavaScript | 124 aprovados |
| CSS | 14 bundles aprovados |
| Proteções dos workflows | 10 aprovados; um skip Windows de links simbólicos |
| Integridade Repository | 767 arquivos verificados antes da consolidação dos MDs |
| npm audit / Trivy em 15/11 | Zero vulnerabilidades npm; zero HIGH/CRITICAL no JAR e na reavaliação do inventário publicado |

São resultados datados do lote; não foram reexecutados integralmente apenas
para reescrever os documentos. O smoke Docker/Linux, PostgreSQL real e CI das
mitigações continuam pendentes. Não houve teste de carga, DAST ou comprovação
de CPU/RAM/latência de produção. Maven local usou JDK 27; alvo e CI usam 26.

Consolidação documental: cinco guias por público; 72 links locais/âncoras e
opções do modelo de ambiente conferidos; barreira Repository aprovada em
766 arquivos. Hashes de 754 arquivos fora dos documentos/README preservados.
Essa validação textual não representa nova execução de testes da aplicação.

**Validação direcionada em 16/11, independente de SSH:** 47 testes Java
aprovados, sem falhas/erros/skips: DiarioOperacionalTest, PainelLogsServiceTest,
RelatorioPortalHttpTest, InjectionSecurityTest, IdentidadePorRequisicaoTest e
os dois testes de cookies. Proteções dos workflows: dez aprovadas e um skip
de symlink no Windows. Actionlint, ShellCheck (warning ou superior) e sintaxe
Bash dos quatro scripts de proteção passaram, usando ferramentas já disponíveis.
São testes isolados com dados sintéticos; não reavaliam produção ou todo o
sistema. Nenhuma dependência instalada e nenhum acesso remoto neste lote.

Pré-commit em 16/11: os 124 testes JavaScript e os 14 bundles CSS foram
novamente aprovados. A inspeção Verifly e o CI do SHA final devem ser
consultados nos seus resultados próprios; não presumir aprovação neste texto.

**Retomada, em ordem:**

1. Revisar o diff completo, inclusive arquivos novos, e separar lotes coerentes.
2. Commits e preparação do PR foram autorizados em 16/11; executar Verifly no
   SHA final, mantendo a worktree limpa. Merge e release não estão autorizados.
3. Com push/PR autorizados, validar CI Linux/PostgreSQL e, no PR para main,
   scan e dois smokes Docker. Esses caminhos não precisam de fingerprint SSH.
   Docker não está disponível nesta sessão local; não marcar esses smokes como
   executados. Corrigir falhas sem retirar gates ou flexibilizar permissões.
4. Em paralelo, confirmar `SERVER_FINGERPRINT` com a infraestrutura e seu
   cadastro no GitHub. Em 16/11, o usuário ainda aguardava esse dado do colega.
   É identidade pública do host, não a chave privada pessoal do colega.
   Ausência bloqueia publicação/acesso remoto, não testes e revisão de PR.
5. Integrar conforme revisão/autorização, considerando que main dispara deploy.
   Não integrar em main para testar contornando a fingerprint. Sincronizar os
   patches de main de volta em develop e feature/multibiblioteca antes de
   excluir temporárias.
6. Publicação e alterações operacionais dependem do fluxo e das pendências
   descritas em [workflow](workflow-qualidade-git.md) e
   [segurança](seguranca-e-recuperacao.md).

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
