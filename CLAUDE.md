# PulseAPI — instruções para o Claude Code

## Objetivo deste arquivo

Este arquivo é a porta de entrada para qualquer trabalho assistido por IA no PulseAPI. Antes de planejar ou alterar código, leia os documentos abaixo:

- `docs/PROJECT_CONTEXT.md`
- `docs/ARCHITECTURE.md`
- `docs/DECISIONS.md`
- `docs/BACKLOG.md`
- `docs/DEVELOPMENT_RULES.md`
- `docs/VALIDATION.md`

Esses documentos registram o contexto conhecido em **22/12/2026**. O código, os testes, o banco e o histórico do Git são sempre a fonte final da verdade. Quando houver divergência, interrompa a implementação, apresente a evidência encontrada e proponha a atualização da documentação.

## Resumo do produto

O PulseAPI é uma solução industrial para gerenciar produções, impressoras/codificadoras, layouts de impressão, filas, plantas, linhas, usuários, ocorrências, notificações, relatórios e indicadores de produção. A integração atualmente implementada é com impressoras Domino por CODENET, incluindo monitoramento persistente, envio de dados externos, confirmação de impressão, níveis de líquidos, falhas e estado de conexão.

O sistema deixou de ser apenas um projeto acadêmico e está sendo preparado como produto comercial. Alterações devem privilegiar confiabilidade, rastreabilidade, segurança, compatibilidade e comportamento previsível em ambiente industrial.

## Regra principal de trabalho

Não comece editando. Para toda tarefa:

1. Leia esta documentação e os arquivos envolvidos.
2. Execute `git status` e preserve alterações existentes do usuário.
3. Localize o fluxo completo antes de modificar: frontend, controller, DTO, service, repository, entidade, banco, eventos e WebSocket, quando aplicável.
4. Explique a causa ou o plano com base em evidências do repositório.
5. Faça a menor alteração coerente possível.
6. Adicione ou atualize testes relevantes.
7. Compile e valide backend e frontend.
8. Informe arquivos alterados, validações executadas, resultados e riscos remanescentes.

## Restrições obrigatórias

- Não invente comandos CODENET, formatos de frame, offsets, códigos de status ou capacidades da impressora.
- Não altere comunicação industrial sem localizar a documentação do protocolo e os parsers/testes correspondentes.
- Não trate envio TCP como confirmação física de impressão. O sistema deve usar o evento/contador de confirmação definido no fluxo existente.
- Não remova `@Version`, locks pessimistas, transações ou deduplicações sem demonstrar por que são desnecessários.
- Não faça reescritas amplas, renomeações em massa ou troca de arquitetura sem autorização.
- Não altere contratos de DTO ou banco sem avaliar compatibilidade com frontend e dados existentes.
- Não exponha senhas, tokens, strings de conexão, dados pessoais ou segredos em código, logs, commits ou documentação.
- Não desative validações, autorização ou tratamento de erros para fazer um teste passar.
- Não execute operações destrutivas no banco ou no Git sem autorização explícita.
- Não conclua que um bug foi corrigido apenas porque o código compilou. Reproduza o cenário ou registre claramente a limitação do teste.

## Prioridades atuais

1. Estabilizar produções consecutivas e investigar a rejeição Domino “formato de dado externo incorreto”.
2. Validar taxa de impressão e OEE em execução prolongada e com diferentes cenários de pausa/retrabalho.
3. Aumentar cobertura de testes do fluxo de produção, fila e CODENET.
4. Corrigir validações funcionais pendentes, incluindo impedir ocorrência/evento com data futura ou passada quando a regra de negócio não permitir.
5. Consolidar observabilidade, configuração por ambiente e procedimento de implantação.

O protocolo DYNAMARK está adiado e não deve ser implementado sem uma nova decisão explícita e a documentação oficial necessária.

