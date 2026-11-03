# Guia operacional do Codex

Este arquivo contém os pilares obrigatórios de coordenação. Leia-o antes dos
guias especializados.

## Fontes de verdade

Ordem de precedência:

1. pedido atual e limites de autorização;
2. código, testes, migrations e configuração executável;
3. este guia;
4. [contexto e arquitetura](contexto-e-arquitetura.md);
5. guia especializado:
   - [frontend e pipeline](frontend-e-pipeline.md);
   - [segurança e recuperação](seguranca-e-recuperacao.md);
   - [workflow, qualidade e Git](workflow-qualidade-git.md).

Branch, SHA, worktree, banco, deploy e infraestrutura são voláteis. Sempre
confirme antes de agir.

## Protocolo inicial

1. confirmar `Get-Location` e usar `C:\Pasta_programador\Biblioteca`;
2. executar `git status --short --branch`;
3. identificar mudanças preexistentes e preservá-las;
4. localizar consumidores, testes e regras arquiteturais;
5. delimitar o menor lote coerente;
6. não mutar Git remoto, deploy ou dados sem autorização.

## Pilares

1. **Integridade antes de velocidade.** Não trocar fonte íntegra por conteúdo
   sem procedência. Checkpoint só existe após validação.
2. **Autorização explícita.** Commit, push, PR, merge, release, deploy,
   exclusão remota e operação destrutiva não são implícitos.
3. **Mudança incremental.** Uma responsabilidade por lote; separar movimento
   mecânico de alteração funcional sempre que possível.
4. **Arquitetura honesta.** O sistema é monólito modular pragmático, não DDD
   puro nem microserviços. Pacotes não provam isolamento.
5. **Multibiblioteca no servidor.** Conta é global; perfil, estado e dados
   institucionais pertencem ao vínculo e à biblioteca resolvida no backend.
6. **Portal neutro.** Autenticação central não herda tema, logo ou preferências
   white label de uma instituição.
7. **Segurança não é atalho.** Não enfraquecer CSRF, autorização, validação,
   cookies, logs ou isolamento para facilitar teste.
8. **Flyway é o schema.** Migration publicada é imutável; mudança de dados
   exige teste, backup e estratégia de recuperação.
9. **Contratos de frontend são código.** Preservar IDs, `data-*`, ARIA,
   Thymeleaf, ordem de scripts, cascata e URLs públicas.
10. **Evidência proporcional.** Teste próximo primeiro; suíte completa e
    barreira antes de integração.
11. **Preservar trabalho do usuário.** Worktree suja não autoriza descarte,
    limpeza ou sobrescrita.
12. **Fato, hipótese e decisão são diferentes.** Ausência de achado não prova
    ausência de defeito.

## Convenções obrigatórias

- Java: package-by-feature com `dominio`, `aplicacao`, `persistencia`, `web` e
  `configuracao` quando necessários;
- compartilhado não importa módulos de negócio;
- JavaScript: ES Modules por feature, com `api`, `regras`, `componentes` e
  orquestrador fino;
- HTML: contextos `portal` e `biblioteca`, módulos internos e `fragments`
  somente para reutilização real;
- CSS: Lightning CSS oficial, BEM preferencial, SMACSS por responsabilidade e
  ITCSS para cascata;
- PostgreSQL em produção, H2 apenas em testes isolados;
- português para domínio/documentação e nomes técnicos consistentes.

## Validação mínima

```powershell
npm run build:css
npm run check:css
npm run test:js
mvn.cmd test
git diff --check
powershell.exe -NoProfile -ExecutionPolicy Bypass `
  -File .\scripts\git\verificar-integridade.ps1 -Mode Repository
```

Escolha testes direcionados antes da suíte. Alteração visual requer inspeção
manual responsiva. Migration exige PostgreSQL real ou serviço equivalente no CI.

## Paradas obrigatórias

Pare e peça direção quando houver:

- alvo destrutivo, branch ou origem ambígua;
- secret real, dado pessoal, dump ou credencial no diff;
- migration já publicada sendo editada;
- conflito com mudança do usuário;
- necessidade de ampliar escopo, autoridade ou exposição de rede;
- falha repetida sem hipótese nova;
- evidência de corrupção, objeto Git ilegível ou escrita fora da workspace.

## Regra documental

`docs/desenvolvedor` é curto e operacional. `docs/codex` registra invariantes,
riscos e decisões. Não criar relatório datado quando a informação pertence a
um guia definitivo; checkpoint temporário deve ser consolidado ou removido.
