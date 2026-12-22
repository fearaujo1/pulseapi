package com.pulseapi.websocket;

import com.pulseapi.entity.producao.StatusProducao;
import com.pulseapi.event.DashboardAtualizadoEvent;
import com.pulseapi.repository.ProducaoItemRepository;
import com.pulseapi.service.OeeService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.EnumSet;
import java.util.Set;

@Component
public class OeeWebSocketPublisher {

    private static final Logger log =
            LoggerFactory.getLogger(OeeWebSocketPublisher.class);

    private static final Set<StatusProducao> STATUS_ATIVOS =
            EnumSet.of(
                    StatusProducao.EM_ANDAMENTO,
                    StatusProducao.PAUSADA,
                    StatusProducao.AGUARDANDO_AVALIACAO,
                    StatusProducao.EM_RETRABALHO
            );

    private static final Set<String> EVENTOS_DE_PRODUCAO = Set.of(
            "PRODUCAO_INICIADA",
            "PRODUCAO_PAUSADA",
            "PRODUCAO_PAUSADA_SEM_CONEXAO",
            "PRODUCAO_RETOMADA",
            "PRODUCAO_CANCELADA",
            "PRODUCAO_CONCLUIDA",
            "PRODUCAO_EM_RETRABALHO",
            "ITEM_IMPRESSO",
            "ITEM_RETRABALHO_IMPRESSO"
    );

    private final SimpMessagingTemplate messagingTemplate;
    private final OeeService oeeService;
    private final ProducaoItemRepository itemRepository;

    public OeeWebSocketPublisher(
            SimpMessagingTemplate messagingTemplate,
            OeeService oeeService,
            ProducaoItemRepository itemRepository
    ) {
        this.messagingTemplate = messagingTemplate;
        this.oeeService = oeeService;
        this.itemRepository = itemRepository;
    }

    @TransactionalEventListener(
            phase = TransactionPhase.AFTER_COMMIT,
            fallbackExecution = true
    )
    public void publicarAposEvento(DashboardAtualizadoEvent evento) {
        if (evento.recursoId() == null
                || !EVENTOS_DE_PRODUCAO.contains(evento.tipo())) {
            return;
        }

        publicar(evento.recursoId());
    }

    @Scheduled(
            fixedDelayString = "${pulseapi.oee.atualizacao-ms:5000}",
            initialDelayString = "${pulseapi.oee.atualizacao-ms:5000}"
    )
    public void publicarPeriodicamente() {
        itemRepository.buscarIdsProducoesAtivas(STATUS_ATIVOS)
                .forEach(this::publicar);
    }

    private void publicar(Long producaoId) {
        try {
            messagingTemplate.convertAndSend(
                    "/topic/oee",
                    oeeService.calcular(producaoId)
            );
        } catch (Exception exception) {
            log.warn(
                    "Não foi possível publicar o OEE da produção {}: {}",
                    producaoId,
                    exception.getMessage()
            );
        }
    }
}