# Contexto do projeto PulseAPI

## Visão do produto

O PulseAPI é uma plataforma de gestão de produção industrial com foco inicial em linhas que utilizam impressoras/codificadoras Domino. O sistema centraliza o planejamento da produção, importação de itens, montagem e envio de dados variáveis, acompanhamento da fila, confirmação de impressões, ocorrências, usuários, relatórios e indicadores operacionais.

O projeto começou como software de estágio/faculdade e evoluiu para uma solução real com possibilidade de comercialização para indústrias. Isso muda o padrão esperado: qualquer implementação deve considerar operação contínua, falhas de rede, concorrência, auditoria, segurança, compatibilidade com máquinas reais e recuperação sem perda ou duplicação de dados.

## Stack conhecida

### Backend

- Java e Spring Boot.
- Spring Web, Spring Security e autorização por perfil.
- JPA/Hibernate.
- SQL Server.
- JWT para autenticação.
- STOMP sobre WebSocket para atualizações em tempo real.
- Integração TCP com Domino CODENET.
- Agendamentos para monitoramento, fila e atualização de indicadores.
- Geração de relatórios e PDF.

Versões confirmadas em 22/12/2026 (confira de novo antes de introduzir dependências):

- Spring Boot 4.0.3 e Java 21; Maven 3.9.12 pelo wrapper 3.3.4.
- O MVC usa Jackson 3 (`tools.jackson`); o Jackson 2 também está no classpath, usado pelo `ObjectMapper` de `JacksonConfig`.
- mssql-jdbc 12.6.1.jre11, java-jwt 4.4.0, openpdf 3.0.5, springdoc-openapi 2.8.5 (feito para o Boot 3; o Swagger ainda não foi validado no Boot 4).
- O `pom.xml` usa as coordenadas `com.smartproduction:smart-production-manager` e inclui um driver PostgreSQL sem uso conhecido.

### Frontend

- React com Vite.
- JavaScript/JSX.
- React Router.
- Axios ou cliente centralizado em `services/api.js`.
- Tailwind CSS.
- `@stomp/stompjs` para WebSocket.
- `react-hot-toast` para mensagens.
- Componentes reutilizáveis por domínio.

Versões confirmadas em 22/12/2026: React 19.2.4, react-router-dom 7.14.2, Vite 8.0.4, Tailwind CSS 4.2.2, @stomp/stompjs 7.4.0, axios 1.15.0, ESLint 9.39.4. Confira de novo em `frontend/package.json` e no lockfile antes de alterar dependências.

## Capacidades presentes na estrutura atual

- Setup inicial da empresa e administrador.
- Login e autorização por perfis.
- Usuários, perfis, status e turnos.
- Plantas, linhas e responsáveis.
- Equipamentos e estado de conexão.
- Layouts de impressão e campos dinâmicos.
- Produções e importação de itens por lote ou CSV.
- Fila de impressão principal e de retrabalho.
- Pausa manual e pausa automática por perda de conexão.
- Retomada, cancelamento, avaliação e retrabalho.
- Ocorrências manuais e originadas pela integração Domino. Na ocorrência manual o usuário informa o início da parada, limitado ao turno para operadores (ADR-007, em branch).
- Fuso horário configurável para todo o sistema, com padrão de Brasília (ADR-008, em branch).
- Notificações internas.
- Dashboard e atualização em tempo real.
- Relatórios operacionais e exportação em PDF.
- OEE calculado pelo PulseAPI.
- Monitoramento persistente CODENET.

## Fluxo resumido de produção

1. Usuário cadastra a produção, selecionando linha, equipamento, layout, taxa-alvo e parâmetros adicionais.
2. Itens são importados por lote JSON ou CSV.
3. A carga é finalizada e a produção fica pronta.
4. Ao iniciar, o sistema valida produção, equipamento, conexão e layout.
5. Uma janela controlada de itens é inserida na fila de impressão.
6. O payload é montado conforme o layout e enviado à Domino via CODENET.
7. A confirmação física atualiza fila e item de produção.
8. A janela é reabastecida até finalizar a etapa principal.
9. A produção entra em avaliação; itens podem ser concluídos ou enviados para retrabalho.
10. Eventos de domínio atualizam dashboard, notificações e WebSocket.

Não presuma detalhes dessa sequência. Confirme os estados e transições em `ProducaoExecucaoService`, enums e testes antes de alterar o fluxo.

## Estados de produção conhecidos

- `AGUARDANDO_DADOS`
- `PRONTA`
- `EM_ANDAMENTO`
- `PAUSADA`
- `AGUARDANDO_AVALIACAO`
- `EM_RETRABALHO`
- `CONCLUIDA`
- `CANCELADA`

## Estados de item conhecidos

- `AGUARDANDO`
- `EM_IMPRESSAO`
- `AGUARDANDO_VALIDACAO`
- `AGUARDANDO_RETRABALHO`
- `EM_RETRABALHO`
- `CONCLUIDO`
- `ERRO`
- `CANCELADO`

## Perfis conhecidos

- `ADMIN`
- `GESTOR`
- `SUPERVISOR`
- `OPERADOR`

Sempre preserve as regras de acesso existentes nos controllers, rotas e `accessControl.js`. Mudanças de permissão precisam ser tratadas como alteração funcional e de segurança.

## Situação atual do OEE

O OEE foi implementado no backend e no frontend e já passou por um teste funcional inicial. Em 22/12/2026 o código foi commitado na branch `feature/oee-indicadores`, ainda não mesclada na `main`. O cálculo é feito pelo PulseAPI com dados confirmados no próprio sistema. Ele não replica diretamente o medidor interno da Domino.

- Taxa atual: janela móvel de 60 segundos.
- Taxa média: impressões físicas divididas pelo tempo efetivamente operacional.
- Disponibilidade: tempo operacional dividido pelo tempo decorrido.
- Performance: taxa média dividida pela taxa-alvo, limitada a 100%.
- Qualidade: provisória durante a produção e consolidada após conclusão.
- OEE: disponibilidade × performance × qualidade.

Atualizações são publicadas pelo tópico WebSocket dedicado de OEE. A interface mostra taxa atual, meta, disponibilidade, performance, qualidade, taxa média, impressões físicas e tempo de operação.

## Limites deste documento

Este contexto foi construído a partir da estrutura do projeto e da documentação de implementação disponível em 22/12/2026. Antes de usar qualquer afirmação como base de uma alteração, confira o código atual, o banco de desenvolvimento, os testes e o histórico do Git.

