# Contexto atual do projeto

> Verificado em 17 de outubro de 2026. Antes de agir, confira Git, migrations,
> PRs e ambiente remoto; este checkpoint pode ficar desatualizado.

## Estado

- `main` e produção estão no Flyway V5, publicado pelo PR #22.
- A release oficial `v0.1.0` aponta para esse estado e inclui o JAR executável
  e um ZIP com o mesmo artefato.
- A V4 associa obras à Biblioteca Municipal e filtra os fluxos principais de
  acervo pela biblioteca ativa.
- A V5 reconcilia usuários sem vínculo com a Biblioteca Municipal e preserva
  vínculos existentes, inclusive os desativados.
- Novos cadastros locais e Google criam o vínculo institucional.
- Login local e Google autorizam pelo perfil do vínculo ativo. O perfil exibido
  ao usuário também vem desse vínculo.
- O backup da V4 foi criado antes da V5; Flyway e saúde da aplicação foram
  confirmados depois do deploy.
- A V6, ainda em `feature/identidade-biblioteca`, vincula tema e galeria de
  marca à biblioteca e preserva os dados existentes por backfill.
- Em produção, tema e marca continuam globais até a publicação da V6.
- O perfil global de `Usuario` permanece apenas como compatibilidade durante a
  transição.
- `feature/identidade-biblioteca` e `integration/multibibliotecas` estão
  sincronizadas e concentram o próximo ciclo de mudanças institucionais.
- Até o checkpoint de Obra, Edição, Exemplar e CDU, mudanças multibiblioteca
  seguem de `feature/identidade-biblioteca` para
  `integration/multibibliotecas` e depois para `develop`.

## Direção aprovada

1. Integrar e publicar a V6, verificando backup, backfill, Flyway e arquivos de
   marca da Biblioteca Municipal.
2. Resolver a biblioteca por domínio, subdomínio ou seleção de sessão.
3. Completar o isolamento dos fluxos atuais.
4. Abrir o checkpoint próprio para separar Obra, Edição, Exemplar e CDU.
5. Migrar a circulação para o novo modelo, estabilizar a API e só então
   conectar catálogos externos.

## Limites importantes

- `Usuario` é uma conta global.
- Perfil e estado dentro da instituição pertencem a
  `VinculoUsuarioBiblioteca`.
- O cliente não escolhe livremente um `bibliotecaId` para obter acesso.
- Uma biblioteca não pode ler ou alterar dados de outra.
- Migrations aplicadas não são editadas.
- Produção, exclusão de dados, merge e deploy exigem autorização explícita.
