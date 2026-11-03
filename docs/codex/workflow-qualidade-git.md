# Workflow, qualidade e Git

## Fluxo por tarefa

1. **Confirmar:** cwd, branch, status, pedido e autorização.
2. **Investigar:** consumidores, dados, testes e riscos.
3. **Delimitar:** menor lote verificável.
4. **Implementar:** preservar contratos e mudanças do usuário.
5. **Validar:** teste próximo, diff, suíte, visual e barreira.
6. **Registrar:** resultado, limitações e recuperação.
7. **Integrar:** commit, push, PR, merge e deploy somente quando autorizados.

Não misturar migration, refactor mecânico e feature sem necessidade comprovada.

## Matriz de validação

| Mudança | Evidência mínima |
| --- | --- |
| domínio/aplicação | comportamento, erro e transação |
| endpoint/autorização | permitido, negado e isolamento |
| autenticação | sucesso, falha, limite e privacidade |
| upload | bytes, formato falso, dimensão e recodificação |
| JavaScript | teste em `src/test/js` e imports válidos |
| CSS/HTML | build, arquitetura, rotas e visual |
| migration | banco vazio, upgrade, backfill e recovery |
| configuração | default seguro e produção |
| segurança | controle e caminho legítimo equivalente |

Comandos de gate:

```powershell
npm run build:css
npm run check:css
npm run test:js
mvn.cmd clean verify
git diff --check
powershell.exe -NoProfile -ExecutionPolicy Bypass `
  -File .\scripts\git\verificar-integridade.ps1 -Mode Repository
```

## Branches

```text
feature/*, fix/* ou refactor/* → develop → main
hotfix/* → main → develop
```

Não criar branch sem autorização. Antes de sincronizar:

- `git fetch`;
- comparar histórico local/remoto;
- confirmar worktree;
- evitar `pull` sobre mudanças locais não avaliadas;
- não excluir branch antes de confirmar que o SHA foi absorvido.

Branch atual de refatoração: `refactor/arquitetura-performance`, criada sobre o
checkpoint central do portal e ainda sem upstream no momento desta revisão.

## Commits

Conventional Commits e uma mudança lógica:

```text
feat(biblioteca): adiciona seleção institucional
fix(reserva): bloqueia ação de vínculo suspenso
refactor(frontend): organiza templates por contexto
test(flyway): cobre backfill
docs: consolida documentação
ci(deploy): valida schema remoto
```

Antes do commit:

1. revisar status e diff;
2. executar testes proporcionais;
3. preparar somente o lote;
4. excluir secrets, dumps, backups e gerados;
5. executar barreira staged;
6. registrar validação visual quando necessária.

Hook:

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass `
  -File .\scripts\git\instalar-hooks.ps1
```

A barreira bloqueia; não repara. `--no-verify` exige inspeção e justificativa.

## Checkpoints

Criar antes de migration, dependência, refactor amplo, manutenção de disco ou
operação destrutiva, e ao concluir unidade lógica.

Checkpoint confiável contém:

- commit pequeno, quando autorizado;
- testes e integridade aprovados;
- branch, SHA e pendências registrados;
- remoto atualizado, quando autorizado;
- cópia externa com hash para estado crítico;
- dump restaurável antes de transformação de dados.

Não copiar `.git` para fabricar checkpoint.

## Verifly

Verifly aprova SHA, não worktree:

1. testes e barreira local;
2. commit autorizado;
3. worktree limpa;
4. inspeção do SHA;
5. correção rastreável em caso de falha;
6. push autorizado.

Falha de configuração do Verifly não reprova automaticamente o código. Não
gerar backup no mesmo volume apenas para obter status verde.

## Pull request

PR pequena informa:

- objetivo e problema;
- solução e arquivos relevantes;
- testes e validação visual;
- riscos, limitações e pendências;
- migration, backfill, backup e recuperação quando houver banco.

Fluxo normal: feature para `develop`; release de `develop` para `main`. CI deve
estar verde antes do merge.

## Release e deploy

1. sincronizar e revisar `develop`;
2. PR para `main`;
3. repetir gates;
4. publicar imagem imutável;
5. gerar backup se houver migration pendente;
6. implantar;
7. validar startup, Flyway e saúde;
8. preservar logs e restaurar aplicação anterior em falha.

Rollback da imagem não é rollback do banco. Nunca improvisar correção destrutiva
no servidor.

## Documentação

Atualize o guia definitivo no mesmo lote. Evite checkpoint datado após a decisão
ser incorporada. Não registre segredo, dado pessoal ou caminho externo efêmero
como requisito permanente.
