package com.pulseapi.event;

import java.time.LocalDateTime;

public record OcorrenciaAtualizadaEvent(
        String tipo,
        Long ocorrenciaId,
        LocalDateTime ocorridoEm
) {

    public static OcorrenciaAtualizadaEvent criar(
            String tipo,
            Long ocorrenciaId
    ) {
        return new OcorrenciaAtualizadaEvent(
                tipo,
                ocorrenciaId,
                LocalDateTime.now()
        );
    }
}
