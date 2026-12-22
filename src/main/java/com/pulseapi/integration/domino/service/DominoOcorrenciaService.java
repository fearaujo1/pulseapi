package com.pulseapi.integration.domino.service;

import com.pulseapi.entity.equipamento.Equipamento;
import com.pulseapi.entity.ocorrencia.Ocorrencia;
import com.pulseapi.entity.ocorrencia.OrigemOcorrencia;
import com.pulseapi.entity.ocorrencia.StatusOcorrencia;
import com.pulseapi.entity.ocorrencia.TipoOcorrencia;
import com.pulseapi.exception.ResourceNotFoundException;
import com.pulseapi.event.OcorrenciaAtualizadaEvent;
import com.pulseapi.integration.domino.dto.DominoStatusResponse;
import com.pulseapi.repository.EquipamentoRepository;
import com.pulseapi.repository.OcorrenciaRepository;
import org.springframework.stereotype.Service;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.Optional;
import java.util.Set;

// Responsável pela abertura, deduplicação,
// atualização e resolução automática.
@Service
public class DominoOcorrenciaService {

    private static final Set<StatusOcorrencia> STATUS_ATIVOS =
            EnumSet.of(
                    StatusOcorrencia.ABERTA,
                    StatusOcorrencia.EM_ANALISE,
                    StatusOcorrencia.EM_ATENDIMENTO
            );

    private final OcorrenciaRepository ocorrenciaRepository;
    private final EquipamentoRepository equipamentoRepository;
    private final ApplicationEventPublisher eventPublisher;

    public DominoOcorrenciaService(
            OcorrenciaRepository ocorrenciaRepository,
            EquipamentoRepository equipamentoRepository,
            ApplicationEventPublisher eventPublisher
    ) {
        this.ocorrenciaRepository = ocorrenciaRepository;
        this.equipamentoRepository = equipamentoRepository;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public Optional<Long> registrarOuAtualizarFalha(
            Long equipamentoId,
            DominoStatusResponse status
    ) {
        /*
         * Toda categoria 1xx ou 2xx representa uma falha informada pela
         * impressora e deve ser preservada. O mapa fornece uma descrição
         * amigável, mas um código novo de firmware não pode ser descartado
         * apenas por ainda não estar catalogado pela aplicação.
         */
        if (!ehFalha(status)) {
            return Optional.empty();
        }

        String familia =
                status.codigoStatus().substring(1);

        Optional<Ocorrencia> existente =
                buscarOcorrenciaAtiva(
                        equipamentoId,
                        familia,
                        status.jato()
                );

        if (existente.isPresent()) {
            Ocorrencia ocorrencia =
                    existente.get();

            if (!status.codigoStatus()
                    .equals(ocorrencia.getCodigoFalha())) {
                ocorrencia.setCodigoFalha(
                        status.codigoStatus()
                );

                ocorrencia.setTitulo(
                        criarTitulo(status)
                );

                ocorrencia.setDescricao(
                        criarDescricao(status)
                );

                ocorrenciaRepository.save(ocorrencia);

                publicarAtualizacao(
                        "OCORRENCIA_ATUALIZADA",
                        ocorrencia.getId()
                );
            }

            return Optional.of(
                    ocorrencia.getId()
            );
        }

        Equipamento equipamento =
                equipamentoRepository.findById(equipamentoId)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Equipamento não encontrado com ID: "
                                                + equipamentoId
                                )
                        );

        Ocorrencia ocorrencia = Ocorrencia.builder()
                .titulo(criarTitulo(status))
                .descricao(criarDescricao(status))
                .tipo(TipoOcorrencia.FALHA_EQUIPAMENTO)
                .status(StatusOcorrencia.ABERTA)
                .origem(OrigemOcorrencia.DOMINO)
                .codigoFalha(status.codigoStatus())
                .familiaStatus(familia)
                .jato(status.jato())
                .detectadoEm(LocalDateTime.now())
                .equipamento(equipamento)
                .build();

        Ocorrencia salva =
                ocorrenciaRepository.save(ocorrencia);

        publicarAtualizacao(
                "OCORRENCIA_CRIADA",
                salva.getId()
        );

        return Optional.of(
                salva.getId()
        );
    }

    private Optional<Ocorrencia> buscarOcorrenciaAtiva(
            Long equipamentoId,
            String familia,
            Integer jato
    ) {
        return ocorrenciaRepository
                .findFirstByEquipamentoIdAndOrigemAndFamiliaStatusAndJatoAndStatusInOrderByCriadoEmDesc(
                        equipamentoId,
                        OrigemOcorrencia.DOMINO,
                        familia,
                        jato,
                        STATUS_ATIVOS
                );
    }

    private boolean ehFalha(
            DominoStatusResponse status
    ) {
        if (status == null
                || status.codigoStatus() == null
                || status.codigoStatus().length() != 3) {
            return false;
        }

        char categoria =
                status.codigoStatus().charAt(0);

        return categoria == '1'
                || categoria == '2';
    }

    private boolean ehNormalizacao(
            DominoStatusResponse status
    ) {
        return status != null
                && status.codigoStatus() != null
                && status.codigoStatus().length() == 3
                && status.codigoStatus().charAt(0) == '0';
    }

    private String criarTitulo(
            DominoStatusResponse status
    ) {
        return "Falha Domino - "
                + status.descricao();
    }

    private String criarDescricao(
            DominoStatusResponse status
    ) {
        return "Falha detectada automaticamente pela integração Domino. "
                + "Código: "
                + status.codigoStatus()
                + ". Jato: "
                + status.jato()
                + ". Severidade: "
                + status.severidade()
                + ". Horário informado pela impressora: "
                + status.horarioAlteracao()
                + ".";
    }

    private void publicarAtualizacao(
            String tipo,
            Long ocorrenciaId
    ) {
        eventPublisher.publishEvent(
                OcorrenciaAtualizadaEvent.criar(
                        tipo,
                        ocorrenciaId
                )
        );
    }
}
