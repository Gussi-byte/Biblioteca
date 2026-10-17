# Contexto atual do projeto

> Verificado em 17 de outubro de 2026. Antes de agir, confira Git, migrations,
> PRs e ambiente remoto; este checkpoint pode ficar desatualizado.

## Estado

- Produção está no Flyway V4, publicado pelo PR #20.
- A V4 associa obras à Biblioteca Municipal e filtra os principais fluxos de
  acervo pela biblioteca ativa.
- A branch `feature/integridade-vinculos-biblioteca` prepara a V5, ainda não
  publicada. Ela reconcilia usuários sem vínculo com a Biblioteca Municipal.
- Cadastros locais e Google passam a criar o vínculo institucional.
- Login local e Google passam a autorizar pelo perfil do vínculo ativo.
- Tema, marca e demais preferências ainda são globais.
- O perfil global de `Usuario` permanece apenas como compatibilidade durante a
  transição.
- Até o checkpoint de Obra, Edição, Exemplar e CDU, mudanças multibiblioteca
  seguem de `feature/identidade-biblioteca` para
  `integration/multibibliotecas` e depois para `develop`.

## Direção aprovada

1. Integrar, publicar e verificar a V5.
2. Associar identidade visual e preferências à biblioteca.
3. Resolver a biblioteca por domínio, subdomínio ou seleção de sessão.
4. Completar o isolamento dos fluxos atuais.
5. Depois separar Obra, Edição e Exemplar.
6. Migrar circulação, estabilizar a API e só então conectar catálogos externos.

## Limites importantes

- `Usuario` é uma conta global.
- Perfil e estado dentro da instituição pertencem a
  `VinculoUsuarioBiblioteca`.
- O cliente não escolhe livremente um `bibliotecaId` para obter acesso.
- Uma biblioteca não pode ler ou alterar dados de outra.
- Migrations aplicadas não são editadas.
- Produção, exclusão de dados, merge e deploy exigem autorização explícita.
