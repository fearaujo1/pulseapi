package com.pulseapi.service;

import com.pulseapi.dto.ocorrencia.OcorrenciaRequestDTO;
import com.pulseapi.dto.ocorrencia.OcorrenciaResponseDTO;
import com.pulseapi.entity.equipamento.Equipamento;
import com.pulseapi.entity.ocorrencia.Ocorrencia;
import com.pulseapi.entity.ocorrencia.OrigemOcorrencia;
import com.pulseapi.entity.ocorrencia.StatusOcorrencia;
import com.pulseapi.entity.ocorrencia.TipoOcorrencia;
import com.pulseapi.entity.usuario.Perfil;
import com.pulseapi.entity.usuario.Usuario;
import com.pulseapi.exception.BusinessException;
import com.pulseapi.repository.EquipamentoRepository;
import com.pulseapi.repository.OcorrenciaRepository;
import com.pulseapi.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OcorrenciaServiceTest {

    private static final LocalDateTime INICIO = LocalDateTime.of(2026, 12, 22, 9, 30);

    @Mock
    private OcorrenciaRepository ocorrenciaRepository;

    @Mock
    private EquipamentoRepository equipamentoRepository;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private InicioParadaValidator inicioParadaValidator;

    private OcorrenciaService service;

    private Usuario operador;

    private Equipamento equipamento;

    @BeforeEach
    void setUp() {
        service = new OcorrenciaService(
                ocorrenciaRepository,
                equipamentoRepository,
                eventPublisher,
                usuarioRepository,
                inicioParadaValidator
        );

        operador = Usuario.builder()
                .id(7L)
                .nome("Operador")
                .email("operador@teste.local")
                .perfil(Perfil.builder().nome("OPERADOR").build())
                .build();

        equipamento = Equipamento.builder()
                .id(1L)
                .nome("Impressora 1")
                .codigo("IMP-01")
                .build();
    }

    @Test
    void registroManualGravaInicioOrigemEUsuario() {
        when(usuarioRepository.findComTurnosByEmail(operador.getEmail()))
                .thenReturn(Optional.of(operador));
        when(equipamentoRepository.findById(1L)).thenReturn(Optional.of(equipamento));
        when(ocorrenciaRepository.save(any(Ocorrencia.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        OcorrenciaResponseDTO resposta = service.registrarOcorrencia(request(INICIO), operador);

        ArgumentCaptor<Ocorrencia> captor = ArgumentCaptor.forClass(Ocorrencia.class);
        verify(ocorrenciaRepository).save(captor.capture());
        Ocorrencia salva = captor.getValue();

        verify(inicioParadaValidator).validar(INICIO, operador);
        assertEquals(INICIO, salva.getDetectadoEm());
        assertEquals(OrigemOcorrencia.MANUAL, salva.getOrigem());
        assertEquals(operador, salva.getRegistradoPor());
        assertEquals(INICIO, resposta.getDetectadoEm());
        assertEquals("Operador", resposta.getRegistradoPorNome());
    }

    @Test
    void registroRecusadoPeloValidadorNaoGravaNemPublica() {
        when(usuarioRepository.findComTurnosByEmail(operador.getEmail()))
                .thenReturn(Optional.of(operador));
        doThrow(new BusinessException("fora do turno"))
                .when(inicioParadaValidator).validar(INICIO, operador);

        assertThrows(
                BusinessException.class,
                () -> service.registrarOcorrencia(request(INICIO), operador)
        );

        verify(ocorrenciaRepository, never()).save(any());
        verifyNoInteractions(eventPublisher);
    }

    @Test
    void edicaoDeOcorrenciaAutomaticaPreservaHorarioDoEquipamento() {
        LocalDateTime detectadoPelaDomino = LocalDateTime.of(2026, 12, 22, 8, 15, 42);
        Ocorrencia automatica = Ocorrencia.builder()
                .id(10L)
                .titulo("Falha")
                .tipo(TipoOcorrencia.FALHA_EQUIPAMENTO)
                .status(StatusOcorrencia.ABERTA)
                .origem(OrigemOcorrencia.DOMINO)
                .equipamento(equipamento)
                .detectadoEm(detectadoPelaDomino)
                .build();

        when(ocorrenciaRepository.findById(10L)).thenReturn(Optional.of(automatica));
        when(equipamentoRepository.findById(1L)).thenReturn(Optional.of(equipamento));
        when(ocorrenciaRepository.save(any(Ocorrencia.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        service.atualizar(10L, request(INICIO), operador);

        assertEquals(detectadoPelaDomino, automatica.getDetectadoEm());
        verifyNoInteractions(inicioParadaValidator);
    }

    @Test
    void edicaoDeOcorrenciaManualValidaEAtualizaInicio() {
        Usuario supervisor = Usuario.builder()
                .nome("Supervisor")
                .email("supervisor@teste.local")
                .perfil(Perfil.builder().nome("SUPERVISOR").build())
                .build();
        Ocorrencia manual = Ocorrencia.builder()
                .id(11L)
                .titulo("Parada")
                .tipo(TipoOcorrencia.PARADA_LINHA)
                .status(StatusOcorrencia.ABERTA)
                .origem(OrigemOcorrencia.MANUAL)
                .equipamento(equipamento)
                .detectadoEm(INICIO.minusHours(1))
                .build();

        when(ocorrenciaRepository.findById(11L)).thenReturn(Optional.of(manual));
        when(equipamentoRepository.findById(1L)).thenReturn(Optional.of(equipamento));
        when(usuarioRepository.findComTurnosByEmail(supervisor.getEmail()))
                .thenReturn(Optional.of(supervisor));
        when(ocorrenciaRepository.save(any(Ocorrencia.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        service.atualizar(11L, request(INICIO), supervisor);

        verify(inicioParadaValidator).validar(INICIO, supervisor);
        assertEquals(INICIO, manual.getDetectadoEm());
    }

    private OcorrenciaRequestDTO request(LocalDateTime inicio) {
        OcorrenciaRequestDTO dto = new OcorrenciaRequestDTO();
        dto.setTitulo("Parada na linha");
        dto.setDescricao("Bico entupido");
        dto.setTipo(TipoOcorrencia.FALHA_EQUIPAMENTO);
        dto.setEquipamentoId(1L);
        dto.setDetectadoEm(inicio);
        return dto;
    }
}
