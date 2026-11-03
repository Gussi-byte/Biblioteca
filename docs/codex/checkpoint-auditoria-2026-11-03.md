# Checkpoint primario da auditoria

- Data e hora: 2026-11-03 08:48:49 -03:00
- Repositorio: C:\Pasta_programador\Biblioteca
- Branch: feature/autenticacao-central-portal
- HEAD: ddd3c00fa2e4f41e514f9a82780237afe9f425ab
- Upstream: origin/feature/autenticacao-central-portal
- Arquivos incluidos: 675
- Alteracoes no indice: 0
- Alteracoes fora do indice: 18
- Arquivos novos: 9
- Historico Git: repository.bundle (--all)
- Worktree: worktree.tar.gz
- Restauracao temporaria validada: True
- Comparacao de conteudo por SHA-256: True
- Comparacao de indice/worktree/untracked: True
- Banco e uploads: nao incluidos; exigem backup persistente separado
- Secrets: nao incluidos

## Recuperacao

1. git clone repository.bundle Biblioteca-restaurada
2. tar -xzf worktree.tar.gz -C Biblioteca-restaurada
3. cd Biblioteca-restaurada
4. git status --porcelain=v2 --branch
5. Compare com status-porcelain-v2.txt e worktree-sha256.txt.

O indice estava limpo no checkpoint. As modificacoes rastreadas estavam fora do indice e os nove arquivos novos permaneciam nao rastreados.
