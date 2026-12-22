# Validação e testes

## Descoberta inicial

Antes de executar comandos, confirme:

- versão Java e Maven no `pom.xml` e wrapper;
- scripts disponíveis em `frontend/package.json`;
- banco e perfis de configuração;
- variáveis obrigatórias;
- necessidade de simulador ou impressora real;
- portas usadas pelo backend, frontend, WebSocket e equipamento.

Use os wrappers do repositório quando existirem. Não instale ou atualize dependências automaticamente para contornar erro de ambiente.

## Comandos disponíveis (22/12/2026)

| Onde | Comando | Observação |
|---|---|---|
| Backend | `./mvnw compile` | Compilação |
| Backend | `./mvnw test -Dtest='!PulseAPIApplicationTests' -Dsurefire.failIfNoSpecifiedTests=false` | Testes unitários sem subir o contexto |
| Backend | `./mvnw test` | Também roda `PulseAPIApplicationTests`, que sobe o contexto completo com SQL Server e monitoramento Domino ligado. Só rode com as impressoras desligadas ou depois de criar um perfil de teste |
| Backend | `./mvnw spring-boot:run` | Porta 8080; a inicialização levou cerca de 165 s com as impressoras desligadas |
| Frontend | `npm run lint` | ESLint (hoje com erros pendentes) |
| Frontend | `npm run build` | Build de produção (Vite) |
| Frontend | `npm run dev` / `npm run preview` | Servidores locais |

Não há script de testes no frontend.

**Ambiente da máquina de desenvolvimento:** o `JAVA_HOME` aponta para o JDK 21, mas o `java` do PATH é a versão 1.8. O `mvnw` funciona porque usa o `JAVA_HOME`; ferramentas que chamam `java` direto do PATH vão falhar.

## Teste manual da API com usuários temporários

Quando não houver credenciais de teste, é possível criar usuários temporários direto no banco de desenvolvimento, com hash BCrypt gerado pela biblioteca do projeto e senha aleatória. Marque nome e e-mail como teste (ex.: `[TESTE]`, `teste.*@pulseapi.local`), não exiba tokens nem senhas, e ao final remova os usuários, os vínculos em `usuario_turno` e os registros criados, conferindo as contagens antes e depois.

## Validação mínima para qualquer alteração

### Backend

- Compilar o projeto.
- Executar testes automatizados.
- Executar testes direcionados do módulo alterado.
- Confirmar que o contexto Spring inicia quando a alteração envolver configuração ou injeção.

### Frontend

- Executar lint, quando houver script configurado.
- Executar testes, quando houver.
- Gerar build de produção.
- Validar a tela alterada em largura desktop e mobile quando a mudança for visual.

### Contrato completo

Quando DTO ou endpoint mudar:

- conferir controller, service, mapper/construtor, frontend service e tela;
- testar resposta de sucesso e erros de validação;
- conferir autorização por todos os perfis afetados;
- manter compatibilidade ou documentar ruptura.

## Matriz mínima do fluxo de produção

| Cenário | Resultado esperado |
|---|---|
| Iniciar produção pronta e conectada | Produção entra em andamento e fila inicial é criada |
| Iniciar sem conexão | Operação rejeitada com mensagem clara |
| Confirmar impressão | Fila e item avançam uma única vez |
| Repetir confirmação | Não duplica contagem nem estado |
| Pausar | Período operacional é encerrado e itens elegíveis são tratados corretamente |
| Retomar | Novo período operacional inicia e fila é reconstruída sem duplicidade |
| Perder conexão | Produção é pausada conforme regra atual |
| Cancelar | Estados e filas elegíveis são cancelados sem alterar impressões confirmadas |
| Finalizar principal | Produção entra em avaliação |
| Marcar retrabalho | Item e fila de retrabalho seguem o fluxo correto |
| Concluir avaliação | Produção e OEE consolidam o resultado final |
| Segunda produção no mesmo equipamento | Não reutiliza estado, layout ou payload anterior |

## Validação do payload externo

Antes do envio, testar:

- layout ativo e pertencente ao equipamento;
- layout esperado online na Domino;
- mesma quantidade e ordem de campos;
- tipos e comprimentos permitidos;
- datas no formato requerido;
- valores obrigatórios;
- encoding e caracteres especiais;
- payload final exato;
- comportamento de ACK, NAK, timeout e desconexão.

Preserve um payload conhecido como válido em fixture de teste, removendo dados sensíveis.

## Validação de taxa e OEE

### Fórmulas de referência

- `taxaAtual = impressoesNaJanela × 60 ÷ segundosDaJanela`
- `taxaMedia = impressoesFisicas × 60 ÷ tempoOperacaoSegundos`
- `disponibilidade = tempoOperacao ÷ tempoDecorrido × 100`
- `performance = min(100, taxaMedia ÷ taxaAlvo × 100)`
- `qualidade = itensBons ÷ impressoesFisicas × 100`
- `OEE = disponibilidade × performance × qualidade ÷ 10000`

### Cenário controlado atual

- Meta: 12 impressões/minuto.
- Cadência: uma confirmação a cada 5 segundos.
- Em 1 minuto: aproximadamente 12 impressões.
- Em 5 minutos: aproximadamente 60 impressões.
- Em 500 itens: aproximadamente 41 minutos e 40 segundos, sem pausas.

Depois do aquecimento da janela móvel, a taxa atual deve se aproximar de 12 imp/min. Com disponibilidade, performance e qualidade em 100%, o OEE deve se aproximar de 100%.

### Casos de borda

- zero impressões;
- menos de 60 segundos desde o início;
- pausa dentro da janela;
- performance acima da meta, limitada a 100%;
- taxa-alvo ausente em produção antiga;
- retrabalho e múltiplas impressões físicas por item;
- produção cancelada;
- WebSocket desconectado com recarga HTTP posterior.

## Teste com máquina real

- Faça primeiro com baixa velocidade e supervisão.
- Não altere parâmetros físicos ou comandos de máquina fora do procedimento autorizado.
- Registre equipamento, firmware, layout, horário, produção, quantidade e resultado.
- Guarde logs do PulseAPI e a mensagem exibida pela Domino.
- Não repita automaticamente um envio quando houver dúvida se a impressão ocorreu.
- Interrompa o teste diante de risco de impressão incorreta, duplicação ou comportamento mecânico inseguro.

## Critério de conclusão

Uma tarefa só pode ser declarada concluída quando:

- o cenário original foi reproduzido ou a impossibilidade foi explicada;
- o código compila;
- testes relevantes passam;
- o build do frontend passa quando afetado;
- não há regressão observável no fluxo relacionado;
- limitações e validações manuais pendentes foram registradas.

