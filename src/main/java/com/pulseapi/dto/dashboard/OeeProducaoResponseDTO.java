package com.pulseapi.dto.dashboard;

import com.pulseapi.entity.producao.StatusProducao;

import java.time.LocalDateTime;

public record OeeProducaoResponseDTO(
        Long producaoId,
        Long equipamentoId,
        StatusProducao status,

        boolean metaConfigurada,
        Double taxaAlvoImpressoesMinuto,
        double taxaAtualImpressoesMinuto,
        double taxaMediaImpressoesMinuto,

        double disponibilidadePercentual,
        double performancePercentual,
        double qualidadePercentual,
        double oeePercentual,
        boolean qualidadeProvisoria,

        long quantidadeTotal,
        long quantidadeProcessada,
        long quantidadeConcluida,
        long quantidadeRestante,

        long impressoesFisicas,
        long impressoesPrincipais,
        long impressoesRetrabalho,
        long itensBons,
        long itensQueExigiramRetrabalho,

        long tempoDecorridoSegundos,
        long tempoOperacaoSegundos,
        LocalDateTime calculadoEm
) {
}