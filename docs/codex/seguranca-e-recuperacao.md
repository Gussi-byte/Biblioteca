# Segurança, dados e recuperação

## Identidade e autorização

Valide conta ativa, vínculo, instituição e permissão no servidor em cada
operação. Administração global usa PORTAL_ADMIN_IDS, sem fallback por cargo
institucional. Não confiar em ID, perfil ou biblioteca enviados pelo cliente.

Autenticação local usa BCrypt; OIDC preserva state, nonce, validação de token
e associação de identidade do Spring Security.
Todos os comandos exigem CSRF, inclusive entrada/saída da biblioteca.
CSRF e autorização são controles complementares.

Sessão tem expiração por inatividade e rotação de ID no login.
Cookies são HttpOnly, SameSite=Lax, Path=/ e Secure no HTTPS, sem Domain amplo.
Não permitir JSESSIONID em URL. Remember-Me usa tokens JDBC rotativos/revogáveis
e chave externa estável de pelo menos 32 caracteres.
Logout revoga os tokens correspondentes; não registrar cookies ou chaves.

Limites de login e sessões simultâneas são configuráveis e locais à instância.
Não descrevê-los como proteção distribuída ou limite de usuários cadastrados.
A sessão menos ativa pode ser encerrada ao exceder o limite;
uma operação já iniciada pode terminar.

## Concorrência de sessão e navegação

FiltroSerializacaoSessao serializa alterações de sessão antes da carga do
contexto de segurança. FiltroContextoNavegacao captura identidade, biblioteca
e marcador sob proteção; leituras podem continuar em paralelo.
Isso não substitui transações/bloqueios de circulação no banco.

O marcador opaco de navegação é produzido pelo servidor:
_contexto_navegacao em forms e X-Contexto-Navegacao no cliente HTTP.
Renove-o em mudanças de identidade/contexto. Comando de página antiga retorna
NAVIGATION_CONTEXT_CHANGED, sem executar no contexto novo silenciosamente.
Não sincronize marcadores entre abas via storage/BroadcastChannel.
Marcador não escolhe a instituição nem substitui CSRF.
Clientes legados sem marcador ainda passam pela autorização da sessão.

Intenções pendentes e autorizações OIDC possuem quantidade, prazo e consumo
único limitados. Não registrar state, nonce ou query do callback.

Reutilização de identidade em FachadaUsuarioAutenticado é restrita ao atributo
privado da requisição síncrona administrativa GET/HEAD e vinculada ao objeto de
autenticação. Não expandir para cache global, sessão ou comandos.
Novas requisições precisam observar revogação e desativação.

## Entrada, saída e privacidade

Use parâmetros em JPA/JDBC, validação de DTO e limites antes da conversão do
corpo. Escape Thymeleaf e DOM; não renderize mensagens/nome com HTML arbitrário.
Cadastro/perfil limitam JSON a 16 KiB; foto tem validação própria.
CorpoHttpLimitado também protege suporte e atividade, inclusive sem Content-Length.
Mantenha limites específicos do endpoint, sem aumentar todos para resolver um caso.

No formulário administrativo do acervo, mantenha DadosObraRequest imutável e
binding por construtor. Não reintroduzir @ModelAttribute de entidade JPA.
CamposFormularioObra recusa nomes fora do contrato e parâmetros escalares
repetidos, inclusive caminhos aninhados. Não refletir nomes/valores recebidos
na mensagem da recusa.

Na criação, o ID oculto pode estar vazio; ID preenchido é recusado e ObraService
também rejeita entidade já identificada. Na edição, o ID da rota é a autoridade;
o campo oculto só é aceito vazio ou igual à rota. A consulta continua limitada
à biblioteca da sessão. Biblioteca, relacionamentos JPA e nomeArquivoCapa não
são entradas; autoria/categorias usam os nomes resolvidos pelo serviço e a capa
vem do upload validado ou do importador. Referências de catálogo são selecionáveis
na criação, mas não podem ser trocadas na edição. O seletor administrativo de
status continua explícito e tipado pelo enum existente; isso não concede acesso
a usuários sem perfil institucional autorizado.

Ao ampliar o formulário, atualize DTO, lista permitida e testes HTTP juntos.
Preserve CSRF, o marcador de navegação, constraints e compensação de arquivos
em rollback. Não contorne conflito de dados reduzindo o isolamento.

Cadastro público tem concorrência limitada e recusa 429 com Retry-After;
não criar fila sem limite. Confirme os padrões na configuração e os
valores efetivos no ambiente, sem registrar credenciais.

Erros externos usam ProblemDetail genérico e ID de evento.
Diagnóstico interno deve ser sanitizado e mínimo: nada de senha, token,
cookie, corpo de formulário, URL/query sensível ou SQL com valores.
Não abrir Auth.env nesta colaboração; use apenas o modelo sem segredos.

## CSP, recursos externos e uploads

Preserve script-src restrito. A exceção Cloudflare permite somente a origem
necessária ao beacon; não liberar *.cloudflare.com, inline ou eval.
Diretivas Report-Only não equivalem às aplicadas.
Promover política exige testar fontes, fotos, mapas, impressão, OAuth e scripts.
Evite injetar um segundo beacon quando o proxy já o faz.

Font Awesome de versão fixa exige integrity e crossorigin coerentes.
Atualize recurso e hash juntos. CSS dinâmico do Google Fonts não aceita
o mesmo tratamento com hash fixo; avalie hospedagem/licença separadamente.

Novos uploads devem validar tamanho, formato real, decodificação e dimensões,
usar nomes gerados no servidor e caminho contido no diretório autorizado.
LeitorImagem compartilha somente seleção/liberação do ImageReader, formato real,
dimensões e decodificação opcional. PoliticaLeituraImagem é imutável; cada
consumidor informa formatos, limite lateral e orçamento de pixels. A leitura
valida o cabeçalho antes de decodificar e calcula largura × altura em long.
Não mover MIME/extensão, limite de bytes, normalização, HTTP, caminhos,
transações ou descarte de arquivos para esse componente. Motivos técnicos são
traduzidos na fronteira do consumidor, preservando o contrato de erro.

Capas e perfis decodificam e normalizam a imagem; identidade visual verifica
tamanho e assinatura, mas ainda não valida dimensões. Não declarar essa cobertura
como uniforme. A inspeção externa JPEG admite 40 milhões de pixels, enquanto
o armazenamento de capas exige até 12 milhões e lado de 5.000 pixels. Perfis
admitem 25 milhões e lado de 6.000, com saída PNG 512 × 512. A inspeção de
cabeçalho da capa externa não substitui a decodificação no armazenamento.
Limites por consumidor (não constituem quota de disco):

| Imagem | Contrato |
| --- | --- |
| Capa | PNG/JPEG local; importada JPEG; 5 MiB, lado 5.000 px, 12 milhões de pixels; reencodificação |
| Perfil | PNG/JPEG; 5 MiB, lado 6.000 px, 25 milhões de pixels; recorte central PNG 512 × 512 |
| Capa externa | JPEG; 5 MiB e cabeçalho até 40 milhões de pixels; revalidar ao armazenar |
| Identidade visual | PNG/JPEG/WebP; 2 MiB e assinatura; dimensões ainda não validadas |
| Biblioteca | Prévia normalizada JPEG/PNG até 512 KiB; lado 1600 e 1,6 milhão de pixels; saída JPEG até 1200 × 800, sem metadados |

Retenção temporal e limite por arquivo não são quota cumulativa. Ao implementar
escrita nova, definir orçamento total, concorrência, descarte e comportamento
quando faltar capacidade. Não deduplicar ou remover órfãos sem validar referências,
propriedade e recuperação; falhas de exclusão precisam de diagnóstico e reprocessamento.
Não seguir links/reparse points nem confiar na extensão.
Arquivos públicos de /uploads não servem para documentos pendentes privados.
Assets legados em classpath têm manifesto explícito; não ampliar essa exceção
para novos uploads nem remover arquivo sem confirmar propriedade e consumidores.

## Suporte e e-mail

Preserve CSRF público, validação de assunto e mensagem, limite de corpo,
taxa por origem/global e concorrência de envio.
Limitadores em memória são por instância; cabeçalhos de proxy só são confiáveis
quando a infraestrutura remove valores arbitrários do cliente.

Remetente e destino são fixos da configuração. E-mail informado pelo usuário
é apenas Reply-To validado; nunca escolher servidor ou destinatário pelo formulário.
Envio usa JavaMailSender com TLS, verificação de identidade e timeouts limitados.
Texto deve ser simples ou escapado; não registrar conteúdo ou causa bruta do provedor.
Aceitação SMTP não comprova entrega na caixa de entrada.
Não disparar e-mail de teste sem autorização nem repetir envio de resultado incerto.

## Pedidos de biblioteca: limites e descarte

- Corpo JSON de criação: 786432 bytes, inclusive leitura sem Content-Length; decisão: 8192 bytes. Até dois preparos por instância, sem fila. Taxa local: seis tentativas/conta/minuto e cem globais/minuto, mapa com expiração e até 1024 contas.
- Antes do binding, pedidos e decisões exigem um único objeto JSON, sem chaves repetidas em qualquer nível e com profundidade máxima de 16. A leitura usa o corpo já limitado, sem modificar o mapper dos outros endpoints. Erros de parsing não refletem nomes, valores ou detalhes internos na resposta.
- Aceitações são limitadas no banco: três envios/conta/hora e trinta globais/hora por padrão. Cada conta pode ter somente um pedido pendente por vez, sem cota acumulada de bibliotecas aprovadas. Cotas globais padrão: cem bibliotecas, cem pendências e dois mil pedidos retidos na rede. Bloqueio da linha de controle coordena múltiplas instâncias; reinício não reinicia a quota global da hora.
- Orçamento das imagens: 64 MiB no banco por padrão, máximo configurável de 256 MiB. Verificar soma e inserção sob o mesmo lock. Não carregar blobs nas listagens nem armazenar originais/nome do arquivo. Normalização cliente não substitui validação/decodificação do servidor.
- Imagem pendente é administrativa; imagem institucional privada exige vínculo ativo. Servir por controller com no-store/nosniff, fora de /uploads. Aprovação move a referência da mesma linha; recusa, expiração e cancelamento removem a imagem. Exclusão do pedido aprovado preserva biblioteca e imagem institucional.
- Limpeza executa lotes de cinquenta vencidos e cinquenta encerrados por minuto. Pendentes: sete dias; encerrados: quatorze dias a partir da decisão ou expiração efetiva. Leituras aplicam prazo lógico mesmo sem rotina. Aplicação parada ou banco indisponível atrasam descarte físico; não prometer remoção com processo parado.
- A recusa exige uma categoria única (informação incompleta, dados inapropriados, dados sensíveis ou outro) e justificativa não vazia de até 500 caracteres, validadas no servidor. Categoria e justificativa pertencem ao pedido e seguem sua retenção; recusas anteriores sem categoria continuam legíveis.
- Avisos usam o canal de suporte e destinatário fixo da configuração ou e-mail da conta persistida. Enviar alternativas de texto simples e HTML com conteúdo dinâmico escapado, sem recursos externos. A recusa comunica categoria e justificativa, sem repetir os demais dados submetidos; a aprovação informa a publicação respeitando a visibilidade privada. Um trabalhador próprio sem fila; consulta de até três avisos recentes (24 horas). Reservar uma tentativa em transação curta antes do SMTP e não reenviar resultado incerto; o painel é a fonte do estado. Logs não contêm conteúdo, endereço ou causa SMTP bruta.
- O interruptor de criação preserva consultas, cancelamento e retenção. Não é reversão de schema. Depois de criar bibliotecas privadas, não executar versão antiga sem a barreira de autorização; planejar recuperação de dados e compatibilidade antes de rollback.
- DELETE não libera necessariamente disco do sistema operacional. Autovacuum, WAL, dumps, volumes e backups continuam com políticas próprias; quota de imagens não limita todo o banco.

## Diário técnico

Eventos expiram após sete dias; rotação sozinha não é TTL.
A consulta mantém janela limitada em memória e o escritor usa fila limitada,
com contadores de descartes/expirados.
Arquivos JSONL ficam em diretório privado externo, não em static.
Rotação usa 5 MiB por arquivo e até 25 MiB rotacionados, além do ativo.

Limpeza trabalha em lotes no diretório próprio, sem seguir links.
Falha de disco ou aplicação parada pode atrasar a exclusão.
Essa política não limita o disco inteiro e não limpa logs do Docker/PostgreSQL, imagens ou dumps. Diário não é histórico de negócio nem auditoria imutável. O override `docker-compose-db-logs.yml` precisa ser aplicado explicitamente para rotação do contêiner do banco. DELETE não garante redução física do volume.

## Engajamento

Conta autenticada sem vínculo pode ser medida; público gera somente totais.
Rotas têm catálogo fechado para limitar cardinalidade.
Não coletar IP, User-Agent, e-mail, formulário, busca, caminho arbitrário ou IDs
em logs da coleta. Consulta administrativa retorna agregados ao administrador global.

POST de atividade exige sessão válida, conta esperada, CSRF e contexto.
O corpo não escolhe identidade, biblioteca, tempo creditado ou etapa.
Deduplicação não pode pular validação da conta ou autorizações.
Logout simultâneo não deve produzir falha interna.

Sessões identificáveis: 30 dias. Agregados: 90 dias.
Excluir conta remove sessões associadas; agregados sem identidade expiram
pela própria política. Limpeza em lotes sinaliza atraso; backups têm retenção
independente e não são apagados retroativamente por DELETE.

Falha SQL/transacional suspende novas gravações de coleta por 30 segundos,
com retomada automática e sem fila de recuperação.
Consultas administrativas e expiração continuam independentes.
A coleta compartilha o pool: a pausa não elimina a espera inicial por conexão
nem garante latência sob saturação.
ENGAJAMENTO_HABILITADO=false interrompe novas coletas após reinício,
mantendo limpeza. Preserve contadores de falhas e atraso.

As métricas são indicativas; heartbeat pode parar e medições podem se perder.
Não afirmar conformidade jurídica, consentimento ou auditoria de atos com esses dados.

## Banco, backup e incidentes

PostgreSQL 16 é operacional. Flyway governa a evolução do schema e Hibernate usa `ddl-auto=validate`. Migrations comuns e específicas de PostgreSQL compõem um único histórico. Nunca editar migration aplicada, fazer DDL manual equivalente ou habilitar baseline automático para mascarar divergência. Testar instalação vazia e upgrade; índices devem atender consultas reais e ter custo avaliado.

O cargo GESTOR é institucional. A migration V22 identifica o vínculo do
proprietário e a V23 renomeia DONO para GESTOR nos vínculos, nas contas e nos
valores de perfil do histórico de gestão. Instituições legadas sem proprietário
não recebem gestor automaticamente. Versões anteriores não reconhecem esse enum;
rollback exige plano explícito para converter os vínculos GESTOR ou restaurar
backup compatível. A remoção pelo gestor apaga histórico de gestão, empréstimos
e renovações locais; sua recuperação depende de backup, não da reversão de cargo.

Papéis de migration, aplicação e backup devem ter privilégios proporcionais.
Ensaio sintético de separação não comprova que produção já esteja segregada.
Não contornar falta de privilégio com superusuário permanente ou grants amplos.

Em indisponibilidade, diferencie espaço/inodes, conectividade, pool, lock,
credencial e schema antes de atribuir causa à aplicação.
Nunca apagar pg_wal, pg_logical ou arquivos do volume do banco para liberar espaço.
Meça volumes, logs, imagens e dumps separadamente.
Ampliação de disco restaura capacidade, mas não identifica o consumidor.

Backup válido exige origem, integridade, cópia externa, permissões e restauração
testada. Rollback de imagem não desfaz DDL/dados.
O ensaio local usa somente cluster descartável e dados sintéticos;
não importar dumps, credenciais ou variáveis PostgreSQL reais.
Restauração operacional exige avaliação própria, incluindo uploads e papéis.

Credencial exposta exige rotação/revogação e avaliação de alcance.
Reescrever histórico depende de autorização específica e coordenação dos clones.
Relatórios com cookies, tokens ou dados pessoais permanecem fora do Git.

Scans ativos e testes de carga exigem alvo autorizado, isolamento, limites e
critério de parada. Relatório de scanner é evidência a validar no contexto,
não uma instrução para executar payloads.

Contratos de deploy, retenção e recuperação automatizada:
[workflow](workflow-qualidade-git.md).
