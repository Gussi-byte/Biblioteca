# Workflow, qualidade e Git

## Fluxo por tarefa

1. **Entender:** pedido, documentos, branch, worktree, consumidores e testes.
2. **Delimitar:** menor entrega útil; separar decisão arquitetural de mecânica.
3. **Implementar:** preservar contratos, dados e mudanças do usuário.
4. **Validar:** teste próximo, diff, gate dirigido, suíte completa e barreira.
5. **Entregar:** relatar resultado, riscos e pendências; mutações externas só
   com autorização.

Não misture separação física e mudança funcional no mesmo checkpoint.

## Matriz de validação

| Mudança | Evidência |
| --- | --- |
| domínio/service | comportamento, erro e transação |
| endpoint/autorização | permitido, negado e isolamento |
| autenticação | sucesso, falha, limite, recuperação e privacidade |
| upload | bytes, MIME falso, dimensões, recodificação e traversal |
| JavaScript | teste em `src/test/js` e imports válidos |
| CSS/HTML | bundle, arquitetura, URLs e visual |
| migration | versão anterior em PostgreSQL, backfill e recovery |
| configuração | default seguro e ambiente de produção |
| segurança | controle e caminho legítimo equivalente |

Comandos principais:

```powershell
npm.cmd run build:css
npm.cmd run check:css
npm.cmd run test:js
.\mvnw.cmd clean verify
git diff --check
powershell.exe -NoProfile -ExecutionPolicy Bypass `
  -File .\scripts\git\verificar-integridade.ps1 -Mode Repository
```

## Branches

Não criar branch sem autorização. Fluxo:

```text
feature/*, fix/* ou refactor/* → develop → main
hotfix/* → main → develop
```

Antes de sincronizar: `git fetch`, compare histórico e worktree. Não executar
`pull` sobre mudanças locais sem avaliar. Não reutilizar branch concluída nem
criar subbranch sem responsabilidade independente.

## Commits

Conventional Commits, uma mudança lógica:

```text
feat(biblioteca): adiciona seleção institucional
fix(reserva): bloqueia renovação de vínculo suspenso
refactor(frontend): organiza componentes por feature
test(flyway): cobre backfill
docs: consolida documentação
ci(deploy): valida Flyway
```

Antes do commit:

1. revisar status e diff;
2. executar testes proporcionais;
3. preparar somente a entrega;
4. excluir secrets, dumps, backups e gerados;
5. executar barreira staged;
6. registrar validação visual.

Instalação do hook:

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass `
  -File scripts\git\instalar-hooks.ps1
```

A barreira bloqueia; não repara. `--no-verify` exige inspeção e justificativa.

## Checkpoints

Criar antes de migration, refactor amplo, dependência, manutenção de disco ou
operação Git destrutiva, e ao concluir unidade lógica.

Checkpoint confiável:

- commit pequeno e identificável, quando autorizado;
- integridade e testes aprovados;
- status, SHA e pendências registrados;
- remoto atualizado quando autorizado;
- cópia externa com hash para trabalho crítico;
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
enfraquecer separação de volumes nem gerar backup no mesmo volume apenas para
obter status verde.

## Pull requests

PR pequena e completa, com:

- objetivo/problema;
- solução;
- testes;
- riscos e pendências;
- migration, backfill, backup e recuperação quando houver banco.

Feature normalmente usa squash em `develop`. Release `develop → main` contém
somente commits já aprovados. Não excluir branch antes de comprovar que o SHA foi
absorvido no destino.

## Release

1. PR para `develop` e CI;
2. PR `develop → main`;
3. repetição de testes em `main`;
4. build/publicação da imagem;
5. backup se houver migration pendente;
6. deploy;
7. validação de startup, Flyway e saúde;
8. rollback automático ou preservação do estado em falha.

Não improvisar correção destrutiva no servidor.

### Checkpoint anterior à autenticação central

Antes de iniciar a mudança de identidade do Portal de Bibliotecas:

1. publicar o patch estável anterior e validar o ambiente real;
2. registrar SHA, tag/imagem e versão Flyway efetivamente implantados;
3. produzir cópia externa do fonte versionado sem `.git` e sem artefatos;
4. produzir dump restaurável se o próximo lote alterar schema ou dados;
5. comprovar hashes e procedimento de restauração;
6. iniciar a evolução em branch própria, sem reutilizar o checkpoint de release.

O backup não substitui Git, tag, imagem publicada ou dump do banco. Cada um
protege um tipo de estado diferente.
