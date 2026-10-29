# Documentação

A documentação é dividida por público para evitar que um guia de uso vire um
registro operacional extenso.

## Desenvolvedor

- [Primeiros passos](desenvolvedor/Guia_Dev.md)
- [Arquitetura da aplicação](desenvolvedor/arquitetura.md)
- [Arquitetura CSS](desenvolvedor/arquitetura-css.md)
- [Classes e responsabilidades](desenvolvedor/classes.md)
- [Testes e verificações](desenvolvedor/testes.md)
- [Banco de dados e Flyway](desenvolvedor/banco-de-dados.md)

Esses documentos são curtos e explicam o estado vigente do código. Histórico de
branch, comandos de recuperação e controles internos não pertencem a essa área.

## Codex e automações

- [Guia operacional](codex/Guia_Codex.md)
- [Contexto atual](codex/contexto-do-projeto.md)
- [Nomenclatura](codex/nomenclatura.md)
- [CSS e pipeline](codex/css-e-pipeline.md)
- [Git e pull requests](codex/git-e-prs.md)
- [Workflow seguro](codex/workflow.md)
- [Autenticação, identidade e convites](codex/autenticacao-e-convites.md)
- [Incidentes críticos](codex/incidentes-criticos.md)

Esses documentos são deliberadamente mais técnicos. Eles registram invariantes,
gates e procedimentos de recuperação usados por pessoas e assistentes de IA.

## Regra de manutenção

Documente a decisão no arquivo mais próximo do assunto. Não repita o mesmo
procedimento em vários guias; crie um link para a fonte principal. Código,
testes, migrations e configuração continuam sendo a fonte de verdade.
