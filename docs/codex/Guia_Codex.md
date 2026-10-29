# Guia operacional do Codex

Esta área contém invariantes e procedimentos de segurança. Ela complementa o
[guia do desenvolvedor](../desenvolvedor/Guia_Dev.md), mas não substitui a
inspeção do código e dos testes.

## Leitura por tarefa

1. Sempre: [contexto atual](contexto-do-projeto.md) e
   [workflow](workflow.md).
2. Código novo: [nomenclatura](nomenclatura.md).
3. CSS ou frontend: [CSS e pipeline](css-e-pipeline.md).
4. Commit, branch ou PR: [Git e PRs](git-e-prs.md).
5. Recuperação ou sinal anormal: [incidentes críticos](incidentes-criticos.md).
6. Login, identidade ou convite: [autenticação e convites](autenticacao-e-convites.md).

## Prioridades gerais

- preservar dados e compatibilidade;
- fazer mudanças pequenas e verificáveis;
- separar responsabilidades;
- proteger o isolamento entre bibliotecas;
- relatar claramente o que foi alterado e validado;
- preservar mudanças existentes do usuário;
- não inclua segredos, dumps ou dados reais no repositório;
- não edite uma migration Flyway já publicada;
- use a biblioteca ativa em toda operação institucional;
- mantenha controllers, serviços, persistência e regras de negócio separados;
- escreva comentários curtos somente quando explicarem uma decisão;
- execute os testes proporcionais à mudança;
- respeite a barreira de integridade antes de cada commit;
- preserve checkpoints verificáveis antes de operações de risco;
- não faça push, merge, switch, release ou deploy sem autorização;
- informe arquivos alterados, testes executados e pendências ao concluir;
- distinguir falha real, alerta de ferramenta e hipótese ainda não confirmada;
- não promover bundle, backup ou arquivo recuperado sem procedência verificável;
- criar issue somente para problema confirmado e pedir revisão antes de
  oficializá-la.

## Paradas obrigatórias

Interrompa e investigue antes de continuar quando houver: objeto Git ilegível,
marcador de merge, UTF-8 inválido, conteúdo de outra linguagem no arquivo,
migration com checksum alterado, bundle não reproduzível, segredo staged ou
diferença visual inesperada durante uma separação mecânica.
