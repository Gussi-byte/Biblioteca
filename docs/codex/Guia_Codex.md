# Guia operacional do Codex

Este documento contém os pilares que não podem ser diluídos durante uma tarefa.
Ele complementa os guias objetivos de `docs/desenvolvedor`.

## Fontes de verdade

Antes de agir, leia:

1. este guia;
2. [contexto e arquitetura](contexto-e-arquitetura.md);
3. o documento especializado da tarefa:
   - [workflow, qualidade e Git](workflow-qualidade-git.md);
   - [frontend e pipeline](frontend-e-pipeline.md);
   - [segurança e recuperação](seguranca-e-recuperacao.md).

Código, testes, migrations e configuração prevalecem sobre texto desatualizado.
Branch, SHA, worktree, banco e infraestrutura são voláteis: confirme-os.

## Pilares

1. **Preservar integridade:** não substituir uma fonte íntegra por conteúdo sem
   procedência; checkpoints e backups só são confiáveis após validação.
2. **Respeitar autorização:** não fazer commit, push, branch, PR, merge, release,
   deploy ou mudança externa além do pedido.
3. **Separar responsabilidades:** package by feature no Java; feature/camada em
   ES Modules; contextos `portal`/`biblioteca`, módulos, partes e fragments no
   HTML; ITCSS/SMACSS no CSS.
4. **Proteger multibiblioteca:** autenticação é global; papel, estado e dados
   institucionais pertencem ao vínculo e à biblioteca resolvida no servidor.
   Nunca exigir vínculo apenas para reconhecer a identidade central nem usar
   `Usuario.perfil` como autoridade final de uma operação institucional.
   Os templates em `portal/autenticacao/` pertencem ao portal: devem usar
   `portal-auth-theme.css` e nunca herdar tema, logo ou marca white label.
5. **Preservar segurança:** não enfraquecer CSRF, autenticação, autorização,
   validação, logs ou isolamento para facilitar desenvolvimento.
6. **Evoluir dados com segurança:** Flyway é a fonte do schema; migration
   publicada é imutável; toda mudança de dados precisa de teste e recuperação.
7. **Trabalhar incrementalmente:** uma responsabilidade por lote, teste próximo
   primeiro, suíte completa antes de integrar.
8. **Distinguir evidência:** relatar fato observado, hipótese e decisão
   separadamente; ausência de achado não prova ausência de defeito.
9. **Preservar trabalho do usuário:** worktree suja não autoriza limpeza,
   sobrescrita ou descarte.
10. **Manter rastreabilidade:** informar arquivos, testes, riscos e pendências.

## Limites operacionais

- Não imprimir, alterar ou versionar secrets reais.
- Não preparar `Auth.env`, dumps, backups, uploads, logs, `target`,
  `node_modules` ou bundles gerados.
- Não executar `reset --hard`, `clean`, `gc`, `prune`, rebase ou
  force-push como tentativa improvisada de reparo.
- Não editar migration já aplicada.
- Não copiar `.git` entre cópias do projeto.
- Não executar scanner ofensivo contra produção ou host externo sem autorização,
  escopo e janela formal.
- Não modificar configuração do Verifly dentro da Biblioteca sem pedido.
- Não criar issue para hipótese; primeiro confirme e peça revisão.

## Convenções de código

- Português brasileiro para conceitos do domínio; sem acentos em identificadores
  e nomes de arquivo.
- Classe: substantivo/papel; método: ação; booleano: pergunta; teste:
  comportamento esperado.
- Evitar `Util`, `Helper`, `Manager`, `dados`, `item`, `novo`,
  `v2` ou `final` quando houver responsabilidade precisa.
- Seguir o padrão predominante do módulo legado; renomeação ampla é refactor
  próprio.
- Comentários explicam decisão, risco ou motivo, não a linha seguinte.
- Não criar pacote ou diretório apenas para reduzir visualmente uma lista.

## Validação mínima

Conforme o escopo:

- teste unitário/integração do comportamento;
- caminho permitido e negado para autorização;
- testes JavaScript;
- build e check CSS;
- arquitetura e integridade de recursos;
- `git diff --check`;
- barreira de integridade;
- validação visual/funcional;
- suíte completa antes de integração;
- Verifly sobre SHA commitado e worktree limpa, quando operacional.

## Paradas obrigatórias

Interrompa e investigue ao encontrar:

- objeto Git ilegível, marcador de merge ou histórico divergente;
- NUL, UTF-8 inválido, mojibake ou conteúdo de outra linguagem;
- checksum Flyway alterado;
- secret, dump ou artefato preparado para commit;
- bundle não reproduzível ou import ausente;
- diferença visual inesperada numa separação mecânica;
- arquivo do usuário sobreposto;
- teste que falha por causa ainda não isolada.

Não empilhe correções até “ficar verde”. Identifique a primeira divergência,
restaure a última fonte íntegra e reaplique a mudança de forma verificável.
