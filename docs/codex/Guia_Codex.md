# Guia para o Codex

Este conjunto de arquivos explica como trabalhar no repositório sem ampliar o
escopo ou confundir código pronto com produção atualizada.

Leia conforme a tarefa:

1. [Contexto atual do projeto](contexto-do-projeto.md)
2. [Nomenclatura](nomenclatura.md)
3. [Commits e pull requests](git-e-prs.md)
4. [Workflow de trabalho](workflow.md)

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
- não faça push, merge, release ou deploy sem autorização;
- informe arquivos alterados, testes executados e pendências ao concluir;
- crie uma issue para problema confirmado ou trabalho futuro que não pertença
  ao escopo atual, registrando contexto, resultado esperado e critérios de
  conclusão; não crie issue para algo já resolvido no mesmo fluxo.
