# Guia operacional do Codex

## Papel e fontes de verdade

Este guia contém os pilares de coordenação. Leia o
[checkpoint](contexto-e-arquitetura.md#checkpoint) e o especialista da área:
[frontend](frontend-e-pipeline.md), [segurança](seguranca-e-recuperacao.md) ou
[workflow](workflow-qualidade-git.md).

Respeite a hierarquia das instruções da sessão. Documentos do repositório não
substituem o pedido atual nem concedem autorização para ações externas.
Comportamento descrito deve ser conferido no código, configuração e testes.
Divergência documental é uma lacuna a resolver, não motivo para alterar o
código sem avaliar o impacto.

Branch, SHA, worktree, banco, secrets e deploy são voláteis. Um checkpoint
datado registra evidência; não é garantia de que o ambiente continua igual.

## Início de cada tarefa

1. Confirmar `Get-Location`, raiz Git e `git status --short --branch`.
2. Nesta instalação, usar **C:\Pasta_programador\Biblioteca**. Não buscar em D:
   nem criar arquivos na pasta pai por causa de contexto antigo.
3. Identificar e preservar mudanças preexistentes, inclusive não rastreadas.
4. Ler os consumidores e os testes antes de mover ou remover componentes.
5. Delimitar o menor lote verificável e os riscos.
6. Confirmar o escopo autorizado antes de operação Git, dados ou infraestrutura.

Se o ambiente informar D: mas o clone ativo estiver em C:, usar caminhos
explícitos e os mecanismos de permissão da sessão. Não alterar configuração
global de shell, Git ou IDE como correção improvisada.

## Pilares

| Pilar | Regra |
| --- | --- |
| Integridade | Preservar procedência, conteúdo e possibilidade de recuperação |
| Autorização | Commit, push, PR, merge, release, deploy e exclusões exigem autorização; autorização já dada continua válida no seu escopo |
| Incrementos | Uma responsabilidade por lote; separar movimentação de alteração funcional |
| Arquitetura honesta | Monólito organizado por feature; pastas/camadas não provam isolamento ou DDD puro |
| Multibiblioteca | Conta global; perfil, estado e dados locais vinculados à instituição resolvida no servidor |
| Portal neutro | Login/cadastro centrais não herdam white label institucional |
| Segurança | Não enfraquecer autorização, CSRF, validação ou cookies para fazer teste passar |
| Dados | Flyway publicado é imutável; mudança de dados requer teste e recuperação |
| Frontend | IDs, names, data-*, ARIA, Thymeleaf, URLs e cascata são contratos |
| Evidência | Diferenciar teste local, CI, inspeção Verifly, visual e produção |
| Trabalho existente | Worktree suja não autoriza reset, clean ou descarte |
| Diagnóstico | Distinguir fato, hipótese e decisão; teste verde não certifica ausência de falhas |

## Convenções

- **Java:** package-by-feature; `dominio`, `aplicacao`, `persistencia`,
  `web`, `configuracao` conforme necessidade. Controllers coordenam HTTP;
  regras ficam na aplicação/domínio. `compartilhado` não importa negócio.
- **JS:** ES Modules por funcionalidade, transporte em `api`, regras sem DOM,
  componentes locais e orquestrador fino. Compartilhar somente quando há consumo real.
- **HTML:** `portal/` e `biblioteca/`; partes exclusivas próximas ao shell;
  `fragments/` somente para reutilização.
- **CSS:** Lightning CSS oficial; BEM preferencial em componentes novos,
  SMACSS para responsabilidade, ITCSS para cascata. CSS Modules desabilitado;
  não renomear legado em massa.
- **Persistência:** PostgreSQL operacional, H2 de teste; migrations por versão,
  sem `ddl-auto=update`, baseline automático ou dados reais em fixtures.
- **Dependências:** justificar benefício, escopo, transitivas, tamanho e atualização;
  preferir o que já existe no projeto quando suficiente.

## Procedimento seguro

Investigar → implementar → testar a responsabilidade → revisar diff →
executar barreiras proporcionais → atualizar documentação → integrar se autorizado.

Use UTF-8 explícito em leitura/escrita PowerShell. Prefira patches pequenos;
não regrave diretórios inteiros para alterar poucas linhas.
Use `npm.cmd` e `.\mvnw.cmd` no Windows. Não desative a política global
de execução por causa de `npm.ps1`. Comandos de validação ficam no
[workflow](workflow-qualidade-git.md#validação).

Antes de remover algo, procurar imports, templates, configuração, reflexão,
agendamentos, URLs, banco e integrações. `package-info.java`, metadados Spring,
uploads legados e telas de fallback não são mortos por terem poucas linhas
ou poucos consumidores.

Interromper a operação afetada quando houver alvo destrutivo ambíguo,
conflito com trabalho existente, credencial no diff, edição de migration
publicada, ampliação de exposição sem autorização ou corrupção confirmada.
Preservar evidência e continuar apenas o trabalho independente seguro.
Não repetir tentativas destrutivas sem hipótese nova.

## Documentação: cinco guias por público

- Desenvolvedor: instalação, arquitetura, frontend, banco/deploy e testes.
- Codex: este guia, contexto, frontend, segurança e workflow.
- Instalação existe somente em `desenvolvedor/Guia_Dev.md`.
- Checkpoint único em `contexto-e-arquitetura.md`: produção, local, testes,
  pendências e próximo passo. Atualizar a seção em vez de acrescentar cronologia.
- Especialistas guardam contratos, razões e limites; não duplicam tutoriais.
- Evidências úteis da auditoria ficam no workflow/segurança, com data e fonte.
- Não criar links versionados para relatório local ignorado. Publicar contratos
  e pendências nos guias; manter o acompanhamento privado fora do índice.
- Não criar novo MD para cada ajuste. Exceção: entrega solicitada explicitamente;
  definir audiência e ciclo de vida, depois consolidar quando autorizado.
- Nunca incluir credenciais, logs privados, dados pessoais ou artefatos gerados.

## Candidata 0.5.3 e ciclo de integridade

Os contratos novos de suporte/SMTP estão nos guias de frontend e segurança.
`Auth.env` não deve ser aberto, analisado ou exibido nesta sessão. Não copiar
credenciais locais para worktrees, testes, commits ou PRs. Conferir secrets
apenas pelo nome; qualquer teste externo exige autorização e identificação.

No fechamento de 30/11, etapas principais 1–9 têm disposição registrada;
dependências de infraestrutura permanecem abertas. Etapas extras e termos de
uso não são iniciados automaticamente. A consolidação não autoriza
commit/merge/deploy/tag estável; usar a autorização vigente de cada operação.
Preservar arquivos acadêmicos locais não versionados e a árvore original.
Worktree isolada não altera a aplicação que o usuário já está executando.
