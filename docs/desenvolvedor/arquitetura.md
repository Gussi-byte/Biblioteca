# Arquitetura

## Visão geral

A Biblioteca Digital é um monólito modular Spring Boot com dois contextos de
interface:

- **Portal de Bibliotecas:** identidade central, autenticação e descoberta de
  instituições;
- **Biblioteca:** catálogo, acervo, circulação, usuários e identidade white
  label de cada instituição.

Tecnologias principais: Java 26, Spring Boot 4.1, Spring Security, Thymeleaf,
Data JPA, Flyway, PostgreSQL, JavaScript ES Modules e Lightning CSS.

## Organização do backend

O código usa package-by-feature. Cada módulo pode conter `dominio`,
`aplicacao`, `persistencia`, `web` e `configuracao` conforme necessário.

| Módulo | Responsabilidade |
| --- | --- |
| `biblioteca` | instituição, visibilidade, portal e vínculo institucional |
| `usuario` | identidade global, autenticação, perfil e gestão |
| `catalogo` | obra bibliográfica, edição e integração catalográfica |
| `acervo` | registro e exemplar pertencentes a uma biblioteca |
| `emprestimo` | empréstimo, devolução e renovação |
| `reserva` | solicitação e decisão administrativa |
| `notificacao` | mensagens e lembretes ao usuário |
| `preferencia` | tema e identidade visual white label |
| `integracao` | referências de serviços externos |
| `compartilhado` | contratos transversais sem regra de negócio |
| `configuracao` | segurança, tempo, web e propriedades globais |

A separação é pragmática, não microserviços. Entidades ainda usam JPA e alguns
módulos possuem dependências cruzadas que devem ser reduzidas incrementalmente.

## Identidade e multibiblioteca

`Usuario` representa a conta global do portal.
`VinculoUsuarioBiblioteca` contém perfil e estado dentro de uma instituição.
Assim, a mesma pessoa pode ser leitora em uma biblioteca e administradora em
outra.

O servidor resolve a biblioteca ativa e o vínculo; um `bibliotecaId` enviado
pelo navegador nunca é autorização. Bibliotecas públicas podem criar vínculo
`LEITOR` no primeiro acesso. Bibliotecas privadas exigirão convite ou aprovação.

O cadastro comum cria sempre um leitor. Na biblioteca padrão há compatibilidade
para preservar o perfil de contas administrativas legadas; nas demais, um novo
vínculo começa como leitor. Entrar novamente não altera o perfil nem reativa
um vínculo suspenso.

Cadastro e login local/Google mantêm a conta no portal, sem criar vínculo nem
conceder cargo institucional. Somente clicar em “Entrar na biblioteca”, já
autenticado, cria ou recupera o vínculo. “Voltar ao portal” preserva a sessão;
“Sair da conta” no portal encerra o login.

A foto pertence à conta global: altere-a pelo ícone de câmera no painel da conta
do portal. O recorte é circular e a mesma imagem aparece nas bibliotecas.
O perfil da biblioteca apenas exibe a foto. Remover uma foto personalizada
restaura a imagem do Google, quando disponível, ou as iniciais.

A gestão local lista somente pessoas vinculadas àquela biblioteca, incluindo
as suspensas. “Remover vínculo” preserva a conta global e outras bibliotecas,
mas apaga o histórico local encerrado. Empréstimos ativos e reservas em andamento
impedem a remoção. Notificações ainda são globais e são preservadas.

O papel administrativo do portal ainda é uma evolução futura e não equivale a
`ADMINISTRADOR` de todas as bibliotecas.

## Catálogo, acervo e circulação

- catálogo descreve obras e edições compartilháveis;
- acervo vincula edição, biblioteca, registro e exemplares físicos;
- reserva solicita uma obra disponível no contexto institucional;
- empréstimo atende circulação direta ou uma reserva aprovada;
- devolução e renovação preservam histórico e regras de acesso.

Operações críticas usam transação, filtros por biblioteca e, quando necessário,
locks de persistência.

## Segurança resumida

- senhas com BCrypt;
- autenticação local e Google OIDC;
- CSRF ativo;
- autorização por rota, método e perfil;
- sessão protegida contra fixation;
- Remember-Me persistente e revogável;
- queries parametrizadas;
- uploads decodificados e reencodados;
- limitação local de tentativas de login;
- logs de autenticação pseudonimizados.

Consulte a documentação Codex para riscos residuais e recuperação.

## Dados e integrações

PostgreSQL é o banco operacional. Flyway é a única fonte do schema; Hibernate
usa `ddl-auto=validate`. Uploads ficam fora do classpath. Integrações externas:

- Google OIDC, opcional no desenvolvimento;
- Open Library e Covers Open Library, com URLs fixas e timeouts.
