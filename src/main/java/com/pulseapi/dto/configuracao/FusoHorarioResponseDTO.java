package com.pulseapi.dto.configuracao;

import java.time.LocalDateTime;

/*
 * Fuso horário em vigor no sistema e o horário atual nesse fuso.
 * deslocamento usa o formato "-03:00".
 */
public record FusoHorarioResponseDTO(
        String fusoHorario,
        String deslocamento,
        LocalDateTime agora
) {
}
