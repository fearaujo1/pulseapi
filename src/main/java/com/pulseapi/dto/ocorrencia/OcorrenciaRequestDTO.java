package com.pulseapi.dto.ocorrencia;

import com.pulseapi.entity.ocorrencia.TipoOcorrencia;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
public class OcorrenciaRequestDTO {

    @NotBlank(message = "O título é obrigatório.")
    private String titulo;

    @NotBlank(message = "A descrição é obrigatória.")
    private String descricao;

    @NotNull(message = "O tipo é obrigatório.")
    private TipoOcorrencia tipo;

    @NotNull(message = "O equipamento é obrigatório.")
    private Long equipamentoId;

    /*
     * Início da parada informado pelo usuário. Obrigatório no cadastro;
     * na edição, se omitido, mantém o valor atual. Validado em
     * InicioParadaValidator.
     */
    private LocalDateTime detectadoEm;
}