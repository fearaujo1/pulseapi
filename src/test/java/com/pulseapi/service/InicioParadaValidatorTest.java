package com.pulseapi.service;

import com.pulseapi.entity.usuario.Perfil;
import com.pulseapi.entity.usuario.Turno;
import com.pulseapi.entity.usuario.Usuario;
import com.pulseapi.exception.BusinessException;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.HashSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InicioParadaValidatorTest {

    private static final ZoneId ZONA = ZoneId.of("America/Sao_Paulo");

    private static final Turno TURNO_DIA = turno("Manhã", 8, 15, true);
    private static final Turno TURNO_NOITE = turno("Noite", 22, 6, true);

    // Exemplo combinado: turno 08h–15h, agora são 13h.

    @Test
    void operadorPodeInformarInicioDoTurno() {
        validadorEm(13, 0).validar(hoje(8, 0), operador(TURNO_DIA));
    }

    @Test
    void operadorPodeInformarHorarioAtual() {
        validadorEm(13, 0).validar(hoje(13, 0), operador(TURNO_DIA));
    }

    @Test
    void operadorNaoPodeInformarAntesDoInicioDoTurno() {
        BusinessException erro = assertThrows(
                BusinessException.class,
                () -> validadorEm(13, 0).validar(hoje(7, 59), operador(TURNO_DIA))
        );

        assertTrue(erro.getMessage().contains("de 22/12/2026 08:00 até 22/12/2026 13:00"));
    }

    @Test
    void operadorNaoPodeInformarTrechoFuturoDoTurno() {
        BusinessException erro = assertThrows(
                BusinessException.class,
                () -> validadorEm(13, 0).validar(hoje(14, 0), operador(TURNO_DIA))
        );

        assertTrue(erro.getMessage().contains("futuro"));
    }

    @Test
    void toleranciaDeRelogioAceitaUmMinutoAFrente() {
        validadorEm(13, 0).validar(hoje(13, 1), operador(TURNO_DIA));

        assertThrows(
                BusinessException.class,
                () -> validadorEm(13, 0).validar(hoje(13, 2), operador(TURNO_DIA))
        );
    }

    @Test
    void operadorForaDoTurnoPodeRegistrarNoUltimoTurnoEncerrado() {
        InicioParadaValidator validador = validadorEm(16, 0);

        validador.validar(hoje(8, 0), operador(TURNO_DIA));
        validador.validar(hoje(15, 0), operador(TURNO_DIA));

        assertThrows(
                BusinessException.class,
                () -> validador.validar(hoje(15, 1), operador(TURNO_DIA))
        );
    }

    @Test
    void antesDoTurnoComecarValeOTurnoDoDiaAnterior() {
        InicioParadaValidator validador = validadorEm(7, 0);

        validador.validar(hoje(8, 0).minusDays(1), operador(TURNO_DIA));

        assertThrows(
                BusinessException.class,
                () -> validador.validar(hoje(6, 30), operador(TURNO_DIA))
        );
    }

    @Test
    void turnoNoturnoAtravessaMeiaNoite() {
        InicioParadaValidator validador = validadorEm(2, 0);

        validador.validar(hoje(22, 0).minusDays(1), operador(TURNO_NOITE));
        validador.validar(hoje(1, 30), operador(TURNO_NOITE));

        assertThrows(
                BusinessException.class,
                () -> validador.validar(hoje(21, 59).minusDays(1), operador(TURNO_NOITE))
        );
    }

    @Test
    void turnoNoturnoEncerradoContinuaValendoDepoisDasSeisHoras() {
        validadorEm(10, 0).validar(hoje(5, 59), operador(TURNO_NOITE));
    }

    @Test
    void operadorComDoisTurnosPodeUsarQualquerUm() {
        InicioParadaValidator validador = validadorEm(23, 0);
        Usuario operador = operador(TURNO_DIA, TURNO_NOITE);

        validador.validar(hoje(10, 0), operador);
        validador.validar(hoje(22, 30), operador);

        assertThrows(
                BusinessException.class,
                () -> validador.validar(hoje(18, 0), operador)
        );
    }

    @Test
    void turnoInativoNaoLiberaRegistro() {
        Turno inativo = turno("Antigo", 8, 15, false);

        BusinessException erro = assertThrows(
                BusinessException.class,
                () -> validadorEm(13, 0).validar(hoje(9, 0), operador(inativo))
        );

        assertTrue(erro.getMessage().contains("não possui turno ativo"));
    }

    @Test
    void operadorSemTurnoEBloqueado() {
        BusinessException erro = assertThrows(
                BusinessException.class,
                () -> validadorEm(13, 0).validar(hoje(9, 0), operador())
        );

        assertTrue(erro.getMessage().contains("não possui turno ativo"));
    }

    @Test
    void gestaoPodeInformarQualquerHorarioPassado() {
        InicioParadaValidator validador = validadorEm(13, 0);

        for (String perfil : List.of("ADMIN", "GESTOR", "SUPERVISOR")) {
            Usuario usuario = usuario(perfil);

            assertDoesNotThrow(() -> validador.validar(hoje(3, 0).minusDays(30), usuario));
        }
    }

    @Test
    void gestaoNaoPodeInformarHorarioFuturo() {
        InicioParadaValidator validador = validadorEm(13, 0);

        for (String perfil : List.of("ADMIN", "GESTOR", "SUPERVISOR")) {
            Usuario usuario = usuario(perfil);

            assertThrows(
                    BusinessException.class,
                    () -> validador.validar(hoje(14, 0), usuario)
            );
        }
    }

    @Test
    void inicioObrigatorio() {
        assertThrows(
                BusinessException.class,
                () -> validadorEm(13, 0).validar(null, usuario("ADMIN"))
        );
    }

    private static InicioParadaValidator validadorEm(int hora, int minuto) {
        return new InicioParadaValidator(
                Clock.fixed(hoje(hora, minuto).atZone(ZONA).toInstant(), ZONA)
        );
    }

    private static LocalDateTime hoje(int hora, int minuto) {
        return LocalDateTime.of(2026, 12, 22, hora, minuto);
    }

    private static Turno turno(String nome, int inicio, int fim, boolean ativo) {
        return Turno.builder()
                .nome(nome)
                .horaInicio(LocalTime.of(inicio, 0))
                .horaFim(LocalTime.of(fim, 0))
                .ativo(ativo)
                .build();
    }

    private static Usuario operador(Turno... turnos) {
        Usuario usuario = usuario("OPERADOR");
        usuario.setTurnos(new HashSet<>(List.of(turnos)));
        return usuario;
    }

    private static Usuario usuario(String perfil) {
        return Usuario.builder()
                .nome("Usuário de teste")
                .email(perfil.toLowerCase() + "@teste.local")
                .perfil(Perfil.builder().nome(perfil).build())
                .build();
    }
}
