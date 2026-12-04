# Documentação do projeto

Referência do código candidato: **0.5.4**. Fluxo principal de integridade consolidado
localmente em 30/11/2026; produção, testes e pendências constam do
[checkpoint](codex/contexto-e-arquitetura.md#checkpoint).

São **cinco guias por público**. Comece pelo assunto da sua atividade;
não é necessário ler toda a pasta para executar a aplicação.

## Desenvolvedores — instruções diretas

| Guia | Quando consultar |
| --- | --- |
| [Instalar e executar](desenvolvedor/Guia_Dev.md) | Download, requisitos, configuração de exemplo e primeira execução |
| [Arquitetura](desenvolvedor/arquitetura.md) | Fluxos, camadas e classes principais |
| [Frontend](desenvolvedor/frontend.md) | HTML, ES Modules, CSS e revisão visual |
| [Banco e deploy](desenvolvedor/banco-e-deploy.md) | Migrations, portas, secrets e persistência |
| [Testes e contribuição](desenvolvedor/testes-e-contribuicao.md) | Validar e preparar uma mudança |

## Codex — contratos e coordenação técnica

| Guia | Responsabilidade |
| --- | --- |
| [Guia Codex](codex/Guia_Codex.md) | Pilares, autorização e protocolo de trabalho |
| [Contexto e arquitetura](codex/contexto-e-arquitetura.md) | Checkpoint único, implementação, limites e próximos passos |
| [Frontend e pipeline de assets](codex/frontend-e-pipeline.md) | Contratos de interface, acessibilidade e compilação |
| [Segurança e recuperação](codex/seguranca-e-recuperacao.md) | Controles, riscos, incidentes e recuperação |
| [Workflow, qualidade e Git](codex/workflow-qualidade-git.md) | CI/CD, evidências da auditoria, integração e liberação |

## Como manter

- Instalação tem uma única fonte: `desenvolvedor/Guia_Dev.md`.
- Estado e resultados mais recentes ficam somente no checkpoint técnico.
- Atualize o guia responsável; evite novos relatórios para repetir o mesmo assunto.
- Evidências históricas devem ter data e revisão. Não apresentá-las como testes novos.
- Separe publicado, validado localmente e planejado.
- Nunca documente credenciais reais, dados pessoais, dumps ou logs privados.
- Relatório local ignorado não pode ser a única fonte de uma regra para quem clonar.
- Os cinco guias de cada público são a referência atual; números históricos mantêm sua data.
- Código, configuração e testes determinam o comportamento; divergências exigem revisão.
