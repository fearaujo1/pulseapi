package com.pulseapi.service;

import com.pulseapi.entity.usuario.Turno;
import com.pulseapi.entity.usuario.Usuario;
import com.pulseapi.exception.BusinessException;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/*
 * Valida o horário informado como início de uma parada registrada
 * manualmente.
 *
 * Regras:
 * - nenhum perfil pode informar horário futuro (não é possível prever uma falha);
 * - ADMIN, GESTOR e SUPERVISOR podem informar qualquer horário passado;
 * - os demais perfis (OPERADOR) só podem informar um horário dentro do
 *   trecho já decorrido de um dos seus turnos ativos. Para cada turno vale a
 *   ocorrência mais recente que já começou: a atual, se o operador está no
 *   turno, ou a última encerrada, se está fora dele. Turnos que atravessam a
 *   meia-noite (ex.: 22h–06h) terminam no dia seguinte.
 *
 * O relógio do servidor é a referência. A tolerância cobre pequenas
 * diferenças entre o relógio do navegador e o do servidor.
 */
@Component
public class InicioParadaValidator {

    static final Duration TOLERANCIA_RELOGIO = Duration.ofMinutes(1);

    private static final Set<String> PERFIS_SEM_RESTRICAO_DE_TURNO =
            Set.of("ADMIN", "GESTOR", "SUPERVISOR");

    private static final DateTimeFormatter FORMATO =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final Clock clock;

    public InicioParadaValidator(Clock clock) {
        this.clock = clock;
    }

    public void validar(
            LocalDateTime inicioParada,
            Usuario usuario
    ) {
        if (inicioParada == null) {
            throw new BusinessException(
                    "Informe quando a parada começou."
            );
        }

        LocalDateTime agora = LocalDateTime.now(clock);
        LocalDateTime limite = agora.plus(TOLERANCIA_RELOGIO);

        if (inicioParada.isAfter(limite)) {
            throw new BusinessException(
                    "O início da parada não pode estar no futuro."
            );
        }

        if (!estaRestritoAoTurno(usuario)) {
            return;
        }

        List<JanelaTurno> janelas = usuario.getTurnos()
                .stream()
                .filter(turno -> Boolean.TRUE.equals(turno.getAtivo()))
                .map(turno -> janelaMaisRecente(turno, agora, limite))
                .sorted(Comparator.comparing(JanelaTurno::inicio))
                .toList();

        if (janelas.isEmpty()) {
            throw new BusinessException(
                    "Você não possui turno ativo vinculado. Procure o supervisor."
            );
        }

        boolean dentroDeAlgumTurno = janelas.stream()
                .anyMatch(janela -> janela.contem(inicioParada));

        if (!dentroDeAlgumTurno) {
            throw new BusinessException(
                    "O início da parada deve estar dentro do período já decorrido do seu turno: "
                            + janelas.stream()
                            .map(JanelaTurno::descrever)
                            .collect(Collectors.joining("; "))
                            + "."
            );
        }
    }

    private boolean estaRestritoAoTurno(Usuario usuario) {
        if (usuario == null || usuario.getPerfil() == null) {
            return true;
        }

        return !PERFIS_SEM_RESTRICAO_DE_TURNO.contains(
                usuario.getPerfil().getNome()
        );
    }

    private JanelaTurno janelaMaisRecente(
            Turno turno,
            LocalDateTime agora,
            LocalDateTime limite
    ) {
        LocalDateTime inicio = agora.toLocalDate()
                .atTime(turno.getHoraInicio());

        if (inicio.isAfter(agora)) {
            inicio = inicio.minusDays(1);
        }

        LocalDateTime fim = inicio.toLocalDate()
                .atTime(turno.getHoraFim());

        if (!fim.isAfter(inicio)) {
            fim = fim.plusDays(1);
        }

        return new JanelaTurno(
                inicio,
                fim.isAfter(limite) ? limite : fim,
                fim.isAfter(agora)
                        ? agora.truncatedTo(ChronoUnit.MINUTES)
                        : fim
        );
    }

    private record JanelaTurno(
            LocalDateTime inicio,
            LocalDateTime fimPermitido,
            LocalDateTime fimExibido
    ) {
        boolean contem(LocalDateTime horario) {
            return !horario.isBefore(inicio)
                    && !horario.isAfter(fimPermitido);
        }

        String descrever() {
            return "de " + inicio.format(FORMATO)
                    + " até " + fimExibido.format(FORMATO);
        }
    }
}
