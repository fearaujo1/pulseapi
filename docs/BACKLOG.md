# Backlog e pontos pendentes

Este documento separa problemas conhecidos, validações necessárias e ideias futuras. Antes de trabalhar em um item, confirme no código e tente reproduzi-lo. Atualize o status e registre evidências ao concluir.

## Situação das branches (22/12/2026)

| Branch | Conteúdo | Situação |
|---|---|---|
| `feature/oee-indicadores` | OEE, tópico `/topic/oee` e ocorrências em tempo real | Enviada ao GitHub, não mesclada na `main` |
| `feature/ocorrencia-inicio-parada` | Início da parada com validação por turno (criada a partir da branch de OEE) | Enviada ao GitHub, não mesclada na `main` |
| `docs/documentacao-projeto` | `CLAUDE.md` e esta pasta `docs/` | Enviada ao GitHub, não mesclada na `main` |
| `feature/fuso-horario` | Fuso horário configurável (criada a partir da branch de início da parada) | Enviada ao GitHub, não mesclada na `main` |

A remoção dos arquivos `.zip` da raiz do repositório ainda não foi commitada.

## Linha de base (antes dos itens críticos)

### Corrigir testes quebrados e lint

- ~~`DominoOcorrenciaServiceTest`~~ — corrigido em 22/12/2026 (commit `5f198a2`). Faltava o mock de `ApplicationEventPublisher`. A segunda falha era antiga: o teste esperava que o código não catalogado "299" fosse ignorado, mas a regra documentada no serviço é registrar toda falha 1xx/2xx, mesmo sem descrição no mapa. O teste foi ajustado a essa regra.
- `npm run lint` falha com 30 erros e 2 avisos, em sua maioria variáveis não usadas (incluindo o padrão `icon: Icon`). Existe também `react-hooks/set-state-in-effect` em `EventoFormModal.jsx`.

### Criar perfil de teste sem monitoramento Domino

`PulseAPIApplicationTests` sobe o contexto completo com o monitoramento habilitado para todos os equipamentos e com o SQL Server local. Criar um perfil `test` que desligue o monitoramento e o agendador da fila, para que `./mvnw test` rode inteiro sem abrir conexões com impressoras.

## Prioridade crítica

### Investigar rejeição de dados externos em produções consecutivas

**Sintoma conhecido:** uma produção funcionou; ao iniciar outra, a Domino informou “formato de dado externo incorreto”.

**Hipóteses a validar, sem assumir como causa:**

- layout online da máquina diferente do layout selecionado no PulseAPI;
- quantidade, ordem, tipo ou comprimento de campos incompatível;
- data fora do formato esperado;
- payload da produção anterior reutilizado;
- FIFO ou estado online não finalizado entre ordens;
- ordem da fila calculada como "maior `ordemFila` do equipamento + 1" (`FilaImpressaoService` e `ProducaoExecucaoService`) sem restrição de unicidade por equipamento + `ordem_fila`, sem lock por equipamento e sem `@Version` em `FilaImpressao`;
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

### Separar configuração de desenvolvimento e produção e retirar segredos do código

Decisão de 22/12/2026: criar um `.properties` para desenvolvimento e outro para produção. Hoje `application.properties`, versionado no Git, contém literalmente o usuário e a senha do banco e o segredo do JWT. O repositório é privado, mas os segredos devem sair do código mesmo assim.

- Criar `application-dev.properties` e `application-prod.properties` (perfis Spring).
- Ler senha do banco e segredo do JWT de variáveis de ambiente; nenhum valor real versionado.
- Trocar a senha e o segredo atuais, pois já constam no histórico do Git.
- Em produção, não usar `ddl-auto=update`.
- Incluir na mesma revisão o CORS fixo (`localhost:5173` em `SecurityConfig` e `WebSocketConfig`) e a URL fixa `http://localhost:8080` em `frontend/src/services/api.js`.

### ~~Validar datas de ocorrência/evento~~ — implementado em 22/12/2026

**Branch:** `feature/ocorrencia-inicio-parada`, commit `96473bd` (aguardando merge).

**Causa:** o relato não se aplicava ao código: a ocorrência manual não recebia data do usuário. A necessidade real era permitir que o usuário informe quando a parada começou.

**Regra adotada** (detalhes em `DECISIONS.md`, ADR-007):

- nenhum perfil informa horário futuro (tolerância de 1 minuto para diferença de relógio);
- ADMIN, GESTOR e SUPERVISOR informam qualquer horário passado;
- OPERADOR informa apenas o trecho já decorrido do turno atual ou do último turno encerrado, incluindo turnos que atravessam a meia-noite e operadores com mais de um turno;
- operador sem turno ativo é bloqueado;
- o horário de ocorrências automáticas não é alterado na edição.

**Testes:** `InicioParadaValidatorTest` (15), `OcorrenciaServiceTest` (4), `OcorrenciaRequestDTOJsonTest` (1). Validação manual pela API em 22/12/2026, com backend local e usuários temporários (removidos depois): cadastro dentro do turno (201), antes do turno (400), futuro (400), sem data (400), operador sem turno (400), supervisor com data de 30 dias atrás (201), edição de ocorrência manual (200) e automática com horário preservado, edição por operador (403).

**Pendente:** testar as telas no navegador; a tela não mostra o intervalo do turno antes de salvar porque o login não devolve os turnos do usuário.

### ~~Fuso horário configurável~~ — implementado em 22/12/2026

**Branch:** `feature/fuso-horario`, commit `335e5bc` (aguardando merge). Decisão em `DECISIONS.md`, ADR-008.

- Padrão: horário de Brasília (`America/Sao_Paulo`). O ADMIN escolhe outro fuso em Configurações > Geral.
- Todos os horários do sistema seguem o fuso configurado, aplicado como fuso padrão da JVM. Não foi preciso alterar as 55 chamadas a `LocalDateTime.now()` nem os `@PrePersist`.
- Lista de fusos vem do próprio Java (base IANA), sem dependência externa. Só fusos geográficos e UTC são aceitos.
- A troca vale na hora; registros já gravados não são convertidos.

**Testes:** `FusoHorarioServiceTest` (7). Validação no navegador em 22/12/2026, com usuários temporários removidos depois:

- Configurações mostra o padrão `(UTC-03:00) America/Sao_Paulo` e o horário atual.
- Troca para `America/Manaus`: horário do sistema passa a 10:14 (Brasília 11:14); `atualizado_em` da configuração e `criado_em` de uma ocorrência nova gravados no horário de Manaus.
- Registrar parada (operador, Turno A) com Manaus ativo: campo sugere 10:14; 07:30 recusado com intervalo "08:00 até 10:15"; 10:40 bloqueado pelo navegador (seria válido em Brasília); 09:00 gravado.
- Eventos (supervisor): edição da data de ocorrência manual gravada; ocorrência automática da Domino abre com o campo bloqueado.
- API: fuso inválido recusado (400); supervisor não altera o fuso (403), mas consulta (200). Fuso restaurado para Brasília ao final.

**Limitações conhecidas:**

- A hora impressa nos logs continua no fuso em que o backend iniciou (o Logback fixa o fuso na inicialização). Reiniciar o backend após trocar o fuso.
- Trocar o fuso com dados existentes muda a leitura dos registros antigos. Recomendação: definir o fuso no setup inicial e evitar trocas depois.
- Telas que comparam datas da API com o relógio do navegador (ex.: tempo decorrido no dashboard) ainda usam o fuso do navegador. Revisar se a fábrica e o servidor puderem estar em fusos diferentes.

## Achados de 22/12/2026 ainda não tratados

### Controle de acesso por turno não tem efeito

A tela Configurações > Geral permite ligar "Restrição de horário" e definir a tolerância, e o backend grava `controleAcessoTurnoAtivo` e `toleranciaTurnoMinutos`. Mas nenhum código lê esses valores: o login não restringe o operador ao turno. Decidir se a regra deve ser implementada ou se a opção deve sair da tela.

### Descrição obrigatória sem indicação na tela

O backend exige `descricao` em `OcorrenciaRequestDTO` (`@NotBlank`), mas a tela Registrar parada não marca o campo como obrigatório e não valida antes de enviar. O usuário só descobre pela mensagem de erro.

### SQL Server local lento ou instável

Em 22/12/2026 o backend levou 565 s para iniciar (antes, 165 s) e o pool registrou conexões fechadas ("A conexão está fechada", "Socket closed"). O `sqlcmd` também expirou ao tentar logar. Investigar o serviço do SQL Server e a configuração do Hikari (`maxLifetime`) antes de testes longos, como a validação de OEE.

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

Confirmado em 22/12/2026: `/produtos` e `/historico` ainda usam `EmDesenvolvimentoPage`. Decidir se serão implementadas ou removidas do menu.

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

