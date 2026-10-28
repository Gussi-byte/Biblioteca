# Workflow de trabalho

## Para cada tarefa

1. **Entender**
   - leia o pedido e os documentos relacionados;
   - confira a branch, o status e mudanças já existentes;
   - localize código, consumidores e testes antes de editar;
   - diferencie fato observado, hipótese e decisão do usuário.

2. **Delimitar**
   - escolha a menor entrega que resolve o pedido;
   - separe decisões arquiteturais de implementação mecânica;
   - não inclua melhorias não solicitadas sem necessidade real.

3. **Implementar**
   - mantenha responsabilidades pequenas;
   - reutilize regras existentes;
   - preserve contratos e dados;
   - use comentários somente para explicar intenção;
   - não misture separação mecânica e mudança funcional no mesmo checkpoint.

4. **Validar**
   - execute primeiro os testes próximos da mudança;
   - execute a suíte completa antes de integrar;
   - revise diff, migrations, configuração e arquivos gerados;
   - para interface, confirme breakpoints e tema;
   - execute a barreira de integridade antes do commit;

5. **Entregar**
   - informe arquivos alterados;
   - informe testes e resultados;
   - destaque riscos e trabalho ainda pendente;
   - só faça commit, push, PR, merge ou deploy dentro da autorização recebida.

## Mudança CSS

Siga [css-e-pipeline.md](css-e-pipeline.md). Durante modularização, compare o
conteúdo concatenado com a fonte, preserve a ordem do template e mantenha
`theme.css` depois do bundle. Compile com Lightning CSS, execute o teste
arquitetural e aguarde validação visual antes do commit.

Não deduplique, renomeie classes ou altere valores durante a separação física.

## Mudança de banco

Antes de criar SQL, confirme a versão Flyway atual e se a decisão de dados foi
aprovada. Use migration aditiva, teste o caminho da versão anterior e descreva a
recuperação.

Não marque uma migration como concluída em produção apenas porque ela foi
integrada em `develop`.

## Release

1. PR curto para `develop`.
2. CI de testes aprovado.
3. PR de release `develop` → `main`.
4. No push em `main`, nova execução dos testes aprovados em `develop`.
5. Build e publicação da imagem.
6. Backup automático quando houver migration pendente.
7. Deploy, validação do Flyway e health check.
8. Registro do resultado e de qualquer pendência.

Se backup, migration ou health check falhar, não improvise correções destrutivas
no servidor. Preserve o estado, investigue e apresente opções de recuperação.

## Checkpoint de continuidade

Antes de encerrar uma sessão com trabalho relevante:

1. separe mudanças concluídas de experimentos;
2. valide integridade e testes;
3. registre o ponto de parada em `contexto-do-projeto.md` quando necessário;
4. crie um commit de checkpoint somente com autorização;
5. preserve uma cópia fora da máquina quando o remoto ainda não contiver o
   trabalho;
6. registre hash, origem e data de qualquer pacote de recuperação.

O contexto deve registrar fatos voláteis — branch, SHA, worktree, validações e
próxima ação — sem duplicar toda a arquitetura do projeto.

Não copie metadados `.git` entre repositórios para fabricar um checkpoint. Em
uma recuperação, use clone limpo e reaplique conteúdo confirmado.
