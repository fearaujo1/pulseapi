package com.pulseapi.dto.configuracao;

import jakarta.validation.constraints.NotBlank;

public record FusoHorarioRequestDTO(
        @NotBlank(message = "Informe o fuso horário.")
        String fusoHorario
) {
}
