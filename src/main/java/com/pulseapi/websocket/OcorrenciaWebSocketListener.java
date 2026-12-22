package com.pulseapi.websocket;

import com.pulseapi.dto.websocket.AtualizacaoTempoRealDTO;
import com.pulseapi.event.OcorrenciaAtualizadaEvent;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class OcorrenciaWebSocketListener {

    private final SimpMessagingTemplate messagingTemplate;

    public OcorrenciaWebSocketListener(
            SimpMessagingTemplate messagingTemplate
    ) {
        this.messagingTemplate = messagingTemplate;
    }

    @TransactionalEventListener(
            phase = TransactionPhase.AFTER_COMMIT,
            fallbackExecution = true
    )
    public void publicar(OcorrenciaAtualizadaEvent evento) {
        AtualizacaoTempoRealDTO mensagem =
                new AtualizacaoTempoRealDTO(
                        evento.tipo(),
                        evento.ocorrenciaId(),
                        evento.ocorridoEm()
                );

        messagingTemplate.convertAndSend(
                "/topic/ocorrencias",
                mensagem
        );
    }
}
