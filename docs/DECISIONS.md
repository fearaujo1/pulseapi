# Decisões técnicas e funcionais

## ADR-001 — CODENET é a integração industrial ativa

**Status:** vigente.

O PulseAPI se comunica atualmente com equipamentos Domino compatíveis por CODENET. A integração permite operações de configuração, layout online, FIFO, contador de produtos, níveis de líquidos, status, falhas e conexão, conforme capacidades já implementadas.

**Consequência:** qualquer mudança deve preservar o protocolo existente e sua compatibilidade com equipamentos já testados.

## ADR-002 — DYNAMARK foi adiado

**Status:** adiado.

Houve intenção de integrar equipamentos por DYNAMARK, começando por uma CX350 e buscando compatibilidade com os modelos cobertos pelo protocolo. A implementação foi suspensa para priorizar CODENET.

**Consequência:** não criar módulos, abstrações ou comandos DYNAMARK sem nova solicitação explícita, documento oficial do protocolo e definição dos modelos/firmwares suportados.

## ADR-003 — OEE é calculado pelo PulseAPI

**Status:** implementado e em validação.

A intenção inicial era mostrar exatamente o mesmo valor exibido na AX. Como o valor interno não estava disponível de forma confiável no protocolo utilizado, foi decidido calcular o indicador no PulseAPI.

**Consequência:** alguma divergência em relação ao QuickStep é esperada. O frontend deve deixar claro que se trata do cálculo do PulseAPI. Não tente “corrigir” essa diferença usando dados inventados ou scraping da interface da máquina.

## ADR-004 — Confirmações persistidas alimentam taxa e OEE

**Status:** implementado.

Os indicadores usam registros confirmados na fila de impressão. A taxa atual considera uma janela móvel de 60 segundos e a taxa média considera o tempo operacional acumulado.

**Consequência:** alterações em status da fila, datas `impressoEm`, pausa/retomada ou confirmação afetam diretamente os indicadores e exigem testes de regressão do OEE.

## ADR-005 — WebSocket atualiza a interface, HTTP fornece o estado completo

**Status:** implementado.

O dashboard possui carregamento HTTP e atualizações STOMP. O tópico dedicado de OEE evita consultas físicas à impressora a cada evento visual.

**Consequência:** o frontend precisa continuar funcionando após reconexão e deve ser capaz de recarregar o estado completo por HTTP. WebSocket não deve ser a única fonte persistente de verdade.

## ADR-006 — Produção industrial exige consistência antes de velocidade

**Status:** vigente.

É preferível pausar, rejeitar um payload inválido ou exigir intervenção a imprimir dado incorreto, duplicado ou associado à ordem errada.

**Consequência:** otimizações de fila e paralelismo só podem ser aceitas com testes de ordenação, idempotência, pausa, retomada, cancelamento e perda de conexão.

## ADR-007 — Início da parada informado pelo usuário e limitado ao turno

**Status:** implementado em `feature/ocorrencia-inicio-parada` (22/12/2026), aguardando merge.

O usuário informa quando a parada começou. O valor é gravado em `detectadoEm`, o mesmo campo usado pelas ocorrências automáticas da Domino, para que relatórios tratem as duas origens da mesma forma. A ocorrência também passa a guardar quem a registrou (`registradoPor`).

Regras, aplicadas no backend por `InicioParadaValidator`:

- não é possível prever uma falha, então nenhum perfil informa horário futuro (tolerância de 1 minuto para diferença entre relógios);
- ADMIN, GESTOR e SUPERVISOR podem registrar qualquer horário passado, por exemplo paradas esquecidas;
- OPERADOR, e qualquer perfil fora dos três acima, só registra dentro do trecho já decorrido do turno atual ou do último turno encerrado. Turnos que atravessam a meia-noite terminam no dia seguinte;
- operador sem turno ativo vinculado não registra parada;
- o usuário é identificado pelo token, nunca por dado enviado pela tela;
- o horário de ocorrências automáticas (Domino/sistema) não é alterado na edição.

**Consequência:** o relógio do servidor é a referência. Enquanto o fuso não for configurável (ver backlog), o servidor deve rodar no fuso da fábrica.

## ADR-008 — Fuso horário configurável aplicado como fuso padrão da JVM

**Status:** implementado em `feature/fuso-horario` (22/12/2026), aguardando merge.

Todos os horários do sistema seguem um único fuso configurável, com padrão de Brasília (`America/Sao_Paulo`).

O código grava `LocalDateTime` sem fuso e chama `LocalDateTime.now()` em dezenas de pontos, inclusive em `@PrePersist` de entidades, que não recebem injeção. Em vez de reescrever essas chamadas, `FusoHorarioService` aplica o fuso configurado como fuso padrão da JVM:

- o padrão é aplicado em `main()`, antes de o Spring iniciar;
- o fuso salvo em `ConfiguracaoSistema.fusoHorario` é aplicado depois da criação dos beans e antes de os agendadores começarem;
- a troca pela tela de configurações (somente ADMIN) vale na hora;
- o `Clock` da aplicação acompanha o fuso padrão.

A lista de fusos vem de `ZoneId.getAvailableZoneIds()` (base IANA do JDK), filtrada para fusos geográficos e UTC.

**Consequências:**

- registros já gravados não são convertidos: continuam com o horário de parede em que foram gravados;
- novo código deve continuar usando `LocalDateTime.now()` ou o `Clock` injetado, nunca um fuso fixo;
- a JVM inteira compartilha o fuso, então o backend não pode atender fábricas em fusos diferentes ao mesmo tempo.

