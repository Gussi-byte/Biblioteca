# Arquitetura e funcionamento

## Dois ambientes, uma aplicação

O **portal** reúne a conta central, login, galeria e administração global.
Cada **biblioteca** tem acervo, circulação, vínculos e tema institucional.

O backend é um monólito organizado por funcionalidades, com referências de DDD.
Existem dependências cruzadas e entidades JPA; não é DDD puro nem microserviços.
Versões e dependências estão em [pom.xml](../../pom.xml) e
[package.json](../../package.json).

## Onde encontrar as responsabilidades

Pacotes em [com.library.demo](../../src/main/java/com/library/demo):

| Pacote | Responsabilidade |
| --- | --- |
| `biblioteca` | Instituições, portal, contexto, vínculo e relatório da rede |
| `usuario` | Conta global, autenticação, foto e gestão de usuários |
| `catalogo` / `acervo` | Obras/edições; registros e exemplares por instituição |
| `emprestimo` / `reserva` | Empréstimos, devoluções, renovações e reservas |
| `notificacao` | Mensagens e lembretes |
| `preferencia` / `integracao` | White label e referências externas |
| `suporte` | Contato com a equipe do portal por SMTP; sem gravar mensagens no banco |
| `observabilidade` | Registro HTTP, diário privado e painel técnico |
| `engajamento` | Visitas autenticadas, totais públicos e indicadores de uso com expiração |
| `compartilhado` / `configuracao` | Contratos transversais e configuração |

Dentro da funcionalidade, `web` recebe HTTP, `aplicacao` coordena o caso de
uso, `dominio` representa regras/entidades e `persistencia` consulta ou grava.
Não crie uma camada apenas para preencher essa estrutura.

## Classes para começar a leitura

| Classe | O que faz |
| --- | --- |
| [UsuarioService](../../src/main/java/com/library/demo/usuario/aplicacao/UsuarioService.java) | Cadastro e operações da conta |
| [GestaoUsuarioService](../../src/main/java/com/library/demo/usuario/aplicacao/GestaoUsuarioService.java) | Comandos do vínculo; fachada compatível para o histórico |
| [ConsultaGestaoUsuariosService](../../src/main/java/com/library/demo/usuario/aplicacao/ConsultaGestaoUsuariosService.java) | Busca, filtros, paginação e contadores dos usuários da biblioteca |
| [ConsultaHistoricoUsuariosService](../../src/main/java/com/library/demo/usuario/aplicacao/ConsultaHistoricoUsuariosService.java) | Histórico autorizado, com até 30 itens e contadores completos |
| [RegrasReversaoGestaoUsuario](../../src/main/java/com/library/demo/usuario/dominio/RegrasReversaoGestaoUsuario.java) | Mesma regra para indicar e executar uma reversão |
| [ConsultaBibliotecasAdministracaoService](../../src/main/java/com/library/demo/biblioteca/aplicacao/ConsultaBibliotecasAdministracaoService.java) | Lista bibliotecas públicas/privadas no painel global, com filtros e paginação no banco |
| [ServicoVinculoBiblioteca](../../src/main/java/com/library/demo/biblioteca/aplicacao/ServicoVinculoBiblioteca.java) | Recupera/cria o vínculo na entrada |
| [EmprestimoService](../../src/main/java/com/library/demo/emprestimo/aplicacao/EmprestimoService.java) | Empréstimo, renovação e devolução |
| [CirculacaoAcervoService](../../src/main/java/com/library/demo/acervo/aplicacao/CirculacaoAcervoService.java) | Disponibilidade dos exemplares |
| [ReservaService](../../src/main/java/com/library/demo/reserva/aplicacao/ReservaService.java) | Solicitação e regras de reserva |
| [ExpiracaoReservasService](../../src/main/java/com/library/demo/reserva/aplicacao/ExpiracaoReservasService.java) | Expira até 100 reservas por transação de biblioteca; o restante segue no próximo ciclo |
| [AtendimentoReservaService](../../src/main/java/com/library/demo/emprestimo/aplicacao/AtendimentoReservaService.java) | Atendimento de reserva como empréstimo |
| [ServicoSuporte](../../src/main/java/com/library/demo/suporte/aplicacao/ServicoSuporte.java) | Valida e limita envios de contato |
| [EmailSmtpSuporte](../../src/main/java/com/library/demo/suporte/infraestrutura/EmailSmtpSuporte.java) | Envia texto ao destino fixo, com credenciais externas |
| [PainelEngajamentoService](../../src/main/java/com/library/demo/engajamento/aplicacao/PainelEngajamentoService.java) | Reúne sete dias de totais e calcula a semana civil dos cadastros |
| [ColetaEngajamentoService](../../src/main/java/com/library/demo/engajamento/aplicacao/ColetaEngajamentoService.java) | Coordena a coleta e pausa novas tentativas após falhas |
| [CorpoHttpLimitado](../../src/main/java/com/library/demo/compartilhado/web/CorpoHttpLimitado.java) | Limita o JSON do suporte e do sinal de atividade antes da conversão |
| [PainelLogsService](../../src/main/java/com/library/demo/observabilidade/aplicacao/PainelLogsService.java) | Filtros e indicadores técnicos |
| [DiarioOperacional](../../src/main/java/com/library/demo/observabilidade/persistencia/DiarioOperacional.java) | Janela em memória e gravação JSONL |

Os lembretes processam até 100 reservas e 100 empréstimos por ciclo.
Os limites distribuem a fila; não apagam itens nem alteram os filtros da interface.
A galeria e a fila administrativa ainda recebem listas completas; a paginação
visual não limita automaticamente o volume consultado no banco.

## Fluxos e permissões

1. **Cadastro/login:** cria ou autentica a conta global e retorna ao portal.
   Estar autenticado não comprova a posse de um e-mail local.
2. **Entrar na biblioteca:** POST com CSRF cria/recupera vínculo de leitor.
   Uma conta pode ser leitora em uma e administradora em outra. A biblioteca
   padrão preserva cargos administrativos legados.
3. **Reservar/emprestar:** valida conta, vínculo, instituição e disponibilidade.
   Reserva aprovada pode originar empréstimo. Operações críticas usam transação
   e bloqueios onde necessários.
4. **Suspender:** mantém login global, mas bloqueia empréstimos, reservas e
   renovações na instituição. Remover vínculo preserva conta e outras
   bibliotecas; pendências de circulação impedem a remoção.
5. **Voltar ao portal:** preserva a sessão. **Sair da conta:** encerra o login.
6. **Administração global:** exige conta ativa autorizada em `PORTAL_ADMIN_IDS`;
   cargo institucional não basta.

Cada conta pode manter três sessões; um novo login encerra a
menos recentemente usada. Celular e computador são sessões diferentes;
abas do mesmo navegador compartilham uma sessão e a biblioteca selecionada.
Uma ação de página antiga pede atualização se outra aba trocar a conta ou
biblioteca. As telas não são espelhadas em tempo real. Reservas/empréstimos
continuam protegidos por transações no banco; disputas retornam conflito,
sem repetir a confirmação. O limite depende da instância atual do servidor.

Devoluções do mês são filtradas pela data real de devolução; não há exclusão
mensal de histórico. A foto é editada no portal e reutilizada nas bibliotecas.
Notificações ainda pertencem à conta global.

A gestão de usuários consulta 10 registros por página, com limite de 15.
Busca, perfil e status são filtrados no banco; os indicadores representam
todos os vínculos da biblioteca, independentemente da página consultada.

## Entregue e planejado

| Disponível | Ainda não entregue |
| --- | --- |
| Portal, galeria pública, login central, perfil, foto e suporte por e-mail | Convites privados e confirmação do e-mail local |
| Acervo, circulação e gestão local de vínculos | Solicitação/aprovação de novas bibliotecas no portal |
| Central global, relatórios, logs e consulta paginada de bibliotecas | Gestão global de usuários, pedidos e alterações de bibliotecas |
| Filtros locais e detalhes da galeria | Distância, horários e status aberto/fechado calculados |

O engajamento usa dados de sessões e totais agregados. O código HTTP valida conta
e sessão; o serviço coordena a coleta; os repositórios fazem a gravação.
Reservas e empréstimos não dependem desse serviço para funcionar.

Google OIDC e Open Library são integrações externas. Libphonenumber verifica
estrutura do telefone, não sua existência ou posse. Segurança e mudanças ainda
não publicadas constam do [checkpoint técnico](../codex/contexto-e-arquitetura.md#checkpoint).

O suporte é público com CSRF, campos validados, limites e SMTP configurado.
A resposta fornece protocolo após aceitação; a equipe recebe os dados por e-mail.
Não altera perfil, vínculo ou conta, nem funciona como chat em tempo real.

## Bibliotecas na administração do portal

A aba Bibliotecas consulta instituições públicas e privadas, ativas ou inativas.
Somente contas ativas autorizadas em PORTAL_ADMIN_IDS têm acesso. Cada página
mostra 12 bibliotecas; os filtros de visibilidade e situação são aplicados no banco.
Sincronizar atualiza a listagem, preservando os filtros. Falhas aparecem como aviso.
Imprimir relatório permite salvar em PDF a página exibida, com filtros e totais
identificados. A ordenação por nome é feita no banco, inclusive entre páginas.

Este primeiro lote só consulta: não cria vínculos nem altera instituições.
O formulário de criação ainda não envia pedidos. Revisão, aprovação e contato
com o responsável entram nos próximos lotes. O painel seguirá a referência visual
fornecida, com “Solicitações pendentes” e contador de pedidos. WhatsApp, exclusão
com aviso e anexos de imagem no suporte ficam para etapas posteriores.
