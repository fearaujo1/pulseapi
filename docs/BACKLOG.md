# Backlog e pontos pendentes

Este documento separa problemas conhecidos, validações necessárias e ideias futuras. Antes de trabalhar em um item, confirme no código e tente reproduzi-lo. Atualize o status e registre evidências ao concluir.

## Prioridade crítica

### Investigar rejeição de dados externos em produções consecutivas

**Sintoma conhecido:** uma produção funcionou; ao iniciar outra, a Domino informou “formato de dado externo incorreto”.

**Hipóteses a validar, sem assumir como causa:**

- layout online da máquina diferente do layout selecionado no PulseAPI;
- quantidade, ordem, tipo ou comprimento de campos incompatível;
- data fora do formato esperado;
- payload da produção anterior reutilizado;
- FIFO ou estado online não finalizado entre ordens;
- troca de produção antes de concluir/cancelar filas anteriores;
- campo de texto excedendo o tamanho configurado na Domino;
- encoding, delimitador ou caractere de controle inesperado.

**Trabalho esperado:**

1. Capturar o último payload bem-sucedido e o primeiro rejeitado.
2. Comparar bytes, layout, valores e sequência de comandos.
3. Confirmar resposta ACK/NAK e histórico de comunicação.
4. Verificar filas antigas do mesmo equipamento.
5. Criar teste de regressão para duas produções sequenciais.
6. Adicionar validação preventiva e mensagem clara ao usuário.

**Critério de aceite:** executar pelo menos duas produções consecutivas com o mesmo equipamento e layout, sem reaproveitar dados indevidamente e sem rejeição de formato.

## Alta prioridade

### Validar OEE em execução prolongada

Já houve teste inicial bem-sucedido, mas falta validação controlada com maior quantidade de itens.

Casos mínimos:

- taxa estável conhecida;
- aquecimento da janela móvel de 60 segundos;
- pausa manual e retomada;
- pausa automática por perda de conexão;
- produção com retrabalho;
- cancelamento;
- conclusão normal;
- reconexão do WebSocket;
- comparação entre cálculo esperado e resposta da API.

Há um CSV de teste com 500 registros e 10 lotes. Para uma meta real de 12 impressões/minuto, a execução ideal de 500 itens dura aproximadamente 41 minutos e 40 segundos.

### Ampliar testes automatizados

A estrutura listada contém poucos testes em relação à criticidade do domínio. Priorizar:

- transições completas de `ProducaoExecucaoService`;
- fila principal e retrabalho;
- idempotência da confirmação de impressão;
- pausa, retomada e cancelamento;
- perda e retorno de conexão;
- parsers CODENET;
- payload com limites de tamanho e tipos;
- OEE e arredondamentos;
- autorização por perfil;
- importação CSV válida e inválida.

### Validar datas de ocorrência/evento

Existe relato de que o sistema permite cadastrar ocorrência/evento com data inadequada. Confirmar a regra de negócio desejada para passado e futuro. A validação deve existir no backend e ser refletida no frontend, com testes nos limites de data e fuso horário.

## Média prioridade

### Padronizar configuração por ambiente

- Remover URLs fixas do frontend e WebSocket.
- Usar variáveis do Vite e configuração externa do backend.
- Separar desenvolvimento, teste e produção.
- Documentar portas, CORS e origem permitida.
- Garantir que segredos não estejam versionados.

### Preparar implantação comercial

- Definir migrações versionadas do banco.
- Definir backup e restauração.
- Configurar logs rotativos e retenção.
- Criar health checks.
- Documentar rollback.
- Configurar TLS e política de rede.
- Definir estratégia para execução do backend como serviço.

### Melhorar observabilidade

- Identificador de correlação por produção/fila.
- Métricas de conexão e reconexão.
- Tempo de processamento da fila.
- Contagem de NAK, timeout e payload rejeitado.
- Alertas sem expor dados de produção em logs.

### Revisar telas ainda marcadas como desenvolvimento

Confirmar no `App.jsx` atual quais rotas ainda usam `EmDesenvolvimentoPage` e decidir se serão implementadas ou removidas do menu. Histórico e produtos já apareceram como candidatos em versões anteriores.

### Notificações por e-mail

A interface já indicou canais de e-mail como recurso futuro. Definir servidor, templates, política de envio, retry, auditoria e opt-in antes de implementar.

## Adiado

### Protocolo DYNAMARK

Não iniciar até existir nova autorização e documentação oficial suficiente, incluindo o documento adicional necessário, modelos/firmwares compatíveis, transporte, autenticação, comandos, erros e ambiente de teste.

## Fora de escopo sem decisão explícita

- Substituir CODENET.
- Reescrever backend ou frontend em outra tecnologia.
- Migrar banco de dados.
- Alterar a fórmula de OEE.
- Alterar papéis e permissões.
- Automatizar comandos físicos potencialmente perigosos.

