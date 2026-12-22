package com.pulseapi.dto.ocorrencia;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;

class OcorrenciaRequestDTOJsonTest {

    @Test
    void aceitaFormatoDoCampoDatetimeLocalSemSegundos() {
        OcorrenciaRequestDTO dto = JsonMapper.builder()
                .build()
                .readValue(
                        "{\"titulo\":\"Parada\",\"detectadoEm\":\"2026-12-22T13:00\"}",
                        OcorrenciaRequestDTO.class
                );

        assertEquals(LocalDateTime.of(2026, 12, 22, 13, 0), dto.getDetectadoEm());
    }
}
