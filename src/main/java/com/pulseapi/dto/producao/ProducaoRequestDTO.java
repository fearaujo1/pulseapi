package com.pulseapi.dto.producao;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record ProducaoRequestDTO(

        @NotNull(message = "A linha é obrigatória.")
        Long linhaId,

        @NotNull(message = "O equipamento principal é obrigatório.")
        Long equipamentoPrincipalId,

        @NotNull(message = "O layout principal é obrigatório.")
        Long layoutPrincipalId,

        Long equipamentoRetrabalhoId,

        Long layoutRetrabalhoId,

        @NotNull(message = "A taxa-alvo é obrigatória")
        @DecimalMin(
                value = "0.1",
                message = "A taxa-alvo deve ser maior que zero"
        )
        Double taxaAlvoImpressoesMinuto,

        @PositiveOrZero(
                message = "A validade em dias não pode ser negativa."
        )
        Integer validadeDias,

        @Size(
                max = 1000,
                message = "As observações devem possuir no máximo 1.000 caracteres."
        )
        String observacoes

) {
}