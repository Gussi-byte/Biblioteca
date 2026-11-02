# Segurança e recuperação

## Modelo de segurança

- Spring Security controla autenticação, autorização, sessão e CSRF;
- senhas usam BCrypt;
- Google OIDC exige e-mail verificado e usa `sub`;
- Remember-Me armazena token aleatório revogável, não senha;
- consultas usam JPA/JDBC parametrizado;
- Thymeleaf escapa texto e frontend prefere `textContent`;
- uploads são limitados, decodificados e reencodados;
- biblioteca/vínculo são resolvidos no servidor;
- eventos de autenticação são pseudonimizados.

Nunca registrar senha, cookie, token, segredo OAuth/CSRF, corpo completo, e-mail
ou telefone completos.

## Autenticação e convite

`Usuario` é global; acesso institucional pertence a
`VinculoUsuarioBiblioteca`. Suspensão institucional não desativa a conta.

Produção exige `REMEMBER_ME_KEY` estável e cookie `Secure`. Rotação invalida
cookies existentes. Telefone válido no plano brasileiro não comprova posse.

Convite futuro:

- token de uso único; persistir hash;
- biblioteca, destinatário, perfil, expiração, revogação e auditoria;
- autenticação e correspondência de e-mail antes do vínculo;
- consumo transacional;
- resposta não enumerável;
- privada exige convite; pública segue política.

Verificação de e-mail é capacidade da conta global. DNS, sintaxe ou reputação
não provam posse.

## Proteções e lacunas

Proteções confirmadas: CSRF, queries parametrizadas, escape, escopo
institucional nos fluxos principais, upload endurecido, rate limit local do
login, cookies explícitos, CSP Report-Only, Actions por SHA, Open Library sem URL
arbitrária e Actuator administrativo.

Prioridades pendentes:

1. logs centralizados, retenção, métricas e alertas;
2. rate limit distribuído e cobertura de cadastro/upload;
3. promover CSP somente após observar violações;
4. retenção e revisão de uploads legados;
5. container não-root, capabilities, read-only, limites e rotação;
6. Dependabot/SCA/SBOM/attestation/scan;
7. monitoramento de recursos, erros, latência, login e disco;
8. erros públicos estáveis sem `getMessage()`;
9. comprovar criptografia do banco e dumps;
10. decidir auto-hospedagem/SRI para dependências do navegador.

Segurança deve ter teste do controle e do caminho legítimo. Scanner ofensivo
somente em ambiente efêmero, dados sintéticos, taxa limitada e autorização.

## Incidente de 25/10/2026

Fatos confirmados:

- repositório original tinha packfiles/objetos ilegíveis;
- arquivos comuns continham trechos de outras linguagens;
- algumas substituições preservaram exatamente o tamanho;
- clone remoto limpo passou em `git fsck`;
- checkpoint, snapshot e cópia externa permitiram reconstrução;
- causa raiz permaneceu inconclusiva;
- o `.git` danificado nunca foi sobreposto ao clone limpo.

Hipóteses: armazenamento/filesystem, escrita interrompida, operação em massa ou
Git destrutivo. Nenhuma foi comprovada isoladamente.

Quase incidente posterior: PowerShell regravou comentários CSS com codificação
incorreta. Comparação linha a linha detectou antes do commit. Regra permanente:
UTF-8 explícito e equivalência de conteúdo; tamanho/linhas não bastam.

## Recuperação segura

1. parar escritas e preservar originais;
2. trabalhar em cópias e calcular hashes;
3. validar clone, repositório, snapshot, banco e uploads separadamente;
4. usar clone íntegro como fundação;
5. nunca copiar `.git` suspeito;
6. reaplicar somente conteúdo com procedência;
7. validar uploads pelo formato real;
8. aplicar migrations em banco isolado;
9. executar testes e fluxos críticos;
10. criar checkpoint novo somente após integridade.

Não usar `reset --hard`, `clean`, `gc`, `prune`, rebase ou force-push
como reparo. Operação destrutiva exige alvo exato, fonte de recuperação e
checkpoint.

## Barreira e checkpoints

O hook `.githooks/pre-commit` chama
`scripts/git/verificar-integridade.ps1` e bloqueia Git inválido, conflitos,
secrets, dumps, gerados, arquivos vazios, NUL, UTF-8 inválido, conteúdo cruzado e
substituições suspeitas.

A barreira não repara. CI deve repeti-la.

Checkpoint confiável: commit pequeno, testes, `git fsck`, `git diff --check`,
cópia remota autorizada, cópia externa/hash quando necessário e dump restaurável
antes de migration.

Regra 3-2-1 para material crítico: três cópias, dois meios, uma fora da máquina.
Duas letras de unidade no mesmo disco não são dois meios.

## Hardening incremental

1. baseline de endpoints, perfis, dados e ameaças;
2. cookies/headers e CSP observável;
3. auditoria, correlation ID e erros seguros;
4. resistência a abuso;
5. uploads e retenção;
6. container/rede/supply chain;
7. métricas, alertas e resposta;
8. DAST controlado convertido em teste de regressão.

Não aplicar WAF agressivo, MFA universal, antivírus pesado ou criptografia
campo-a-campo sem desenho operacional e necessidade comprovada.
