# Contexto, arquitetura e estado

## Checkpoint

**Referência: 27/11/2026 — candidata 0.5.3, sem deploy desta entrega.**
Clone principal: `C:\Pasta_programador\Biblioteca`.
Worktree de preparação: `C:\Pasta_programador\Biblioteca-release-0.5.3`,
branch `release/0.5.3`. Confirmar Git e status ao retomar.

| Referência | Estado verificado |
| --- | --- |
| Produção/base main | `619ab8d134e0d75613699b2d110358d22a9fdbec`, PR #59, versão 0.5.2; o [run 45096650158](https://github.com/Gussi-byte/Biblioteca/actions/runs/45096650158) registra deploy e promoção aprovados. Não é inspeção ao vivo de produção. |
| Base develop | `4a636a02eec4123839fd7e32994874a2d325c3b3`, PR #61; já inclui responsividade e tooltips institucionais, além da correção de expiração integrada pela PR #60. |
| Testes integrados à candidata | `teste/testes` até `6641e4fc789615d2214ed690673b9ecdb2e6e8cf`: reorganização, cobertura e recusa institucional HTTP 403. |
| Versão/schema | POM 0.5.3; Spring Boot 4.1.3; bytecode 26; CI/runtime Temurin 27.0.1.1+4; Flyway V16 inalterado. |

**Autorização desta etapa:** verificar SMTP, diagnosticar riscos relevantes,
atualizar guias, commitar, fazer push e abrir PR para revisão. **Não fazer merge,
deploy ou publicar tag estável sem a revisão solicitada.** Arquivos acadêmicos
locais e o painel independente de testes não integram esta release. Não ler
`Auth.env`; o teste SMTP usou a aplicação já configurada.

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

### Validação local final da candidata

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

**Retomada:** revisar os commits e a PR de release → develop; depois preparar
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
