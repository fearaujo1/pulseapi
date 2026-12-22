# Regras para alteração do código

## Antes de alterar

1. Execute `git status --short` e não sobrescreva mudanças existentes.
2. Identifique o branch e o commit atual.
3. Leia os arquivos diretamente relacionados e seus testes.
4. Busque todas as referências ao contrato ou símbolo que será alterado.
5. Reproduza o problema quando a tarefa for correção de bug.
6. Registre suposições e faça perguntas quando uma decisão funcional puder mudar o resultado.

## Escopo e estilo da mudança

- Prefira alterações pequenas, coesas e revisáveis.
- Siga nomes, formatação e padrões já existentes no módulo.
- Não faça refatoração oportunista fora do escopo.
- Não remova comentários que expliquem decisões de protocolo, concorrência ou segurança.
- Evite duplicar lógica; reutilize services, helpers e componentes existentes.
- Não adicione dependência sem justificar necessidade, manutenção, licença e impacto no build.

## Backend

- Controllers devem delegar ao service.
- Services devem concentrar regras e transações.
- Repositories devem conter somente persistência e consultas.
- Use DTOs para entrada e saída; não exponha entidades.
- Mantenha mensagens de erro em português no padrão existente.
- Validação crítica deve existir no backend, mesmo quando o frontend já valida.
- Não capture `Exception` de forma ampla, exceto em fronteiras onde a aplicação precisa proteger uma sessão industrial; nesses casos, registre contexto e preserve a causa.
- Eventos que dependem do commit devem ser publicados ou tratados no momento transacional correto.
- Cuidado com N+1, lazy loading fora de transação e consultas dentro de loops.

## Concorrência e fila

- Preserve `@Version` e locks existentes.
- Considere dois schedulers, duas requisições ou reconexões atuando simultaneamente.
- Operações repetidas devem ser idempotentes quando possível.
- A ordem da fila deve ter garantia transacional; “buscar máximo + 1” precisa ser avaliado sob concorrência.
- Não marque item como impresso antes da confirmação física prevista pelo fluxo.
- Não reenfileire item confirmado.
- Teste execução consecutiva no mesmo equipamento.

## CODENET

- Modifique apenas com documentação e amostras de frame.
- Mantenha parser determinístico e com validação de tamanho/conteúdo.
- Registre bytes em hexadecimal somente quando necessário e em nível apropriado.
- Não confunda ACK, NAK, timeout, desconexão e resposta inválida.
- Um erro secundário de persistência/notificação não deve matar o monitoramento TCP.
- Preserve backoff e jitter de reconexão.
- Adicione teste para toda nova interpretação de frame.

## Banco de dados

- Não apague ou recrie tabelas para corrigir desenvolvimento de schema.
- Toda mudança deve descrever impacto em dados existentes.
- Novas colunas devem ter estratégia para registros antigos.
- Alterações em enums persistidos como string precisam considerar valores existentes.
- Índices e constraints devem ter nomes estáveis e finalidade documentada.
- Não use dados reais de clientes em fixtures ou commits.

## Frontend

- Use `services/api.js` e os services do domínio.
- Não duplique autorização; use a configuração central e mantenha o backend como autoridade final.
- Componentes de página não devem crescer indefinidamente; extraia comportamento reutilizável quando houver benefício claro.
- Preserve acessibilidade básica: labels, foco, teclado, estados desabilitados e mensagens compreensíveis.
- Trate carregamento, vazio, erro e reconexão.
- WebSocket deve limpar subscriptions/clientes no unmount.
- Não use valores fixos de host em código para produção; leia configuração de ambiente.
- Preserve o design visual atual salvo solicitação explícita.

## Segurança

- Nunca imprima token JWT ou senha.
- Nunca registre payload completo quando ele contiver dado sensível ou identificador de cliente.
- Não flexibilize CORS com `*` em produção.
- Não confie em perfil enviado pelo frontend.
- Não coloque credenciais em `application.properties`, `.env.example` ou documentação.
- Use parâmetros de consulta e APIs JPA; não monte SQL com entrada do usuário.
- Valide CSV: tamanho, quantidade de registros, cabeçalhos, tipos, comprimento e conteúdo.

## Documentação

Atualize estes documentos quando a mudança alterar arquitetura, decisão, estado do backlog, fórmula do OEE, contrato externo, procedimento de teste ou implantação.

Ao concluir um item do backlog:

- marque como concluído com data e referência do commit/PR;
- registre o cenário testado;
- mova decisões duradouras para `DECISIONS.md`;
- não apague o histórico útil da causa e da solução.

## Formato da resposta do Claude Code

Ao finalizar uma tarefa, informe:

1. Resultado obtido.
2. Causa encontrada ou decisão adotada.
3. Arquivos alterados.
4. Testes e builds executados, com resultado.
5. O que não foi possível validar.
6. Riscos ou próximos passos.

