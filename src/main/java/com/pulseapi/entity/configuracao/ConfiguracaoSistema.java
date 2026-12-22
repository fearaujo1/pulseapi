package com.pulseapi.entity.configuracao;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "configuracao_sistema")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ConfiguracaoSistema {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(
            name = "controle_acesso_turno_ativo",
            nullable = false
    )
    private Boolean controleAcessoTurnoAtivo;

    @Column(
            name = "tolerancia_turno_minutos",
            nullable = false
    )
    private Integer toleranciaTurnoMinutos;

    /*
     * Fuso horário IANA usado por todo o sistema (ex.: America/Sao_Paulo).
     * Nulo em bancos anteriores a esta coluna: vale o padrão de Brasília.
     */
    @Column(
            name = "fuso_horario",
            length = 64
    )
    private String fusoHorario;

    @Column(
            name = "criado_em",
            nullable = false,
            updatable = false
    )
    private LocalDateTime criadoEm;

    @Column(
            name = "atualizado_em",
            nullable = false
    )
    private LocalDateTime atualizadoEm;

    @PrePersist
    public void prePersist() {
        if (controleAcessoTurnoAtivo == null) {
            controleAcessoTurnoAtivo = false;
        }

        if (toleranciaTurnoMinutos == null) {
            toleranciaTurnoMinutos = 60;
        }

        if (fusoHorario == null) {
            fusoHorario = "America/Sao_Paulo";
        }

        LocalDateTime agora = LocalDateTime.now();

        criadoEm = agora;
        atualizadoEm = agora;
    }

    @PreUpdate
    public void preUpdate() {
        atualizadoEm = LocalDateTime.now();
    }
}