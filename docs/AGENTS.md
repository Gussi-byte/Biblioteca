## Política permanente de documentação

A documentação do Portal da Biblioteca possui caráter descritivo e normativo, não cronológico.

A pasta `docs/desenvolvedor/` deve apresentar informações simples, objetivas e suficientes para que um novo desenvolvedor compreenda a arquitetura, configure o ambiente, execute o projeto e contribua com seu desenvolvimento.

A pasta `docs/codex/` deve estabelecer os padrões arquiteturais, princípios de engenharia de software, contratos de negócio, regras de segurança e procedimentos obrigatórios de desenvolvimento, validação e publicação.

É proibido transformar esses documentos em diários de execução.

Não adicionar:

- Histórico de sessões de desenvolvimento.
- Checkpoints temporários.
- Relações de arquivos modificados.
- Resultados pontuais de testes.
- Hashes de commits e informações temporárias de branches.
- Relatórios de otimizações realizadas.
- Narrativas de problemas já resolvidos.
- Informações redundantes existentes em outros documentos.

Ao concluir uma atividade, atualizar a documentação somente quando houver alteração efetiva de arquitetura, tecnologia, contrato, regra, procedimento ou padrão de desenvolvimento.

Se nenhuma dessas condições ocorrer, nenhuma alteração documental será necessária.

O histórico pertence ao Git, às Pull Requests, às Issues e ao CI/CD.

A documentação deve ensinar como o projeto funciona e orientar como ele deve continuar sendo desenvolvido.