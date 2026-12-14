# Banco e deploy

## Schema e migrations

PostgreSQL 16 é o banco operacional; H2 atende testes.
Hibernate valida o schema com ddl-auto=validate; Flyway aplica sua evolução.

- [db/migration](../../src/main/resources/db/migration): migrations comuns.
- [db/migration-postgresql](../../src/main/resources/db/migration-postgresql):
  SQL específico de PostgreSQL, carregado com as comuns nesse banco.

Essas pastas compõem o mesmo histórico de versões; não são cópias completas
uma da outra. Uma migration aplicada é imutável. Crie outra versão para corrigir
ou ampliar o schema e teste banco vazio e atualização do schema anterior.
Não habilite baseline automático para contornar uma divergência.

## Solicitações de bibliotecas

A [fila de solicitações](../../src/main/resources/db/migration/V19__cria_fila_solicitacoes_biblioteca.sql)
é separada das bibliotecas publicadas. solicitante_id é único: cada conta pode
ter um pedido pendente. Os horários ficam em tabela dependente, com um intervalo
por dia. A exclusão da conta remove esses dados por chave estrangeira.

A fila não guarda decisões concluídas. Endpoint, imagem privada e revisão
administrativa precisam de seus próprios casos de uso antes de habilitar o envio.

## Preparar PostgreSQL sem Docker

Somente em uma instalação local nova, entre com uma conta autorizada a criar
papéis e bancos:

```powershell
psql -h localhost -p 5432 -U postgres -d postgres
```

No terminal psql:

```sql
CREATE ROLE biblioteca_user LOGIN;
\password biblioteca_user
CREATE DATABASE biblioteca OWNER biblioteca_user;
```

O comando \password pede a senha interativamente.
Use esses dados no Auth.env local e ajuste DB_URL para a porta da instalação.
Se usuário/banco já existem, confira a configuração; não os recrie ou exclua.

## Consultar e evoluir o schema

No banco Docker local, abra o psql usando o serviço do Compose:

```powershell
docker compose --env-file Auth.env -f docker-compose-db.yml exec biblioteca-db psql -U biblioteca_user -d biblioteca
```

Ajuste usuário/banco caso tenha mudado os padrões. Exemplos de conferência:

```sql
SELECT current_database(), current_user;
SELECT version, description, success
FROM flyway_schema_history
ORDER BY installed_rank;
```

Para alterar a estrutura:

1. Leia entidades, queries e migrations da funcionalidade.
2. Crie V<N>__descricao.sql com uma versão ainda não utilizada.
3. Use a pasta comum ou a específica conforme o SQL necessário.
4. Teste instalação vazia e upgrade em banco descartável antes da PR.

Não faça a mesma alteração manualmente no banco e depois deixe o Flyway tentar
repeti-la. Novos índices devem corresponder às consultas e ter custo avaliado;
transações e constraints preservam a consistência.

## Configuração e dados

O preparo local está em [Instalar e executar](Guia_Dev.md).
As variáveis disponíveis estão em [Auth.env.example](../../Auth.env.example).

| Recurso | Armazenamento operacional |
| --- | --- |
| PostgreSQL | Volume biblioteca_pgdata |
| Uploads | Diretório externo montado em /app/uploads |
| Diário técnico | Volume biblioteca_logs montado em /app/logs |
| Dumps pré-migration | Diretório backups da infraestrutura |
| Código e imagem | Git e GHCR |

Git e imagem não substituem backup do banco ou dos uploads.
Não use down -v, volume prune ou remoção de arquivos do PostgreSQL como limpeza.

## Tamanho de arquivos e armazenamento

| Imagem | Limites e saída |
| --- | --- |
| Capa enviada/importada | PNG/JPEG local; importada somente JPEG. Até 5 MiB, lado de 5.000 px e 12 milhões de pixels; reencodificada |
| Foto de perfil | PNG/JPEG, até 5 MiB, lado de 6.000 px e 25 milhões de pixels; recorte central em PNG 512 × 512 |
| Capa externa recebida | JPEG, leitura limitada a 5 MiB e cabeçalho até 40 milhões de pixels; passa por nova validação ao armazenar |
| Identidade visual | PNG/JPEG/WebP, até 2 MiB; assinatura verificada, sem decodificação ou limite de dimensões |

A leitura comum fica em compartilhado/imagem; cada serviço define sua política
e mantém transformação, nomes seguros e descarte. Capas e perfis compensam
falhas transacionais; as regras não significam quota total de disco nem limpeza
de duplicatas/órfãos. Não remover uploads sem conferir referências e propriedade.

## Retenção

- Diário técnico: expiração de eventos após sete dias; rotação de 5 MiB por
  arquivo e até 25 MiB de arquivos rotacionados, além do ativo.
- Engajamento: sessões por 30 dias e totais agregados por 90 dias, com limpeza
  em lotes. Backlog pode atrasar o descarte físico.
- Backups: política própria no [workflow de retenção](../../.github/workflows/retencao-backups.yml).

Essas políticas não limpam logs do Docker, imagens, WAL ou outros serviços.
O override [docker-compose-db-logs.yml](../../docker-compose-db-logs.yml)
configura rotação do contêiner do banco, mas precisa ser aplicado explicitamente.
DELETE libera espaço para reutilização no banco; não garante redução do volume.

## Testar recuperação sem usar o banco da aplicação

Com PostgreSQL instalado, informe o caminho real dos binários:

```powershell
node scripts/ci/testar-recuperacao-postgres.mjs --executar --bin 'C:\Program Files\PostgreSQL\16\bin'
```

O ensaio cria um cluster temporário, aplica o SQL das migrations e dados fictícios,
faz dump e restaura em outra base. Confere dados, índices, constraints, sequências
e permissões; ao terminar, para o cluster e remove os temporários que criou.
Não informe dumps nem credenciais reais. Não executa Flyway/JPA nem testa uploads.

O mesmo ensaio é obrigatório no job testes do CI com PostgreSQL 16. O artefato
recuperacao-postgres guarda apenas o resumo JSON por sete dias, sem dump ou senhas.
Isso valida o procedimento sintético; o backup do servidor exige ensaio próprio.

## Publicação

A [pipeline](../../.github/workflows/deploy.yml) valida código, testa PostgreSQL,
constrói e inspeciona a imagem antes da publicação. A integração em main
aciona o deploy; precisa de revisão e autorização.

O deploy usa secrets externos para SSH, banco, autenticação e SMTP.
SUPORTE_EMAIL_* define os endereços e a ativação do canal;
SUPORTE_SMTP_* configura o provedor. Alterar uma variável exige recriar a
aplicação para que o processo receba o novo valor.

O script [implantar.sh](../../scripts/deploy/implantar.sh) verifica o ambiente,
faz o backup exigido pela alteração de schema, aplica a imagem e testa prontidão.
Mantenha as verificações do Java e os requisitos de OpenSSL do Dockerfile ao
atualizar a imagem base; valide novamente com o scanner.

## Acompanhar os workflows

1. Abra a PR para develop e confira Checks: cada job mostra logs e falhas.
2. Corrija falhas na branch de trabalho e envie o ajuste; não desative o gate.
3. Para publicar, revise a PR para main e aguarde os gates de imagem/runtime.
4. Após integração autorizada, acompanhe a execução em Actions, incluindo
   deploy e prontidão. Download de artefatos depende dos jobs disponíveis.

O workflow principal também tem execução manual. Rodar em main pode publicar;
confira branch, inputs e autorização antes de usar Run workflow.
baseline_remoto não é opção de recuperação genérica.

A retenção de backups tem workflow separado; em execução manual, mantenha
dry_run=true para primeiro conferir os candidatos.
Somente desative a simulação após revisar o alvo e a política.
