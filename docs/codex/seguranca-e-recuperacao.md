# Segurança e recuperação

## Modelo de ameaça resumido

Superfícies principais:

- portal, cadastro, login local e OAuth;
- APIs autenticadas e administrativas;
- upload de capa, avatar e identidade visual;
- cookies de sessão e Remember-Me;
- PostgreSQL, Flyway, dumps e uploads persistentes;
- Open Library, Google OIDC, GHCR, GitHub Actions e SSH;
- navegador, templates e JavaScript.

Perfis institucionais: `LEITOR`, `BIBLIOTECARIO` e `ADMINISTRADOR`. Autoridade
é contextual à biblioteca. Um papel futuro do portal será separado.

## Controles confirmados

- Spring Security com CSRF e autorização por método/rota;
- BCrypt para senhas;
- Google OIDC com e-mail verificado e identificação por `sub`;
- sessão com troca de ID, cookie HttpOnly/SameSite e sem URL rewriting;
- Remember-Me JDBC revogável, chave externa e cookie configurável como Secure;
- rate limit local para falhas de login por conta/origem;
- eventos de autenticação pseudonimizados;
- JPA/JDBC parametrizado;
- Thymeleaf escapa texto e JavaScript prefere `textContent`;
- upload validado por conteúdo, dimensão e recodificação;
- CSRF também na seleção efetiva de biblioteca;
- Open Library sem URL arbitrária do usuário;
- GitHub Actions de terceiros fixadas por SHA;
- Actuator restrito a administrador;
- barreira local/CI para secrets, dumps, conflitos e corrupção textual.

Nunca registrar senha, token, cookie, segredo OAuth/CSRF, corpo completo ou dado
pessoal em claro. E-mail/telefone só aparecem em fluxo autorizado.

## Riscos residuais priorizados

1. CSP permanece `Report-Only` e permite estilo inline;
2. rate limit é em memória, reinicia e não coordena múltiplas instâncias;
3. logs não possuem centralização, retenção, métricas e alertas completos;
4. container runtime ainda não declara usuário não-root, filesystem read-only,
   capabilities ou limites de recurso;
5. porta PostgreSQL é publicada no host e depende de firewall/rede do servidor;
6. SCA Maven, Dependabot, SBOM, attestation e scan de imagem não estão no CI;
7. criptografia de volume, banco e dumps não foi comprovada pelo repositório;
8. rollback de imagem não reverte migration;
9. contexto ausente ainda possui fallbacks de compatibilidade a remover;
10. concorrência do primeiro vínculo precisa de teste dedicado;
11. minimização de DTOs e mensagens públicas exige revisão contínua;
12. monitoramento de CPU, memória, disco, latência e erros ainda é externo.

Não declarar ausência de SQLi, XSS, SSRF ou corrupção apenas porque os testes
atuais passaram. O correto é registrar controles testados e cobertura limitada.

## Autenticação, convites e privacidade

Conta é global; vínculo é institucional. Suspender vínculo não deve desativar a
identidade central. Produção exige `REMEMBER_ME_KEY` estável com pelo menos 32
caracteres e cookies Secure sob HTTPS; rotação invalida logins lembrados.

Convite privado futuro:

- token aleatório de uso único; persistir somente hash;
- biblioteca, e-mail normalizado, perfil, criador, expiração e revogação;
- autenticação e correspondência de e-mail antes do consumo;
- consumo transacional e auditável;
- respostas que não enumerem contas;
- revogação e reenvio controlados.

Sintaxe, DNS e libphonenumber melhoram qualidade, mas não comprovam posse de
e-mail ou telefone.

## Teste ofensivo controlado

DAST, Nikto, Gobuster ou payloads de injeção somente com:

- ambiente local/efêmero e autorização explícita;
- dados sintéticos e backup descartável;
- alvo e taxa limitados;
- nenhuma infraestrutura de terceiros;
- logs e critério de interrupção;
- achado convertido em teste de regressão.

Console do navegador permite JavaScript por definição e não demonstra XSS. XSS
exige entrada controlada atravessando a aplicação e executando em outro contexto
ou sessão.

## Incidente de corrupção de 25/10/2026

Fatos preservados:

- o repositório original tinha objetos/packfiles ilegíveis;
- arquivos comuns continham trechos de outras linguagens;
- clone remoto limpo passou em `git fsck`;
- checkpoints e cópia externa permitiram reconstrução;
- `.git` suspeito não foi sobreposto ao clone íntegro;
- causa raiz permaneceu inconclusiva.

Hipóteses: armazenamento/filesystem, escrita interrompida, operação em massa ou
comando Git destrutivo. Não escolher uma causa sem evidência.

Quase incidente posterior: uma regravação PowerShell alterou codificação de CSS.
Regra permanente: UTF-8 explícito e comparação de conteúdo; tamanho e contagem
de linhas não provam integridade.

## Recuperação segura

1. parar escritas e preservar originais;
2. calcular hashes e trabalhar em cópia;
3. validar Git, fonte, banco e uploads separadamente;
4. usar clone íntegro como fundação;
5. nunca copiar `.git` suspeito;
6. reaplicar somente conteúdo com procedência;
7. validar uploads pelo formato real;
8. aplicar migrations em banco isolado;
9. testar fluxos críticos;
10. gerar novo checkpoint após a recuperação.

Evitar `reset --hard`, `clean`, `gc`, `prune`, rebase e force-push como método de
reparo. Operação destrutiva exige alvo exato e recuperação comprovada.

## Backups

Código, banco e uploads são estados diferentes:

- Git remoto protege histórico versionado;
- imagem GHCR protege artefato de aplicação;
- dump protege dados relacionais;
- cópia de uploads protege arquivos enviados.

Aplicar regra 3-2-1 ao material crítico. Duas letras de unidade no mesmo disco
não são dois meios. Backup no mesmo volume não protege contra falha do volume.
