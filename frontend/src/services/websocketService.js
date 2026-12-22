import { Client } from "@stomp/stompjs";

const WS_PROTOCOL =
    window.location.protocol === "https:"
        ? "wss:"
        : "ws:";

const WEBSOCKET_URL =
    import.meta.env.VITE_WEBSOCKET_URL ||
    `${WS_PROTOCOL}//${window.location.hostname}:8080/ws`;

function criarCliente({
                          token,
                          topicos,
                          onConectado,
                          onDesconectado,
                          onErro,
                      }) {
    if (!token) {
        return null;
    }

    const client = new Client({
        brokerURL: WEBSOCKET_URL,

        connectHeaders: {
            Authorization: `Bearer ${token}`,
        },

        reconnectDelay: 5000,
        heartbeatIncoming: 10000,
        heartbeatOutgoing: 10000,

        debug: () => {
            /*
             * Para depuração, utilize:
             *
             * console.log("[STOMP]", mensagem);
             */
        },

        onConnect: () => {
            onConectado?.();

            topicos.forEach((topico) => {
                client.subscribe(
                    topico.destino,
                    (mensagem) => {
                        try {
                            const dados = JSON.parse(
                                mensagem.body
                            );

                            topico.onMensagem?.(dados);
                        } catch (error) {
                            console.error(
                                topico.mensagemErro,
                                error
                            );
                        }
                    }
                );
            });
        },

        onDisconnect: () => {
            onDesconectado?.();
        },

        onWebSocketClose: () => {
            onDesconectado?.();
        },

        onStompError: (frame) => {
            const erro =
                frame.headers?.message ||
                frame.body ||
                "Erro na conexão em tempo real.";

            console.error(
                "Erro STOMP:",
                erro
            );

            onErro?.(erro);
        },

        onWebSocketError: (error) => {
            console.error(
                "Erro no WebSocket:",
                error
            );

            onErro?.(
                "Não foi possível estabelecer a conexão em tempo real."
            );
        },
    });

    client.activate();

    return client;
}

export const websocketService = {
    conectarDashboard({
                          token,
                          onAtualizacao,
                          onOeeAtualizacao,
                          onConectado,
                          onDesconectado,
                          onErro,
                      }) {
        return criarCliente({
            token,
            onConectado,
            onDesconectado,
            onErro,

            topicos: [
                {
                    destino: "/topic/dashboard",

                    onMensagem: (evento) => {
                        onAtualizacao?.(evento);
                    },

                    mensagemErro:
                        "Não foi possível interpretar a atualização do Dashboard:",
                },
                {
                    destino: "/topic/oee",

                    onMensagem: (oee) => {
                        onOeeAtualizacao?.(oee);
                    },

                    mensagemErro:
                        "Não foi possível interpretar a atualização de OEE:",
                },
            ],
        });
    },

    conectarOcorrencias({
                            token,
                            onAtualizacao,
                            onConectado,
                            onDesconectado,
                            onErro,
                        }) {
        return criarCliente({
            token,
            onConectado,
            onDesconectado,
            onErro,

            topicos: [
                {
                    destino: "/topic/ocorrencias",

                    onMensagem: (evento) => {
                        onAtualizacao?.(evento);
                    },

                    mensagemErro:
                        "Não foi possível interpretar a atualização de ocorrências:",
                },
            ],
        });
    },

    async desconectar(client) {
        if (!client) {
            return;
        }

        try {
            await client.deactivate();
        } catch (error) {
            console.error(
                "Erro ao desconectar o WebSocket:",
                error
            );
        }
    },
};