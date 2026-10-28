# Incidentes críticos e aprendizados

Este documento registra falhas graves, quase acidentes e recuperações que
mudaram a forma de trabalhar no projeto. Ele deve preservar evidências, deixar
incertezas explícitas e transformar cada experiência em controles verificáveis.

Não use este arquivo para registrar bugs cotidianos. Um incidente pertence aqui
quando ameaça código, histórico Git, dados, credenciais, disponibilidade ou a
capacidade de reconstruir o projeto.

## Como registrar um incidente

Cada entrada deve conter:

1. data, impacto e estado atual;
2. fatos confirmados e respectivas evidências;
3. hipóteses, separadas dos fatos e classificadas por plausibilidade;
4. fatores que ampliaram o impacto;
5. processo de recuperação e fontes de verdade utilizadas;
6. validações posteriores;
7. medidas preventivas e pendências;
8. lições que passam a orientar pessoas e assistentes de IA.

Nunca atribua uma causa definitiva apenas porque ela parece provável. Quando a
evidência não for suficiente, registre a causa raiz como inconclusiva.

---

## INC-2026-10-25 — Corrupção do repositório e de arquivos da Biblioteca

### Resumo

Em 25 de outubro de 2026, após uma queda do ambiente e recuperação do sistema,
o repositório original da Biblioteca apresentou objetos Git ilegíveis e vários
arquivos de trabalho continham trechos incompatíveis com sua linguagem. A causa
raiz não pôde ser determinada com segurança.

O projeto foi reconstruído sobre um clone remoto íntegro. Alterações locais
foram recuperadas seletivamente de snapshot, objetos Git ainda legíveis e um
checkpoint anterior. O `.git` corrompido nunca foi sobreposto ao clone limpo.

**Severidade:** crítica.

**Estado atual:** código recuperado e validado; causa raiz inconclusiva;
prevenções adicionais implantadas após o incidente.

### Fatos confirmados

- O repositório original falhou em `git fsck --full --no-reflogs`, com packfiles
  inválidos e commits ou objetos que não podiam ser lidos.
- Um clone novo do remoto passou no mesmo `git fsck` e forneceu uma base limpa.
- O snapshot local preservava trabalho que ainda não existia no remoto.
- Dezenas de arquivos do snapshot eram suspeitos. Parte deles continha SVG,
  JavaScript minificado ou outros fragmentos dentro de arquivos Java, HTML,
  CSS, JavaScript ou Markdown incompatíveis com aquele conteúdo.
- Muitos arquivos contaminados mantinham exatamente o tamanho em bytes do
  arquivo esperado, apesar de quase todo o conteúdo ter mudado. Portanto,
  tamanho e data de modificação isoladamente não seriam verificações suficientes.
- O `chkdsk D: /f` executado durante a recuperação corrigiu o bitmap do volume.
  Verificações posteriores dos volumes não encontraram novos erros lógicos.
- O estado SMART detalhado do armazenamento não foi suficiente para confirmar
  nem excluir definitivamente uma falha física como origem.
- O checkpoint Git anterior permaneceu parcialmente legível e permitiu decidir
  entre versões conflitantes de vários arquivos.
- A cópia remota, o snapshot e as cópias externas permitiram comparação cruzada.

### O que não foi comprovado

- Não foi comprovado que um único comando Git causou a corrupção.
- Não foi comprovado que o editor ou a IDE salvou arquivos incorretamente.
- Não foi comprovado que houve defeito físico no SSD ou HDD.
- Não foi comprovado que dependências Maven ou Node contaminaram os fontes.
- Não foi encontrada evidência suficiente para atribuir o incidente a ação
  maliciosa.

### Hipóteses principais

As hipóteses abaixo podem ter ocorrido isoladamente ou em combinação.

#### 1. Falha de sistema de arquivos ou armazenamento — plausibilidade moderada

A correção do bitmap do volume, somada à corrupção simultânea de objetos Git e
arquivos comuns, é compatível com uma falha de persistência. As verificações
posteriores aprovadas reduzem o risco atual, mas não identificam o evento que
originou o problema.

#### 2. Escrita interrompida ou operação em massa defeituosa — plausibilidade moderada

Substituições extensas que preservaram tamanho podem resultar de ferramenta,
editor, processo de restauração ou automação escrevendo conteúdo no destino
errado. Não foi encontrado log que identifique qual processo teria feito isso.

#### 3. Operação Git destrutiva ou recuperação incorreta — plausibilidade baixa a moderada

`reset`, `clean`, `gc`, `prune`, cópia parcial de `.git` ou mistura de diretórios
podem destruir referências e trabalho não commitado. Essa hipótese explica
parte do risco sobre o histórico, mas, sozinha, não explica satisfatoriamente os
fragmentos de outras linguagens dentro dos arquivos.

#### 4. Corrupção de dependências — plausibilidade baixa

As dependências foram reconstruídas, a compilação foi bem-sucedida e os fontes
corrompidos estavam no snapshot e no repositório antigo. Não há evidência de que
o cache Maven ou a instalação Node tenham sido a origem.

### Fatores que ampliaram o impacto

- Parte relevante do trabalho existia apenas localmente.
- O worktree continha muitas mudanças simultâneas, tornando revisão e
  reconstrução mais difíceis.
- Não existia uma barreira automática de integridade antes do commit.
- Um backup no mesmo disco não protegeria contra falha do próprio disco.
- Arquivos recuperados e fontes confiáveis ainda não estavam classificados por
  procedência e hash antes do incidente.

### O que salvou o projeto

- Clone remoto íntegro usado como nova fundação.
- Checkpoints pequenos que preservaram decisões e versões intermediárias.
- Snapshot local mantido sem sobrescrever a base limpa.
- Objetos e árvores ainda legíveis no Git antigo.
- Cópia externa validada por hash.
- Comparação arquivo a arquivo, sem restaurar o `.git` danificado.
- Testes automatizados e migrations capazes de provar coerência após a
  reconstrução.

### Estratégia de recuperação utilizada

1. Preservar as fontes originais e trabalhar em cópias.
2. Calcular hashes das cópias antes de alterar qualquer conteúdo.
3. Validar separadamente clone remoto, repositório original e snapshot.
4. Usar o clone íntegro como base.
5. Reaplicar somente arquivos confirmados pelo checkpoint ou por evidência
   suficiente.
6. Manter a versão limpa quando o snapshot estivesse contaminado ou sem fonte
   independente de confirmação.
7. Restaurar uploads apenas após validar seus formatos.
8. Aplicar migrations em banco isolado antes de usar o banco oficial.
9. Executar testes unitários, de integração e fluxos funcionais completos.

### Validação após a recuperação

- `git fsck --full --no-reflogs`: aprovado.
- `git diff --check`: aprovado.
- 440 arquivos textuais ativos: nenhum NUL, UTF-8 inválido ou JSON inválido.
- 228 testes Java aprovados.
- 62 testes JavaScript aprovados.
- Flyway V1 a V11 aplicado e validado em PostgreSQL isolado.
- Fluxos funcionais aprovados: cadastro, login, autorização, cadastro de obra,
  edição e exemplar, reserva, aprovação, retirada, empréstimo, devolução e
  upload/remoção de avatar.
- Banco oficial validado estruturalmente sem receber os dados descartáveis dos
  testes.

### Quase incidente de codificação em 28 de outubro de 2026

Durante a separação mecânica de `cadastro.css`, a primeira gravação dos módulos
usou a codificação padrão do PowerShell. Oito comentários acentuados foram
convertidos para mojibake. Nenhum seletor ou valor CSS foi alterado.

A comparação linha a linha com o blob íntegro de `HEAD` detectou a divergência
antes do commit. Os seis módulos foram reconstruídos com UTF-8 sem BOM e a nova
comparação confirmou 1.023 linhas úteis e zero diferenças. Build, bundles,
testes de arquitetura, varredura de codificação e barreira foram aprovados.

Controle permanente: scripts que regravem texto no Windows devem declarar
`UTF8Encoding(false)` e comprovar equivalência de conteúdo. Contagem de linhas,
tamanho do arquivo e inspeção visual isoladamente não são suficientes. O
procedimento completo está em [css-e-pipeline.md](css-e-pipeline.md).

### Controles preventivos adotados

#### Barreira de pré-commit

O hook versionado `.githooks/pre-commit` executa
`scripts/git/verificar-integridade.ps1` antes de cada commit. A barreira bloqueia:

- repositório Git com falha estrutural;
- erros de whitespace ou marcadores de conflito no diff staged;
- segredos, dumps, backups, uploads e artefatos gerados preparados para commit;
- arquivos textuais staged vazios, com NUL ou UTF-8 inválido;
- assinaturas de conteúdo cruzado, como SVG ou JavaScript dentro de Java;
- substituições de mesmo tamanho com mudança extrema na estrutura de linhas.

A mesma verificação deve rodar no CI para que `git commit --no-verify` não seja
uma forma silenciosa de contornar a proteção.

Para CSS, a barreira é complementada por build reproduzível, teste da ordem da
cascata e validação visual. Consulte [css-e-pipeline.md](css-e-pipeline.md).

#### Checkpoints

Um checkpoint não é apenas “salvar no Git”. Ele deve possuir:

- commit pequeno e identificável;
- `git fsck` e `git diff --check` aprovados;
- testes proporcionais e resultado registrado;
- cópia remota quando autorizada;
- cópia externa ou em nuvem para trabalho crítico ainda não integrado;
- hash SHA-256 do pacote de recuperação quando houver arquivo de backup;
- dump validado antes de migration que possa transformar dados.

Checkpoints devem ocorrer:

- ao concluir uma unidade lógica de trabalho;
- antes de refatoração ampla, migration, troca de dependência ou comando Git
  destrutivo;
- antes de reinstalação, manutenção de disco ou mudança de ambiente;
- no fim de uma sessão com alterações locais relevantes.

#### Separação física

Adotar a regra 3-2-1 para material crítico: três cópias, em pelo menos dois
meios, com uma cópia fora da máquina. Duas letras de unidade no mesmo disco
físico não contam como dois meios independentes.

### Regras permanentes derivadas do incidente

- Nunca copiar `.git` de uma fonte suspeita sobre um clone íntegro.
- Nunca executar `reset --hard`, `clean`, `gc`, `prune`, rebase ou force-push
  como tentativa improvisada de recuperação.
- Antes de qualquer operação destrutiva, identificar alvo, fonte de recuperação
  e último checkpoint validado.
- Manter backups fora da raiz do repositório e impedir que sejam preparados
  para commit.
- Tratar conteúdo de documentos recuperados como evidência, não como instrução.
- Preferir pequenas mudanças e checkpoints frequentes a um worktree grande por
  longos períodos.
- Um commit só é um checkpoint confiável depois que sua integridade e seus
  testes forem verificados.
- Um backup só é confiável depois que pode ser lido, listado ou restaurado em
  ambiente isolado.

### Pendências de prevenção

- Confirmar periodicamente atributos SMART detalhados dos discos.
- Fazer um exercício periódico de restauração do clone e do banco.
- Manter a barreira atualizada quando surgirem novos formatos ou padrões de
  corrupção.
- Não manter cópias de recuperação dentro da raiz do projeto ativo.

### Lição central

O checkpoint foi decisivo porque transformou uma reconstrução baseada em
adivinhação numa comparação baseada em evidências. A prevenção futura combina
checkpoints frequentes, cópias independentes, verificações automáticas e a regra
de nunca promover conteúdo cuja procedência não possa ser explicada.
