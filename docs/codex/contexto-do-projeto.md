# Contexto atual do projeto

> Verificado em 17 de outubro de 2026. Antes de agir, confira Git, migrations,
> PRs e ambiente remoto; este checkpoint pode ficar desatualizado.

## Estado

- `main` e produção estão no Flyway V4, publicado pelo PR #20.
- `develop` contém a V5, integrada e validada pelo PR #21, mas ainda não
  publicada em produção.
- A V4 associa obras à Biblioteca Municipal e filtra os fluxos principais de
  acervo pela biblioteca ativa.
- A V5 reconcilia usuários sem vínculo com a Biblioteca Municipal e preserva
  vínculos existentes, inclusive os desativados.
- Novos cadastros locais e Google criam o vínculo institucional.
- Login local e Google autorizam pelo perfil do vínculo ativo. O perfil exibido
  ao usuário também vem desse vínculo.
- O deploy está preparado para gerar o backup da V4 antes de aplicar a V5 e
  validar o histórico do Flyway após a inicialização.
- A suíte local e o CI do PR #21 foram concluídos sem falhas.
- Tema, marca e demais preferências ainda são globais.
- O perfil global de `Usuario` permanece apenas como compatibilidade durante a
  transição.
- `feature/identidade-biblioteca` e `integration/multibibliotecas` estão
  sincronizadas e concentram o próximo ciclo de mudanças institucionais.
- Até o checkpoint de Obra, Edição, Exemplar e CDU, mudanças multibiblioteca
  seguem de `feature/identidade-biblioteca` para
  `integration/multibibliotecas` e depois para `develop`.

## Direção aprovada

1. Publicar `develop` em `main` e verificar backup, Flyway V5 e saúde da
   aplicação em produção.
2. Associar identidade visual e preferências à biblioteca.
3. Resolver a biblioteca por domínio, subdomínio ou seleção de sessão.
4. Completar o isolamento dos fluxos atuais.
5. Abrir o checkpoint próprio para separar Obra, Edição, Exemplar e CDU.
6. Migrar a circulação para o novo modelo, estabilizar a API e só então
   conectar catálogos externos.

## Limites importantes

- `Usuario` é uma conta global.
- Perfil e estado dentro da instituição pertencem a
  `VinculoUsuarioBiblioteca`.
- O cliente não escolhe livremente um `bibliotecaId` para obter acesso.
- Uma biblioteca não pode ler ou alterar dados de outra.
- Migrations aplicadas não são editadas.
- Produção, exclusão de dados, merge e deploy exigem autorização explícita.
