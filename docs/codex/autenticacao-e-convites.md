# Autenticação, identidade e convites

## Fronteiras do domínio

- `Usuario` representa uma conta global. E-mail e credenciais não pertencem a
  uma biblioteca específica.
- `Biblioteca` representa a instituição pública ou privada.
- `VinculoUsuarioBiblioteca` concede perfil e estado de acesso dentro de uma
  biblioteca. Suspender o vínculo não desativa a conta global.
- Um futuro `ConviteBiblioteca` deverá ser uma autorização temporária para criar
  um vínculo, nunca uma credencial de login.

Não duplique contas por biblioteca e não use o e-mail como autorização. O
servidor sempre resolve a biblioteca ativa e confirma o vínculo persistido.

## Estado vigente

O login local usa Spring Security, BCrypt e `ServicoDetalhesUsuario`. O login
Google usa OIDC, exige `email_verified` e conserva o `sub` do provedor como
identificador estável. O e-mail continua sendo dado mutável da conta.

O `Lembrar-me` local usa `PersistentTokenRepository` e a tabela Flyway
`persistent_logins`. O navegador recebe apenas um cookie `HttpOnly`; a tabela
guarda série e token aleatórios, não a senha. Validade máxima configurável: 30
dias; padrão: 14. Logout revoga a série atual. Em produção:

- `REMEMBER_ME_KEY` é obrigatória, secreta e tem ao menos 32 caracteres;
- `REMEMBER_ME_SECURE_COOKIE=true` é obrigatório sobre HTTPS;
- rotação da chave invalida todos os cookies existentes;
- ausência de chave local gera valor efêmero e seguro, com aviso explícito.

O telefone é opcional, analisado como número brasileiro e persistido em E.164
pela libphonenumber. Essa validação confirma apenas compatibilidade com o plano
de numeração; não comprova existência nem posse. Comprovação futura exige OTP
por SMS ou chamada e deve ser uma capacidade separada.

O portal global em `/` lista somente bibliotecas `PUBLICA` e ativas. A migration
V14 tornou a Biblioteca Municipal pública e definiu `PRIVADA` como padrão seguro
para novas instituições. Os atalhos validados
`/bibliotecas/{slug}/login` e `/bibliotecas/{slug}/cadastro` encaminham o slug
para as telas de acesso; slugs privados ou inativos recebem 404.

Esse encaminhamento ainda não seleciona a instituição no backend. Enquanto
`ServicoBibliotecaAtual` usar `BIBLIOTECA_SLUG_PADRAO`, o slug serve apenas como
preparação do fluxo e coincide com a Biblioteca Municipal. A próxima evolução
deve persistir a seleção no servidor e validá-la em autenticação, vínculo,
whitelabel e autorização; não usar `localStorage` como fonte de confiança.

## Fluxo futuro de convite

1. Um administrador informa um e-mail e a biblioteca de destino.
2. O servidor cria convite com hash do token, biblioteca, e-mail normalizado,
   perfil permitido, criador, expiração, uso e revogação.
3. A mensagem aponta para `/convites/{token}`. A URL identifica o convite, mas
   não autentica a pessoa nem concede acesso sozinha.
4. Conta existente segue para login; pessoa nova segue para cadastro. O token
   deve sobreviver ao redirecionamento no servidor, não em `localStorage`.
5. O vínculo só nasce depois de autenticação e confirmação de que o e-mail da
   conta corresponde ao destinatário.
6. O consumo é transacional, único e auditável. Token vencido, revogado, usado
   ou pertencente a outro e-mail é rejeitado com resposta não enumerável.

Bibliotecas públicas podem permitir cadastro e vínculo por política própria.
Bibliotecas privadas exigem convite válido. Essa política pertence à biblioteca,
não ao tipo de conta.

## Verificação de e-mail futura

Verificação de e-mail pertence à conta global. Use token aleatório de uso único,
armazene somente seu hash, limite a validade e invalide tokens anteriores ao
reenviar ou alterar o endereço. Mudança de e-mail exige nova confirmação e não
deve reaproveitar automaticamente um convite destinado a outro endereço.

Não considere consulta de DNS, API de reputação ou validação sintática como
prova de posse. Não restrinja cadastro a Gmail: contas locais, institucionais e
Google podem convergir para a mesma política de e-mail confirmado.

## Testes obrigatórios ao evoluir o fluxo

- login sem seleção não cria token persistente;
- seleção cria cookie `HttpOnly`, token revogável e autentica nova sessão;
- logout, exclusão, mudança de e-mail e rotação de chave invalidam o acesso;
- vínculo suspenso continua autenticando com papel `SUSPENSO` e sem circulação;
- convite não pode ser reutilizado, trocado entre e-mails ou aplicado em outra
  biblioteca;
- respostas não revelam se uma conta existe;
- concorrência não cria dois vínculos para o mesmo usuário e biblioteca.
