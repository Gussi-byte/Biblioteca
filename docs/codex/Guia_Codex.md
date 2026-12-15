# Guia operacional do Codex

## Fontes e limites

Este documento coordena o trabalho. Consulte o especialista da área:

- [Arquitetura e negócio](contexto-e-arquitetura.md).
- [Frontend e assets](frontend-e-pipeline.md).
- [Segurança, dados e recuperação](seguranca-e-recuperacao.md).
- [Testes, Git e pipeline](workflow-qualidade-git.md).

Respeite as instruções aplicáveis da sessão e o escopo autorizado. Se um pedido conflitar com um contrato de segurança ou negócio, explicite o conflito antes de alterar a regra.
Documentação descreve contratos; código, configuração e testes permitem
verificá-los. Git, PRs e CI mantêm histórico de versões, commits e execuções.

## Checklist antes de alterar

1. Confirme raiz Git, branch e status; não deduza o clone de um caminho antigo.
2. Identifique alterações preexistentes e arquivos não rastreados.
3. Leia o caso de uso, seus consumidores e os testes afetados.
4. Delimite um incremento verificável e a autorização já existente.
5. Defina como validar comportamento, integridade e eventual reversão.
6. Consulte os contratos de arquitetura, frontend, segurança e workflow afetados; confirme ambiente e dados sintéticos quando houver testes.
7. Se houver migration, infraestrutura, exclusão de dados ou publicação, confirme autorização específica e plano de recuperação.

Use a raiz Git confirmada e caminhos explícitos. Não altere configurações globais de Git, shell ou IDE para contornar problemas locais.

## Padrões de implementação

As orientações abaixo guiam cada mudança; conformidade precisa ser verificada
no diff e nos testes, sem declarar todo o legado aderente por princípio.

| Padrão | Aplicação esperada |
| --- | --- |
| Clean Code | Nomes do domínio, funções coesas, efeitos explícitos e comentários que expliquem decisões |
| KISS | Escolher a solução mais simples que preserve regras, segurança e operação |
| DRY | Centralizar a mesma regra e reutilizar componentes com consumidores reais |
| YAGNI | Não antecipar dependências, camadas ou extensões sem requisito |
| SOLID | Separar razões de mudança e contratos; depender de colaboradores coerentes, sem interface por formalidade |
| DDD como referência | Linguagem do domínio, limites por funcionalidade e invariantes protegidas pelos casos de uso |
| Modelo ES | ECMAScript Modules por funcionalidade; separar transporte, regra, DOM e inicialização |
| BEM | Nomear classes novas por bloco, elemento e modificador |
| SMACSS | Separar base, layout, módulos/componentes, estados e tema |
| ITCSS | Ordenar a cascata da base às regras mais específicas e controlar especificidade |
| CSS Bundle | Entradas explícitas, build Lightning CSS, saída gerada; não editar bundle |
| Design Thinking | Entender tarefa e restrições, explorar solução, prototipar e validar com revisão humana |
| Heurísticas de Nielsen | Avaliar feedback, consistência, controle, prevenção e recuperação na interação |

Aplicação visual detalhada: [frontend](frontend-e-pipeline.md#design-thinking-e-prototipação).

Conta global e vínculo institucional são distintos; autorização e biblioteca
pertencem ao servidor. Preserve transações, bloqueios e idempotência existentes.
Dependências novas exigem benefício e custo de manutenção demonstráveis.
Não enfraqueça CSRF, autenticação, validação ou testes para obter verde.

## Como tratar cada requisito

1. Descreva ator, tarefa, contexto, entrada, resultado e situações de recusa.
2. Localize o caso de uso e os consumidores; identifique a regra existente.
3. Defina critérios observáveis, inclusive isolamento, limites e estados de erro.
4. Escolha a menor alteração e avalie impacto em dados, contrato HTTP e interface.
5. Implemente com responsabilidades separadas e testes proporcionais ao risco.
6. Confira o diff pelos padrões acima e execute os gates da área.
7. Entregue o lote para revisão humana com evidência e limitações explícitas.

Métrica nova requer definição da unidade, população, janela/fuso, fórmula,
ausência de dados e retenção antes da coleta.
Alteração de schema exige migration, upgrade testado e plano de recuperação.

## Execução e revisão

Progrida no escopo autorizado sem repetir pedidos de permissão já concedidos.
Commit, push, PR, merge, release e deploy são ações distintas; uma autorização
limitada não deve ser ampliada para as demais.
Mudanças de dados ou infraestrutura exigem conhecer destino, impacto e recuperação.

Entregue lotes pequenos com espaço para revisão humana. Achados fora do escopo entram no backlog. Riscos relevantes de segurança, desempenho ou usabilidade exigem avaliação explícita antes de concluir o lote; não amplie a autorização por conta própria.

Preserve trabalho manual: nada de reset, clean, staging amplo ou exclusões
recursivas para “organizar” a árvore. Antes de remover componente, procure seus
consumidores. Artefatos de diagnóstico temporários não entram no Git por padrão.

Diferencie fato, hipótese e decisão; teste local, CI, inspeção Verifly, revisão
visual e produção são evidências distintas. Não declare uma delas pela outra.

## Manutenção dos guias

Cada público tem cinco guias especializados com nomes estáveis.
Desenvolvedor: explicação curta de arquitetura, frontend, instalação, banco/deploy
e testes. Codex: regras, contratos, limites e procedimentos técnicos.

Atualize somente os guias afetados. Evite duplicar regras: use links para o
especialista. Não acrescente recaps de versões, SHAs, totais de testes, caminhos
de evidências temporárias ou narrativas de incidentes. Use Git, PR e CI para isso.
Planos locais de auditoria permanecem locais quando assim definidos pelo usuário.
