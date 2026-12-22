package com.pulseapi.service;

import com.pulseapi.dto.dashboard.OeeProducaoResponseDTO;
import com.pulseapi.entity.impressao.EtapaFilaProducao;
import com.pulseapi.entity.impressao.StatusFilaImpressao;
import com.pulseapi.entity.producao.Producao;
import com.pulseapi.entity.producao.StatusProducao;
import com.pulseapi.entity.producao.StatusProducaoItem;
import com.pulseapi.exception.ResourceNotFoundException;
import com.pulseapi.repository.FilaImpressaoRepository;
import com.pulseapi.repository.ProducaoItemRepository;
import com.pulseapi.repository.ProducaoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.Set;

@Service
public class OeeService {

    private static final long JANELA_TAXA_SEGUNDOS = 60L;

    private static final Set<StatusProducaoItem> STATUS_PROCESSADOS =
            EnumSet.of(
                    StatusProducaoItem.AGUARDANDO_VALIDACAO,
                    StatusProducaoItem.AGUARDANDO_RETRABALHO,
                    StatusProducaoItem.EM_RETRABALHO,
                    StatusProducaoItem.CONCLUIDO
            );

    private static final Set<StatusProducaoItem> STATUS_RETRABALHO =
            EnumSet.of(
                    StatusProducaoItem.AGUARDANDO_RETRABALHO,
                    StatusProducaoItem.EM_RETRABALHO
            );

    private final ProducaoRepository producaoRepository;
    private final ProducaoItemRepository itemRepository;
    private final FilaImpressaoRepository filaRepository;

    public OeeService(
            ProducaoRepository producaoRepository,
            ProducaoItemRepository itemRepository,
            FilaImpressaoRepository filaRepository
    ) {
        this.producaoRepository = producaoRepository;
        this.itemRepository = itemRepository;
        this.filaRepository = filaRepository;
    }

    @Transactional(readOnly = true)
    public OeeProducaoResponseDTO calcular(Long producaoId) {
        Producao producao = producaoRepository.findById(producaoId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Produção não encontrada com ID: " + producaoId
                ));

        LocalDateTime agora = LocalDateTime.now();
        LocalDateTime referenciaFinal = obterReferenciaFinal(producao, agora);

        long quantidadeTotal = itemRepository.countByProducaoId(producaoId);
        long quantidadeProcessada = itemRepository
                .countByProducaoIdAndStatusIn(
                        producaoId,
                        STATUS_PROCESSADOS
                );
        long quantidadeConcluida = itemRepository
                .countByProducaoIdAndStatus(
                        producaoId,
                        StatusProducaoItem.CONCLUIDO
                );
        long quantidadeRestante = Math.max(
                0L,
                quantidadeTotal - quantidadeProcessada
        );

        long impressoesPrincipais = filaRepository
                .countByProducaoItemProducaoIdAndEtapaProducaoAndStatus(
                        producaoId,
                        EtapaFilaProducao.PRINCIPAL,
                        StatusFilaImpressao.IMPRESSO
                );
        long impressoesRetrabalho = filaRepository
                .countByProducaoItemProducaoIdAndEtapaProducaoAndStatus(
                        producaoId,
                        EtapaFilaProducao.RETRABALHO,
                        StatusFilaImpressao.IMPRESSO
                );
        long impressoesFisicas =
                impressoesPrincipais + impressoesRetrabalho;

        long itensQueExigiramRetrabalho = itemRepository
                .countItensQueExigiramRetrabalho(
                        producaoId,
                        STATUS_RETRABALHO,
                        EtapaFilaProducao.RETRABALHO
                );

        long tempoDecorrido = calcularTempoDecorrido(
                producao,
                referenciaFinal
        );
        long tempoOperacao = calcularTempoOperacao(
                producao,
                referenciaFinal
        );

        double taxaAtual = calcularTaxaAtual(
                producao,
                referenciaFinal
        );
        double taxaMedia = tempoOperacao <= 0
                ? 0.0
                : impressoesFisicas * 60.0 / tempoOperacao;

        double disponibilidade = percentualLimitado(
                tempoOperacao,
                tempoDecorrido
        );

        Double taxaAlvo = producao.getTaxaAlvoImpressoesMinuto();
        boolean metaConfigurada = taxaAlvo != null && taxaAlvo > 0.0;
        double performance = metaConfigurada
                ? limitarPercentual(taxaMedia * 100.0 / taxaAlvo)
                : 0.0;

        boolean qualidadeProvisoria =
                producao.getStatus() != StatusProducao.CONCLUIDA;

        long itensBons;
        if (qualidadeProvisoria) {
            itensBons = Math.max(
                    0L,
                    impressoesPrincipais - itensQueExigiramRetrabalho
            );
        } else {
            itensBons = quantidadeConcluida;
        }

        double qualidade = percentualLimitado(
                itensBons,
                impressoesFisicas
        );

        double oee = metaConfigurada
                ? arredondar(
                disponibilidade
                * performance
                * qualidade
                / 10000.0
        )
                : 0.0;

        Long equipamentoId = producao.getStatus()
                == StatusProducao.EM_RETRABALHO
                && producao.getEquipamentoRetrabalho() != null
                ? producao.getEquipamentoRetrabalho().getId()
                : producao.getEquipamentoPrincipal().getId();

        return new OeeProducaoResponseDTO(
                producao.getId(),
                equipamentoId,
                producao.getStatus(),
                metaConfigurada,
                taxaAlvo,
                arredondar(taxaAtual),
                arredondar(taxaMedia),
                disponibilidade,
                performance,
                qualidade,
                oee,
                qualidadeProvisoria,
                quantidadeTotal,
                quantidadeProcessada,
                quantidadeConcluida,
                quantidadeRestante,
                impressoesFisicas,
                impressoesPrincipais,
                impressoesRetrabalho,
                itensBons,
                itensQueExigiramRetrabalho,
                tempoDecorrido,
                tempoOperacao,
                agora
        );
    }

    private double calcularTaxaAtual(
            Producao producao,
            LocalDateTime referenciaFinal
    ) {
        if (producao.getIniciadaEm() == null) {
            return 0.0;
        }

        LocalDateTime inicioJanela = referenciaFinal.minusSeconds(
                JANELA_TAXA_SEGUNDOS
        );

        if (inicioJanela.isBefore(producao.getIniciadaEm())) {
            inicioJanela = producao.getIniciadaEm();
        }

        long duracaoJanela = Math.max(
                1L,
                Duration.between(inicioJanela, referenciaFinal).getSeconds()
        );

        long impressoesNaJanela = filaRepository
                .countByProducaoItemProducaoIdAndStatusAndImpressoEmBetween(
                        producao.getId(),
                        StatusFilaImpressao.IMPRESSO,
                        inicioJanela,
                        referenciaFinal
                );

        return impressoesNaJanela * 60.0 / duracaoJanela;
    }

    private long calcularTempoDecorrido(
            Producao producao,
            LocalDateTime referenciaFinal
    ) {
        if (producao.getIniciadaEm() == null) {
            return 0L;
        }

        return Math.max(
                0L,
                Duration.between(
                        producao.getIniciadaEm(),
                        referenciaFinal
                ).getSeconds()
        );
    }

    private long calcularTempoOperacao(
            Producao producao,
            LocalDateTime referenciaFinal
    ) {
        long acumulado = producao.getTempoOperacaoSegundos() == null
                ? 0L
                : producao.getTempoOperacaoSegundos();

        if (producao.getOperacaoIniciadaEm() == null) {
            return acumulado;
        }

        long periodoAberto = Math.max(
                0L,
                Duration.between(
                        producao.getOperacaoIniciadaEm(),
                        referenciaFinal
                ).getSeconds()
        );

        return acumulado + periodoAberto;
    }

    private LocalDateTime obterReferenciaFinal(
            Producao producao,
            LocalDateTime agora
    ) {
        if (producao.getConcluidaEm() != null) {
            return producao.getConcluidaEm();
        }

        if (producao.getCanceladaEm() != null) {
            return producao.getCanceladaEm();
        }

        return agora;
    }

    private double percentualLimitado(long valor, long total) {
        if (total <= 0L) {
            return 0.0;
        }

        return limitarPercentual(valor * 100.0 / total);
    }

    private double limitarPercentual(double valor) {
        return arredondar(Math.max(0.0, Math.min(100.0, valor)));
    }

    private double arredondar(double valor) {
        return Math.round(valor * 10.0) / 10.0;
    }
}