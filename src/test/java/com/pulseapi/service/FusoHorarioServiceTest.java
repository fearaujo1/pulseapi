package com.pulseapi.service;

import com.pulseapi.dto.configuracao.FusoHorarioOpcaoDTO;
import com.pulseapi.dto.configuracao.FusoHorarioRequestDTO;
import com.pulseapi.dto.configuracao.FusoHorarioResponseDTO;
import com.pulseapi.entity.configuracao.ConfiguracaoSistema;
import com.pulseapi.exception.BusinessException;
import com.pulseapi.repository.ConfiguracaoSistemaRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.ZoneId;
import java.util.List;
import java.util.TimeZone;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FusoHorarioServiceTest {

    @Mock
    private ConfiguracaoSistemaService configuracaoSistemaService;

    @Mock
    private ConfiguracaoSistemaRepository configuracaoSistemaRepository;

    private FusoHorarioService service;

    private TimeZone fusoOriginal;

    @BeforeEach
    void setUp() {
        fusoOriginal = TimeZone.getDefault();
        service = new FusoHorarioService(
                configuracaoSistemaService,
                configuracaoSistemaRepository,
                Clock.systemUTC()
        );
    }

    @AfterEach
    void restaurarFuso() {
        TimeZone.setDefault(fusoOriginal);
    }

    @Test
    void padraoEHorarioDeBrasilia() {
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"));

        FusoHorarioService.aplicarPadrao();

        assertEquals(ZoneId.of("America/Sao_Paulo"), ZoneId.systemDefault());
    }

    @Test
    void configuracaoSemFusoUsaPadrao() {
        when(configuracaoSistemaService.buscarEntity())
                .thenReturn(new ConfiguracaoSistema());
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"));

        service.afterSingletonsInstantiated();

        assertEquals(ZoneId.of("America/Sao_Paulo"), ZoneId.systemDefault());
    }

    @Test
    void inicializacaoAplicaFusoSalvo() {
        ConfiguracaoSistema config = new ConfiguracaoSistema();
        config.setFusoHorario("America/Manaus");
        when(configuracaoSistemaService.buscarEntity()).thenReturn(config);

        service.afterSingletonsInstantiated();

        assertEquals(ZoneId.of("America/Manaus"), ZoneId.systemDefault());
    }

    @Test
    void atualizarGravaEAplicaNaHora() {
        ConfiguracaoSistema config = new ConfiguracaoSistema();
        config.setFusoHorario("America/Sao_Paulo");
        when(configuracaoSistemaService.buscarEntity()).thenReturn(config);

        FusoHorarioResponseDTO resposta =
                service.atualizar(new FusoHorarioRequestDTO("Europe/Lisbon"));

        assertEquals("Europe/Lisbon", config.getFusoHorario());
        verify(configuracaoSistemaRepository).save(config);
        assertEquals(ZoneId.of("Europe/Lisbon"), ZoneId.systemDefault());
        assertEquals("Europe/Lisbon", resposta.fusoHorario());
    }

    @Test
    void recusaFusoInexistenteOuNaoGeografico() {
        for (String invalido : List.of("Brasil/Brasilia", "GMT-3", "-03:00", "SystemV/EST5", "Etc/GMT+3")) {
            assertThrows(
                    BusinessException.class,
                    () -> service.atualizar(new FusoHorarioRequestDTO(invalido)),
                    invalido
            );
        }

        verify(configuracaoSistemaRepository, never()).save(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void listaTrazFusosDoBrasilComDeslocamento() {
        List<FusoHorarioOpcaoDTO> fusos = service.listar();

        assertTrue(fusos.contains(new FusoHorarioOpcaoDTO("America/Sao_Paulo", "-03:00")));
        assertTrue(fusos.contains(new FusoHorarioOpcaoDTO("America/Manaus", "-04:00")));
        assertTrue(fusos.contains(new FusoHorarioOpcaoDTO("America/Noronha", "-02:00")));
        assertTrue(fusos.contains(new FusoHorarioOpcaoDTO("UTC", "+00:00")));
        assertFalse(fusos.stream().anyMatch(f -> f.id().startsWith("Etc/") || f.id().startsWith("SystemV/")));
    }

    @Test
    void relogioDaAplicacaoAcompanhaFusoDoSistema() {
        Clock relogio = new com.pulseapi.config.ClockConfig().clock();

        TimeZone.setDefault(TimeZone.getTimeZone("Asia/Tokyo"));
        assertEquals(ZoneId.of("Asia/Tokyo"), relogio.getZone());

        TimeZone.setDefault(TimeZone.getTimeZone("America/Sao_Paulo"));
        assertEquals(ZoneId.of("America/Sao_Paulo"), relogio.getZone());
    }
}
