# Arquitetura do PulseAPI

## Estrutura principal

```text
PulseAPI/
├── CLAUDE.md
├── docs/
├── pom.xml
├── src/
│   ├── main/java/com/pulseapi/
│   │   ├── config/
│   │   ├── controller/
│   │   ├── dto/
│   │   ├── entity/
│   │   ├── event/
│   │   ├── exception/
│   │   ├── integration/domino/
│   │   ├── repository/
│   │   ├── security/
│   │   ├── service/
│   │   └── websocket/
│   └── test/java/com/pulseapi/
└── frontend/
    ├── package.json
    └── src/
        ├── components/
        ├── config/
        ├── contexts/
        ├── hooks/
        ├── pages/
        ├── routes/
        └── services/
```

## Responsabilidade das camadas do backend

### Controllers

- Definem endpoints HTTP.
- Aplicam validação de entrada e autorização.
- Delegam regras ao service.
- Não devem conter regra de negócio, acesso direto a repository ou comunicação TCP.

### DTOs

- Definem o contrato da API.
- Devem usar validação Jakarta quando aplicável.
- Alterações precisam considerar frontend, compatibilidade de clientes e serialização.
- Entidades JPA não devem ser expostas diretamente.

### Services

- Concentram regras de negócio e orquestração.
- Delimitam transações.
- Publicam eventos após mudanças relevantes.
- Devem manter idempotência e consistência quando o fluxo puder ser repetido.

### Repositories

- Centralizam consultas JPA.
- Queries de atualização precisam declarar corretamente `@Modifying` e transação.
- Consultas usadas em fluxo concorrente devem preservar locks existentes.

### Entities

- Representam persistência e relacionamentos.
- Campos temporais e estados fazem parte da auditoria do processo.
- `@Version` protege contra atualizações concorrentes e não deve ser removido.

### Relógio da aplicação

`config/ClockConfig` expõe um `Clock`. Regras que dependem de "agora" devem recebê-lo por injeção para poderem ser testadas com horário fixo (exemplo: `InicioParadaValidator`). Grande parte do código ainda usa `LocalDateTime.now()` diretamente.

O fuso horário de todo o sistema é o fuso padrão da JVM, controlado por `FusoHorarioService` a partir de `ConfiguracaoSistema.fusoHorario` (padrão `America/Sao_Paulo`, ver ADR-008). O `Clock` da aplicação acompanha esse fuso. No frontend, `hooks/useFusoHorario.js` busca o fuso em vigor para calcular "agora" no mesmo fuso do servidor.

### Events e WebSocket

- Eventos de domínio desacoplam persistência de atualizações em tempo real e notificações.
- Publicações que dependem de dados persistidos devem ocorrer após commit.
- Tópicos conhecidos incluem dashboard, ocorrências e OEE.
- O WebSocket exige autenticação por Bearer token na conexão STOMP.

## Integração Domino CODENET

### Componentes principais

- `DominoTcpClient`: transporte TCP.
- `DominoResponseReader`: leitura e delimitação de respostas.
- `DominoCommands`: comandos conhecidos.
- `parser/`: interpretação de respostas específicas.
- `service/DominoService`: operações de protocolo usadas pela aplicação.
- `monitoring/`: sessões persistentes, reconexão, estado e eventos espontâneos.
- `DominoOcorrenciaService`: conversão de falhas relevantes em ocorrências.
- `HistoricoComunicacaoDomino`: rastreabilidade da comunicação.
- `teste/DominoTcpTestClient`: utilitário manual com método `main`, que fica no código de produção (`src/main`). Não é usado pela aplicação.

### Regras arquiteturais da integração

- Transporte, parser, regra de negócio e persistência devem continuar separados.
- ACK/NAK e respostas de dados não são equivalentes.
- Erros de banco ou notificação não devem derrubar a sessão persistente de monitoramento.
- Reconexão deve respeitar atraso progressivo e nunca criar tempestade de conexões.
- Payload de dados externos deve ser validado antes do envio.
- Logs de frames devem evitar dados sensíveis e volume excessivo em produção.
- Toda nova resposta/parser precisa de teste com bytes reais ou fixtures documentadas.

## Fila e confirmação de impressão

A fila relaciona equipamento, layout, item de produção, etapa, valores JSON, payload montado, ordem, tentativas, contadores e datas de envio/impressão.

Pontos críticos:

- A ordem deve ser consistente por equipamento.
- Reprocessamento não pode duplicar uma impressão confirmada.
- Envio aceito não significa impressão física concluída.
- Mudança de produção não pode reutilizar payload, layout ou estado antigo indevidamente.
- Pausa/cancelamento deve remover ou cancelar somente registros elegíveis.
- Retomada deve reconstruir a janela sem perder itens nem criar duplicados.

## Frontend

### Pages

Coordenam carregamento, estado, filtros e composição de componentes. Evite colocar todo o domínio em uma única página; regras reutilizáveis devem ir para hooks, services ou componentes.

### Components

Organizados por domínio: equipamentos, eventos, linhas, plantas, impressão, produção, relatórios, setup e usuários. Preserve o padrão visual e reutilize os componentes comuns existentes.

### Services

Toda chamada HTTP deve passar pelos services existentes e pelo cliente central `api.js`. Não crie instâncias Axios isoladas sem necessidade. WebSocket deve permanecer centralizado em `websocketService.js`.

### Rotas e autorização

O frontend usa rotas públicas, protegidas, de setup e por perfil. A proteção visual do frontend não substitui `@PreAuthorize` no backend.

## Banco e evolução de schema

O projeto utiliza SQL Server e historicamente pode usar atualização automática de schema em desenvolvimento. Para evolução comercial:

- não presuma que `ddl-auto=update` é aceitável em produção;
- documente toda mudança de coluna, índice, constraint ou enum;
- preserve dados existentes;
- prepare script reversível ou migração quando o projeto adotar ferramenta de versionamento;
- valide a mudança contra uma cópia representativa do banco antes de implantar.

