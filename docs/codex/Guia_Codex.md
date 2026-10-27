# Guia para o Codex

Este conjunto de arquivos explica como trabalhar no repositório sem ampliar o
escopo ou confundir código pronto com produção atualizada.

Leia conforme a tarefa:

1. [Contexto atual do projeto](contexto-do-projeto.md)
2. [Nomenclatura](nomenclatura.md)
3. [Commits e pull requests](git-e-prs.md)
4. [Workflow de trabalho](workflow.md)
5. [Incidentes críticos e aprendizados](incidentes-criticos.md)

Para implementar, consulte também o
[guia do desenvolvedor](../desenvolvedor/Guia_Dev.md).

## Prioridades gerais

- preservar dados e compatibilidade;
- fazer mudanças pequenas e verificáveis;
- separar responsabilidades;
- proteger o isolamento entre bibliotecas;
- relatar claramente o que foi alterado e validado;
- preserve mudanças existentes do usuário;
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
- crie issues para problemas confirmados, detalhando o contexto, os bugs encontrados
  e os critérios de mitigação, evitando registrar itens já resolvidos no fluxo
  atual, e solicite a revisão da issue antes de oficializá-la.
