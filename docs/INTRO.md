# Documentação

A documentação é dividida por público para evitar que um guia de uso vire um
registro operacional extenso.

## Desenvolvedor

- [Primeiros passos](desenvolvedor/Guia_Dev.md)
- [Arquitetura da aplicação](desenvolvedor/arquitetura.md)
- [Frontend](desenvolvedor/frontend.md)
- [Banco e deploy](desenvolvedor/banco-e-deploy.md)
- [Testes e contribuição](desenvolvedor/testes-e-contribuicao.md)

Esses documentos são curtos e explicam o estado vigente do código. Histórico de
branch, comandos de recuperação e controles internos não pertencem a essa área.

## Codex e automações

- [Guia operacional](codex/Guia_Codex.md)
- [Contexto e arquitetura](codex/contexto-e-arquitetura.md)
- [Workflow, qualidade e Git](codex/workflow-qualidade-git.md)
- [Frontend e pipeline](codex/frontend-e-pipeline.md)
- [Segurança e recuperação](codex/seguranca-e-recuperacao.md)

Esses documentos são deliberadamente mais técnicos. Eles registram invariantes,
gates e procedimentos de recuperação usados por pessoas e assistentes de IA.

## Regra de manutenção

Documente a decisão no arquivo mais próximo do assunto. Não repita o mesmo
procedimento em vários guias; crie um link para a fonte principal. Código,
testes, migrations e configuração continuam sendo a fonte de verdade.
